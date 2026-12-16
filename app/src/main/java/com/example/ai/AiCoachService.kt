package com.example.ai

import android.util.Log
import com.example.data.MetaDataset
import com.example.data.PokemonDatabase
import com.example.data.RegulationRuleset
import com.example.data.RegulationsCatalog
import com.example.engine.IssueSeverity
import com.example.engine.LegalityStatus
import com.example.engine.RegulationEngine
import com.example.engine.TeamValidationReport
import com.example.engine.ValidationStatus
import com.example.model.Nature
import com.example.model.PokemonSpecies
import com.example.model.PokemonType
import com.example.model.StatSpread
import com.example.model.TeamMember
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject

private const val TAG = "AiCoachService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiAuditState {
    data object Idle : AiAuditState
    data object Loading : AiAuditState
    data class Streaming(val text: String) : AiAuditState
    data class Success(val text: String) : AiAuditState
    data class Error(val message: String) : AiAuditState
}

sealed interface AiTeamGenState {
    data object Idle : AiTeamGenState
    data object Loading : AiTeamGenState
    data class Success(val teamName: String, val strategySummary: String) : AiTeamGenState
    data class Error(val message: String) : AiTeamGenState
}

data class GeneratedMemberBlueprint(
    val speciesSlug: String,
    val item: String,
    val ability: String,
    val teraType: String,
    val nature: String,
    val evHp: Int,
    val evAtk: Int,
    val evDef: Int,
    val evSpa: Int,
    val evSpd: Int,
    val evSpe: Int,
    val moves: List<String>
)

data class GeneratedTeamBlueprint(
    val teamName: String,
    val strategySummary: String,
    val members: List<GeneratedMemberBlueprint>
)

data class AiTeamValidationResult(
    val isAccepted: Boolean,
    val members: List<TeamMember>,
    val validationReport: TeamValidationReport?,
    val rejectionReasonsFr: List<String>
)

/**
 * Deterministic validation gate + safe auto-sanitization for AI-generated teams.
 * Guarantees that an illegal species, move, ability, item, EV/SP spread, or clause violation
 * from Gemini can NEVER be accepted as a compliant team, while deterministically normalizing
 * minor LLM slips (Mega ability vs base ability, EV/SP rounding, duplicate items, unlearnable moves).
 */
object AiTeamValidator {

    private val FALLBACK_COMPETITIVE_ITEMS = listOf(
        "Focus Sash",
        "Sitrus Berry",
        "Leftovers",
        "Life Orb",
        "Assault Vest",
        "Clear Amulet",
        "Covert Cloak",
        "Rocky Helmet",
        "Safety Goggles",
        "Choice Scarf",
        "Choice Specs",
        "Choice Band",
        "Lum Berry",
        "Mental Herb",
        "Expert Belt"
    )

    private fun clampSpread(raw: StatSpread, maxSingle: Int, maxTotal: Int): StatSpread {
        val vals = intArrayOf(
            raw.hp.coerceIn(0, maxSingle),
            raw.atk.coerceIn(0, maxSingle),
            raw.def.coerceIn(0, maxSingle),
            raw.spa.coerceIn(0, maxSingle),
            raw.spd.coerceIn(0, maxSingle),
            raw.spe.coerceIn(0, maxSingle)
        )
        var excess = vals.sum() - maxTotal
        if (excess > 0) {
            // Trim excess from lowest non-zero stats first to preserve main investments
            val order = vals.indices.sortedBy { if (vals[it] == 0) Int.MAX_VALUE else vals[it] }
            for (idx in order) {
                if (excess <= 0) break
                val take = minOf(vals[idx], excess)
                vals[idx] -= take
                excess -= take
            }
        }
        return StatSpread(vals[0], vals[1], vals[2], vals[3], vals[4], vals[5])
    }

    private fun normalizeBaseSlug(rawSlug: String): Pair<String, String?> {
        val clean = rawSlug.trim().lowercase().replace(" ", "-")
        return when {
            clean.endsWith("-mega-x") -> clean.removeSuffix("-mega-x") to "x"
            clean.endsWith("-mega-y") -> clean.removeSuffix("-mega-y") to "y"
            clean.endsWith("-mega") -> clean.removeSuffix("-mega") to ""
            else -> clean to null
        }
    }

    private fun findEmbeddedSpeciesFallback(slug: String): PokemonSpecies? {
        val key = PokemonDatabase.normalizeKey(slug)
        if (key.isEmpty()) return null
        return PokemonDatabase.EMBEDDED_SPECIES.firstOrNull { sp ->
            PokemonDatabase.normalizeKey(sp.slug) == key ||
                PokemonDatabase.normalizeKey(sp.nameEn) == key ||
                PokemonDatabase.normalizeKey(sp.nameFr) == key ||
                PokemonDatabase.normalizeKey(sp.showdownName) == key
        }
    }

    suspend fun validateBlueprint(
        blueprint: GeneratedTeamBlueprint,
        regulation: RegulationRuleset,
        speciesResolver: suspend (String) -> PokemonSpecies?,
        allowAutoAdapt: Boolean = false
    ): AiTeamValidationResult {
        val rejectionReasons = mutableListOf<String>()
        val resolvedMembers = mutableListOf<TeamMember>()
        val usedItems = mutableSetOf<String>()

        if (blueprint.members.isEmpty()) {
            return AiTeamValidationResult(
                isAccepted = false,
                members = emptyList(),
                validationReport = null,
                rejectionReasonsFr = listOf("L'IA n'a retourné aucun Pokémon.")
            )
        }

        for ((idx, bp) in blueprint.members.take(6).withIndex()) {
            val (baseSlug, megaSuffix) = normalizeBaseSlug(bp.speciesSlug)
            val species = speciesResolver(baseSlug)
                ?: speciesResolver(bp.speciesSlug)
                ?: findEmbeddedSpeciesFallback(baseSlug)
                ?: findEmbeddedSpeciesFallback(bp.speciesSlug)
            if (species == null) {
                rejectionReasons.add("Slot ${idx + 1} : espèce « ${bp.speciesSlug} » introuvable.")
                continue
            }

            val rawSpread = StatSpread(bp.evHp, bp.evAtk, bp.evDef, bp.evSpa, bp.evSpd, bp.evSpe)
            val isDirectChampionsSp = regulation.useStatPoints &&
                rawSpread.total <= regulation.maxTotalSp + 8 &&
                rawSpread.valuesList().all { it in 0..(regulation.maxSingleSp + 4) }
            val spSpread = if (regulation.useStatPoints) {
                val baseSp = if (isDirectChampionsSp) rawSpread else rawSpread.toChampionsSp()
                clampSpread(baseSp, regulation.maxSingleSp, regulation.maxTotalSp)
            } else null
            val evSpread = if (regulation.useStatPoints && spSpread != null) {
                spSpread.toEvSpread()
            } else {
                clampSpread(rawSpread, 252, 510)
            }

            // Sanitize moves: keep learnable, deduplicate, backfill up to 4 legal moves if needed
            val candidateMoves = bp.moves.mapNotNull { mv ->
                val found = PokemonDatabase.findMove(mv)?.nameEn ?: mv.trim()
                found.takeIf { it.isNotBlank() }
            }.distinctBy { PokemonDatabase.normalizeKey(it) }
            val learnableMoves = candidateMoves
                .filter { species.canLearnMove(it) != false }
                .toMutableList()
            if (learnableMoves.size < 4) {
                val backfillPool = buildList {
                    addAll(species.notableMoves)
                    addAll(species.learnset.mapNotNull { com.example.data.MoveCatalog.findMove(it)?.nameEn })
                }
                for (mv in backfillPool) {
                    if (learnableMoves.size >= 4) break
                    if (learnableMoves.none { PokemonDatabase.normalizeKey(it) == PokemonDatabase.normalizeKey(mv) }) {
                        learnableMoves.add(mv)
                    }
                }
            }
            val resolvedMoves = learnableMoves.take(4)

            // Sanitize ability: ensure base species legal ability (snaps Mega ability like Aerilate back to Intimidate)
            val rawAbility = PokemonDatabase.normalizeAbilityToEn(bp.ability)
            val resolvedAbility = when {
                species.abilities.isEmpty() -> rawAbility
                species.abilities.any { it.equals(rawAbility, ignoreCase = true) } ->
                    species.abilities.first { it.equals(rawAbility, ignoreCase = true) }
                else -> species.abilities.first()
            }

            // Sanitize item + auto-equip Mega Stone if slug requested a Mega form + resolve Item Clause duplicates
            var resolvedItem = PokemonDatabase.normalizeItemToEn(bp.item)
            if (regulation.allowMega && megaSuffix != null && species.megaForms.isNotEmpty() &&
                species.megaForms.none { it.megaStone.equals(resolvedItem, ignoreCase = true) }
            ) {
                val preferredMega = when (megaSuffix) {
                    "x" -> species.megaForms.firstOrNull { it.megaStone.endsWith("X", ignoreCase = true) }
                    "y" -> species.megaForms.firstOrNull { it.megaStone.endsWith("Y", ignoreCase = true) }
                    else -> species.megaForms.firstOrNull()
                } ?: species.megaForms.firstOrNull()
                if (preferredMega != null && preferredMega.megaStone.isNotBlank()) {
                    resolvedItem = preferredMega.megaStone
                }
            }
            if (!regulation.allowMega && species.megaForms.any { it.megaStone.equals(resolvedItem, ignoreCase = true) }) {
                resolvedItem = ""
            }
            if (regulation.itemClause && resolvedItem.isNotBlank()) {
                val itemKey = PokemonDatabase.normalizeKey(resolvedItem)
                if (itemKey in usedItems) {
                    val replacement = FALLBACK_COMPETITIVE_ITEMS.firstOrNull {
                        PokemonDatabase.normalizeKey(it) !in usedItems
                    } ?: ""
                    resolvedItem = replacement
                }
            }
            if (resolvedItem.isNotBlank()) {
                usedItems.add(PokemonDatabase.normalizeKey(resolvedItem))
            }

            val resolvedTera = PokemonType.fromString(bp.teraType) ?: species.types.firstOrNull() ?: PokemonType.NORMAL
            val resolvedNature = Nature.fromString(bp.nature)

            // Detect Mega simulation if Mega is enabled and species holds its matching Mega Stone
            val matchingMegaIdx = if (regulation.allowMega) {
                species.megaForms.indexOfFirst { mf ->
                    mf.megaStone.equals(resolvedItem, ignoreCase = true)
                }
            } else -1

            resolvedMembers.add(
                TeamMember(
                    species = species,
                    item = resolvedItem,
                    ability = resolvedAbility,
                    level = regulation.defaultLevel,
                    teraType = resolvedTera,
                    nature = resolvedNature,
                    evs = evSpread,
                    spSpread = spSpread,
                    moves = resolvedMoves,
                    simulateMega = matchingMegaIdx >= 0,
                    selectedMegaIndex = matchingMegaIdx.coerceAtLeast(0)
                )
            )
        }

        // On final retry, automatically adapt any remaining out-of-format species/clauses so mobile users always get a legal 6-mon team
        val finalMembers = if (allowAutoAdapt && resolvedMembers.isNotEmpty()) {
            val initialReport = RegulationEngine.validateTeam(resolvedMembers, regulation)
            val needsAdapt = resolvedMembers.size < 6 || initialReport.status == ValidationStatus.NON_CONFORME
            if (needsAdapt) {
                val adapted = RegulationEngine.adaptTeamToRegulation(resolvedMembers, regulation).first.toMutableList()
                // Backfill missing slots up to 6 with legal meta staples if Gemini resolved fewer than 6 species
                if (adapted.size < 6) {
                    val usedSpeciesKeys = adapted.map { PokemonDatabase.normalizeKey(it.species.baseSpeciesKey) }.toMutableSet()
                    val usedItemKeys = adapted.mapNotNull { it.item.takeIf { i -> i.isNotBlank() }?.let(PokemonDatabase::normalizeKey) }.toMutableSet()
                    for (entry in MetaDataset.legalThreatsFor(regulation)) {
                        if (adapted.size >= 6) break
                        val sp = findEmbeddedSpeciesFallback(entry.slug) ?: continue
                        val spKey = PokemonDatabase.normalizeKey(sp.baseSpeciesKey)
                        if (spKey in usedSpeciesKeys) continue
                        val baseItem = entry.item.takeIf { it.isNotBlank() && PokemonDatabase.normalizeKey(it) !in usedItemKeys }
                            ?: FALLBACK_COMPETITIVE_ITEMS.firstOrNull { PokemonDatabase.normalizeKey(it) !in usedItemKeys }.orEmpty()
                        val spSpread = if (regulation.useStatPoints) clampSpread(entry.evs.toChampionsSp(), regulation.maxSingleSp, regulation.maxTotalSp) else null
                        val megaIdx = if (regulation.allowMega) sp.megaForms.indexOfFirst { it.megaStone.equals(baseItem, ignoreCase = true) } else -1
                        adapted.add(
                            TeamMember(
                                species = sp,
                                item = baseItem,
                                ability = sp.abilities.firstOrNull { it.equals(entry.ability, ignoreCase = true) } ?: sp.abilities.firstOrNull().orEmpty(),
                                level = regulation.defaultLevel,
                                teraType = entry.teraType,
                                nature = entry.nature,
                                evs = if (spSpread != null) spSpread.toEvSpread() else entry.evs,
                                spSpread = spSpread,
                                moves = entry.moves.filter { sp.canLearnMove(it) != false }.ifEmpty { sp.notableMoves }.take(4),
                                simulateMega = megaIdx >= 0,
                                selectedMegaIndex = megaIdx.coerceAtLeast(0)
                            )
                        )
                        usedSpeciesKeys.add(spKey)
                        if (baseItem.isNotBlank()) usedItemKeys.add(PokemonDatabase.normalizeKey(baseItem))
                    }
                }
                adapted.take(6)
            } else resolvedMembers
        } else resolvedMembers

        if (finalMembers.size < 6) {
            rejectionReasons.add("Équipe incomplète (${finalMembers.size}/6 Pokémon valides résolus).")
        } else if (allowAutoAdapt) {
            // Clear earlier species resolution messages if auto-adapt filled all 6 legal slots
            rejectionReasons.clear()
        }

        val report = RegulationEngine.validateTeam(finalMembers, regulation)
        val errors = report.issues.filter { it.severity == IssueSeverity.ERROR }
        errors.forEach { rejectionReasons.add(it.messageFr) }

        val accepted = rejectionReasons.isEmpty() &&
            finalMembers.size == 6 &&
            report.status != ValidationStatus.NON_CONFORME

        return AiTeamValidationResult(
            isAccepted = accepted,
            members = finalMembers,
            validationReport = report,
            rejectionReasonsFr = rejectionReasons.distinct()
        )
    }
}

class AiCoachService {

    private val coachSystemInstruction = content {
        text(
            """
            Tu es le Coach Stratégique Compétitif de PokéMeta (expert Pokémon Champions, VGC, Battle Stadium Singles, Smogon OU/Ubers et Format Méga).
            RÈGLES STRICTES :
            1. Ne recalcule JAMAIS la table des types ni les statistiques de zéro : appuie-toi STRICTEMENT sur le rapport JSON déterministe fourni.
            2. Respecte à 100 % la réglementation active (Stat Points 66 SP en Pokémon Champions, quota de Restreints, Item Clause, Méga ON/OFF, Téra ON/OFF). Ne propose JAMAIS un Pokémon, un objet ou une attaque illégale dans le format actif.
            3. Si la Téracristallisation est OFF (ex. Pokémon Champions Reg M-D), ne mentionne JAMAIS de changement de Téra-Type.
            4. Réponds en français, de manière tactique, concise, précise et directement exploitable en tournoi, structurée en 3 sections claires :
               ### 1. Diagnostic des Matchups (Archétypes)
               ### 2. Ajustements Fins & Techs Anti-Meta (100 % Légaux)
               ### 3. Plans de Jeu & Leads contre le Top 3 Menaces Critiques
            """.trimIndent()
        )
    }

    private val teamBuilderSystemInstruction = content {
        text(
            """
            Tu es le Teambuilder Compétitif de PokéMeta (expert Pokémon Champions Reg M-D, VGC, Battle Stadium Singles, Smogon OU/UU/Ubers et Format Méga).
            Tu crées des équipes de 6 Pokémon 100 % légales, synergiques et prêtes pour la compétition, avec des sets réalistes (objets uniques si Item Clause, talents réels légaux du Pokémon, natures optimales, EVs <= 510 ou SP <= 66 selon le format, 4 attaques réellement apprenables et sans doublon).
            Utilise des slugs PokéAPI en minuscules avec tirets (ex: "salamence", "latias", "heatran", "incineroar", "rillaboom", "primarina", "calyrex-shadow", "urshifu-rapid-strike").
            Pour une Méga-Évolution dans un format Méga/Champions, utilise l'espèce de base (ex: "salamence") avec sa Méga-Gemme (ex: "Salamencite") et son talent de base légal (ex: "Intimidate").
            Les noms d'objets, talents, natures, types Téra et attaques doivent être en anglais standard Pokémon Showdown.
            Les champs teamName et strategySummary doivent être en français clair et précis.
            """.trimIndent()
        )
    }

    private val teamBuilderSchema = Schema.obj(
        properties = mapOf(
            "teamName" to Schema.string(description = "Nom court et percutant de l'équipe en français"),
            "strategySummary" to Schema.string(description = "Explication stratégique concise en français (2 à 3 phrases) sur le plan de jeu et comment l'équipe répond à la demande"),
            "members" to Schema.array(
                description = "Exactement 6 Pokémon légaux dans le format actif",
                items = Schema.obj(
                    properties = mapOf(
                        "speciesSlug" to Schema.string(description = "Slug PokéAPI exact en minuscules (ex: salamence, latias, heatran, incineroar)"),
                        "item" to Schema.string(description = "Objet tenu en anglais Showdown (unique si Item Clause)"),
                        "ability" to Schema.string(description = "Talent légal du Pokémon en anglais Showdown"),
                        "teraType" to Schema.string(description = "Type Téra en anglais (ex: Fairy, Ghost, Water, Grass, Fire, Steel)"),
                        "nature" to Schema.string(description = "Nature en anglais (ex: Timid, Adamant, Jolly, Modest, Bold, Careful, Brave, Quiet)"),
                        "evHp" to Schema.integer(description = "EVs PV (0-252) ou SP PV (0-32 en Champions)"),
                        "evAtk" to Schema.integer(description = "EVs Attaque (0-252) ou SP Attaque (0-32 en Champions)"),
                        "evDef" to Schema.integer(description = "EVs Défense (0-252) ou SP Défense (0-32 en Champions)"),
                        "evSpa" to Schema.integer(description = "EVs Attaque Spéciale (0-252) ou SP SpA (0-32 en Champions)"),
                        "evSpd" to Schema.integer(description = "EVs Défense Spéciale (0-252) ou SP SpD (0-32 en Champions)"),
                        "evSpe" to Schema.integer(description = "EVs Vitesse (0-252) ou SP Vit (0-32 en Champions)"),
                        "moves" to Schema.array(
                            items = Schema.string(),
                            description = "4 attaques compétitives légales et apprenables en anglais Showdown (sans doublon)"
                        )
                    )
                )
            )
        )
    )

    private fun createAuditModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createTeamBuilderModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = teamBuilderSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = teamBuilderSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryAuditModel by lazy {
        createAuditModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackAuditModel by lazy {
        createAuditModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val primaryTeamModel by lazy {
        createTeamBuilderModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackTeamModel by lazy {
        createTeamBuilderModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        val message = e.message.orEmpty().lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        if (e is RequestTimeoutException ||
            e is QuotaExceededException ||
            e is ResponseStoppedException ||
            e is JSONException ||
            e is IllegalStateException ||
            e.cause is java.net.SocketTimeoutException
        ) {
            return true
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient/parse error (${e.javaClass.simpleName}); falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamStrategicAudit(
        deterministicReportJson: String,
        onStartAttempt: () -> Unit,
        onChunkAccumulated: (String) -> Unit,
        proContextSupplement: String? = null
    ): String {
        val proBlock = if (!proContextSupplement.isNullOrBlank()) {
            """

            CONTEXTE POKÉMETA PRO (Live Meta sourcé & graphiques Advanced Analytics) :
            $proContextSupplement

            Ajoute également une 4e section :
            ### 4. Lecture des Graphiques & Adaptation Live Meta (Pro)
            Interprète les axes du radar, la carte thermique de couverture et les tendances réelles Live Meta fournies ci-dessus sans inventer de statistiques.
            """.trimIndent()
        } else ""

        val prompt = """
            Voici le rapport JSON déterministe calculé pour l'équipe, la réglementation et le contexte de combat actifs :

            $deterministicReportJson$proBlock

            Produis l'Audit Stratégique complet en sections claires :
            1) Diagnostic précis contre les grands archétypes du format actif.
            2) Ajustements fins 100 % légaux (techs Anti-Meta, attaques apprenables, répartitions EVs/SP ciblées, objets légaux). Ne touche pas aux Pokémon marqués isLocked=true.
            3) Plans de jeu et leads conseillés contre les 3 plus grosses menaces critiques listées dans le rapport.
        """.trimIndent()

        return runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
            onStartAttempt()
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunkAccumulated(accumulated.toString())
                }
            }
            val result = accumulated.toString()
            if (result.isBlank()) throw IllegalStateException("Réponse vide du modèle principal.")
            result
        }
    }

    suspend fun generateCompetitiveTeam(
        userPrompt: String,
        regulation: RegulationRuleset,
        correctionFeedback: List<String> = emptyList()
    ): GeneratedTeamBlueprint {
        val topMetaThreats = MetaDataset.legalThreatsFor(regulation).take(14)
        val metaSummary = topMetaThreats.joinToString(", ") {
            "${it.slug} (${it.usagePercent}%)"
        }
        val allowedRosterNote = if (regulation.allowedSpecies.isNotEmpty()) {
            // Prioritize embedded competitive species & meta staples that are whitelisted in this regulation
            val legalEmbedded = PokemonDatabase.EMBEDDED_SPECIES
                .filter { sp ->
                    val key = PokemonDatabase.normalizeKey(sp.baseSpeciesKey)
                    val slugKey = PokemonDatabase.normalizeKey(sp.slug)
                    regulation.allowedSpecies.any {
                        val ak = PokemonDatabase.normalizeKey(it)
                        ak == key || ak == slugKey
                    }
                }
                .map { it.slug }
            val combinedLegal = (topMetaThreats.map { it.slug } + legalEmbedded + regulation.allowedSubLegendaries)
                .distinct()
                .take(80)
            "- ROSTER STRICTEMENT AUTORISÉ (${regulation.shortName}) — choisis OBLIGATOIREMENT tes 6 Pokémon parmi cette liste vérifiée (NE CHOISIS AUCUN Pokémon absent de ${regulation.shortName}, ex. pas d'Amoonguss, Flutter Mane, Urshifu, Ogerpon, Ursaluna, Calyrex) : ${combinedLegal.joinToString(", ")}"
        } else ""
        val allowedSubLegNote = if (regulation.allowedSubLegendaries.isNotEmpty()) {
            "- Sous-Légendaires autorisés UNIQUEMENT parmi : ${regulation.allowedSubLegendaries.joinToString(", ")}"
        } else {
            "- Sous-Légendaires autorisés : ${if (regulation.allowSubLegendaries) "OUI" else "NON"}"
        }
        val statSystemNote = if (regulation.useStatPoints) {
            "- Système de stats : Pokémon Champions Stat Points (SP) — max ${regulation.maxTotalSp} SP au total, max ${regulation.maxSingleSp} SP par stat, IVs fixés à 31"
        } else {
            "- Système de stats : EVs classiques — max 510 EVs au total, max 252 EVs par stat"
        }
        val feedbackSection = if (correctionFeedback.isNotEmpty()) {
            "\n\nERREURS DE LA TENTATIVE PRÉCÉDENTE À CORRIGER IMPÉRATIVEMENT :\n" +
                correctionFeedback.joinToString("\n") { "- $it" }
        } else ""

        val prompt = """
            Demande du joueur : "$userPrompt"

            Réglementation active OBLIGATOIRE :
            - Format : ${regulation.nameFr} (${regulation.formatFamily}, version ${regulation.version})
            - Mode : ${if (regulation.isDoubles) "Duo (Doubles)" else "Solo (Singles)"}
            - Niveau : ${regulation.defaultLevel}
            $statSystemNote
            - Quota de Légendaires Restreints max : ${regulation.maxRestricted}
            - Paradoxes autorisés : ${if (regulation.allowParadox) "OUI" else "NON"}
            $allowedSubLegNote
            - Fabuleux autorisés : ${if (regulation.allowMythical) "OUI" else "NON"}
            - Méga-Évolutions autorisées : ${if (regulation.allowMega) "OUI" else "NON"}
            - Téracristallisation active : ${if (regulation.allowTera) "OUI" else "NON"}
            - Item Clause (6 objets différents) : ${if (regulation.itemClause) "OUI" else "NON"}
            - Species Clause (6 espèces différentes) : ${if (regulation.speciesClause) "OUI" else "NON"}
            $allowedRosterNote

            Top menaces de la meta actuelle dans ce format :
            $metaSummary$feedbackSection

            Construis exactement 6 Pokémon 100 % légaux respectant toutes ces règles, avec uniquement des talents de base légaux et 4 attaques réellement apprenables par chaque espèce.
        """.trimIndent()

        return runWithFallback(primaryTeamModel, fallbackTeamModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val rawJson = buffer.toString()
            if (rawJson.isBlank()) {
                throw IllegalStateException("Gemini a renvoyé une réponse vide.")
            }
            parseTeamBlueprintJson(rawJson)
        }
    }

    internal fun parseTeamBlueprintJson(rawJson: String): GeneratedTeamBlueprint {
        val cleaned = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        // Extract outermost JSON object if the model wrapped it in commentary text
        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        val normalizedJson = if (startIdx >= 0 && endIdx > startIdx) {
            cleaned.substring(startIdx, endIdx + 1)
        } else cleaned

        val root = JSONObject(normalizedJson)
        val teamName = root.optString("teamName", "Équipe générée par IA").trim()
            .ifBlank { "Équipe générée par IA" }
        val summary = root.optString("strategySummary", "").trim()
        val membersArr = root.optJSONArray("members")
            ?: throw IllegalStateException("Aucun Pokémon trouvé dans la réponse IA.")

        val blueprints = mutableListOf<GeneratedMemberBlueprint>()
        for (i in 0 until membersArr.length().coerceAtMost(6)) {
            val obj = membersArr.optJSONObject(i) ?: continue
            val slug = obj.optString("speciesSlug").trim().lowercase()
            if (slug.isBlank()) continue
            val movesArr = obj.optJSONArray("moves")
            val moves = buildList {
                if (movesArr != null) {
                    for (m in 0 until movesArr.length().coerceAtMost(4)) {
                        val mv = movesArr.optString(m).trim()
                        if (mv.isNotBlank()) add(mv)
                    }
                }
            }
            blueprints.add(
                GeneratedMemberBlueprint(
                    speciesSlug = slug,
                    item = obj.optString("item").trim(),
                    ability = obj.optString("ability").trim(),
                    teraType = obj.optString("teraType", "Normal").trim(),
                    nature = obj.optString("nature", "Timid").trim(),
                    evHp = obj.optInt("evHp", 0).coerceIn(0, 252),
                    evAtk = obj.optInt("evAtk", 0).coerceIn(0, 252),
                    evDef = obj.optInt("evDef", 0).coerceIn(0, 252),
                    evSpa = obj.optInt("evSpa", 0).coerceIn(0, 252),
                    evSpd = obj.optInt("evSpd", 0).coerceIn(0, 252),
                    evSpe = obj.optInt("evSpe", 0).coerceIn(0, 252),
                    moves = moves
                )
            )
        }

        if (blueprints.isEmpty()) {
            throw IllegalStateException("Impossible d'extraire les Pokémon générés.")
        }

        return GeneratedTeamBlueprint(
            teamName = teamName,
            strategySummary = summary,
            members = blueprints
        )
    }

    companion object {
        fun formatAiErrorFr(error: Throwable, isTeamGeneration: Boolean): String {
            val msg = error.message.orEmpty().lowercase()
            return when {
                error is TimeoutCancellationException || error is RequestTimeoutException ||
                    error.cause is java.net.SocketTimeoutException || "deadline" in msg ->
                    if (isTeamGeneration) {
                        "La génération IA a expiré. Réessayez dans un instant."
                    } else {
                        "L'audit IA a expiré. L'analyse déterministe reste 100 % disponible ; réessayez dans un instant."
                    }

                error is QuotaExceededException || "429" in msg || "quota" in msg || "resource_exhausted" in msg ->
                    "Limite de requêtes Gemini atteinte temporairement. Patientez quelques instants avant de réessayer."

                "app check" in msg || "403" in msg || "401" in msg || "permission_denied" in msg ->
                    "Vérification App Check ou autorisation Firebase refusée. Vérifiez la synchronisation Firebase de l'application."

                error is java.net.UnknownHostException || error is java.net.ConnectException ||
                    error is java.io.IOException || "unable to resolve host" in msg || "network" in msg ->
                    "Connexion réseau indisponible pour joindre Gemini. Les calculs et conseils locaux restent 100 % fonctionnels."

                else -> error.localizedMessage?.takeIf { it.isNotBlank() } ?: if (isTeamGeneration) {
                    "Impossible de générer l'équipe avec Gemini."
                } else {
                    "Impossible de joindre le Coach Gemini. L'analyse déterministe reste 100 % opérationnelle."
                }
            }
        }
    }
}
