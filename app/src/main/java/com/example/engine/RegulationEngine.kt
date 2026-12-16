package com.example.engine

import com.example.data.MetaDataset
import com.example.data.MoveCatalog
import com.example.data.PokemonDatabase
import com.example.data.RegulationRuleset
import com.example.data.RegulationsCatalog
import com.example.model.PokedexIndexEntry
import com.example.model.PokemonSpecies
import com.example.model.SpeciesCategory
import com.example.model.StatSpread
import com.example.model.TeamMember
import com.example.utils.SpriteResolver
import java.util.UUID

enum class LegalityStatus(val labelFr: String) {
    LEGAL("Légal"),
    RESTRICTED("Restreint"),
    BANNED("Banni"),
    OUT_OF_FORMAT("Hors format"),
    UNVERIFIED("Non vérifié")
}

enum class ValidationStatus(val labelFr: String) {
    EMPTY("Équipe vide"),
    CONFORME("Conforme"),
    NON_CONFORME("Non conforme"),
    VERIFICATION_INCOMPLETE("Vérification incomplète")
}

data class PokemonLegalityResult(
    val status: LegalityStatus,
    val reasonFr: String,
    val allowedInOtherFormats: List<String>
) {
    val isPlayable: Boolean get() = status == LegalityStatus.LEGAL || status == LegalityStatus.RESTRICTED
}

data class SlotValidationIssue(
    val slotIndex: Int,
    val pokemonNameFr: String,
    val severity: IssueSeverity,
    val messageFr: String
)

enum class IssueSeverity { ERROR, WARNING, UNVERIFIED }

data class TeamValidationReport(
    val status: ValidationStatus,
    val isCompliant: Boolean,
    val restrictedCount: Int,
    val maxRestricted: Int,
    val slotStatuses: Map<String, PokemonLegalityResult>,
    val issues: List<SlotValidationIssue>,
    val summaryFr: String,
    val compatibleRegulationIds: List<String> = emptyList()
) {
    val errorCount: Int get() = issues.count { it.severity == IssueSeverity.ERROR }
    val unverifiedCount: Int get() = issues.count { it.severity == IssueSeverity.UNVERIFIED }
    val warningCount: Int get() = issues.count { it.severity == IssueSeverity.WARNING }
}

object RegulationEngine {

    fun evaluateSpecies(
        slug: String,
        category: SpeciesCategory,
        inGen9Dex: Boolean,
        regulation: RegulationRuleset,
        isDataComplete: Boolean = true,
        allRegulations: List<RegulationRuleset> = RegulationsCatalog.ALL_PRESETS,
        computeOtherFormats: Boolean = true
    ): PokemonLegalityResult {
        val (status, reason) = checkSingleRule(slug, category, inGen9Dex, isDataComplete, regulation)
        val otherFormats = if (computeOtherFormats) {
            allRegulations
                .filter { it.id != regulation.id && !it.isCustom }
                .filter {
                    checkSingleRule(slug, category, inGen9Dex, isDataComplete, it).first.let { st ->
                        st == LegalityStatus.LEGAL || st == LegalityStatus.RESTRICTED
                    }
                }
                .map { it.shortName }
        } else {
            emptyList()
        }

        return PokemonLegalityResult(
            status = status,
            reasonFr = reason,
            allowedInOtherFormats = otherFormats
        )
    }

    fun evaluateSpecies(
        species: PokemonSpecies,
        regulation: RegulationRuleset,
        allRegulations: List<RegulationRuleset> = RegulationsCatalog.ALL_PRESETS,
        computeOtherFormats: Boolean = true
    ): PokemonLegalityResult = evaluateSpecies(
        slug = species.slug,
        category = species.category,
        inGen9Dex = species.inGen9Dex,
        regulation = regulation,
        isDataComplete = species.isDataComplete,
        allRegulations = allRegulations,
        computeOtherFormats = computeOtherFormats
    )

    fun evaluateSpeciesStatus(species: PokemonSpecies, regulation: RegulationRuleset): LegalityStatus =
        checkSingleRule(species.slug, species.category, species.inGen9Dex, species.isDataComplete, regulation).first

    fun isSpeciesPlayable(species: PokemonSpecies, regulation: RegulationRuleset): Boolean {
        val st = evaluateSpeciesStatus(species, regulation)
        return st == LegalityStatus.LEGAL || st == LegalityStatus.RESTRICTED
    }

    fun evaluateIndexEntry(
        entry: PokedexIndexEntry,
        regulation: RegulationRuleset
    ): PokemonLegalityResult = evaluateSpecies(
        slug = entry.slug,
        category = entry.category,
        inGen9Dex = entry.inGen9Dex,
        regulation = regulation,
        isDataComplete = true
    )

    private fun checkSingleRule(
        slug: String,
        category: SpeciesCategory,
        inGen9Dex: Boolean,
        isDataComplete: Boolean,
        reg: RegulationRuleset
    ): Pair<LegalityStatus, String> {
        val normSlug = slug.lowercase()

        if (!isDataComplete) {
            return LegalityStatus.UNVERIFIED to "Données d'espèce incomplètes — vérification impossible."
        }

        if (reg.bannedSpecies.any { it.equals(normSlug, ignoreCase = true) }) {
            return LegalityStatus.BANNED to "Espèce explicitement bannie en ${reg.shortName}."
        }

        if (category == SpeciesCategory.MEGA || normSlug.contains("-mega")) {
            if (!reg.allowMega) {
                return LegalityStatus.OUT_OF_FORMAT to "Méga-Évolutions désactivées en ${reg.shortName}."
            }
            if (reg.allowedSpecies.isNotEmpty() && normSlug !in reg.allowedSpecies) {
                return LegalityStatus.OUT_OF_FORMAT to "Méga-Évolution absente du roster officiel de ${reg.shortName}."
            }
            return LegalityStatus.LEGAL to "Méga-Évolution autorisée en ${reg.shortName}."
        }

        if (reg.requireGen9Dex && !inGen9Dex) {
            return LegalityStatus.OUT_OF_FORMAT to "Absent du Pokédex jouable en ${reg.shortName}."
        }

        if (category == SpeciesCategory.MYTHICAL && !reg.allowMythical) {
            return LegalityStatus.BANNED to "Pokémon Fabuleux interdit en ${reg.shortName}."
        }

        if (category == SpeciesCategory.PARADOX && !reg.allowParadox) {
            return LegalityStatus.BANNED to "Pokémon Paradoxe interdit en ${reg.shortName}."
        }

        if (category == SpeciesCategory.SUB_LEGENDARY) {
            if (!reg.allowSubLegendaries) {
                return LegalityStatus.BANNED to "Sous-Légendaire interdit en ${reg.shortName}."
            }
            if (reg.allowedSubLegendaries.isNotEmpty() && normSlug !in reg.allowedSubLegendaries) {
                return LegalityStatus.OUT_OF_FORMAT to "Sous-Légendaire non inclus dans le pool autorisé de ${reg.shortName}."
            }
        }

        if (category == SpeciesCategory.RESTRICTED) {
            return if (reg.maxRestricted > 0) {
                LegalityStatus.RESTRICTED to "Légendaire Restreint autorisé (quota max : ${reg.maxRestricted})."
            } else {
                LegalityStatus.BANNED to "Légendaires Restreints interdits en ${reg.shortName}."
            }
        }

        if (reg.allowedSpecies.isNotEmpty() && normSlug !in reg.allowedSpecies) {
            return LegalityStatus.OUT_OF_FORMAT to "Absent du roster officiel de ${reg.shortName}."
        }

        if (!reg.isOfficialRosterVerified) {
            return LegalityStatus.UNVERIFIED to "Liste officielle de ${reg.shortName} non vérifiée intégralement."
        }

        return LegalityStatus.LEGAL to "Autorisé en ${reg.shortName}."
    }

    fun validateTeam(
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        includeOtherFormats: Boolean = true
    ): TeamValidationReport {
        val issues = mutableListOf<SlotValidationIssue>()
        val slotStatuses = mutableMapOf<String, PokemonLegalityResult>()
        var restrictedCount = 0

        val speciesSeen = mutableMapOf<String, Int>()
        val itemsSeen = mutableMapOf<String, Int>()

        if (!regulation.isOfficialRosterVerified && members.isNotEmpty()) {
            issues.add(
                SlotValidationIssue(
                    slotIndex = -1,
                    pokemonNameFr = regulation.shortName,
                    severity = IssueSeverity.UNVERIFIED,
                    messageFr = "Le pool officiel exact de ${regulation.shortName} n'est pas encore certifié localement."
                )
            )
        }

        members.forEachIndexed { idx, member ->
            val sp = member.species
            val legality = evaluateSpecies(sp, regulation, computeOtherFormats = includeOtherFormats)
            slotStatuses[member.uid] = legality

            when (legality.status) {
                LegalityStatus.RESTRICTED -> restrictedCount++
                LegalityStatus.UNVERIFIED -> issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.UNVERIFIED,
                        messageFr = "${sp.nameFr} : ${legality.reasonFr}"
                    )
                )
                LegalityStatus.BANNED, LegalityStatus.OUT_OF_FORMAT -> issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "${sp.nameFr} : ${legality.reasonFr}"
                    )
                )
                LegalityStatus.LEGAL -> Unit
            }

            // Species Clause using canonical baseSpeciesKey
            if (regulation.speciesClause) {
                val prev = speciesSeen[sp.baseSpeciesKey]
                if (prev != null) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Species Clause violée : doublon d'espèce (${sp.baseSpeciesKey}) avec le slot ${prev + 1}."
                        )
                    )
                } else {
                    speciesSeen[sp.baseSpeciesKey] = idx
                }
            }

            // Item Clause, Banned Items & Mega Stones
            val itemSlug = SpriteResolver.normalizeItemSlug(member.item)
            if (itemSlug.isNotBlank()) {
                if (regulation.itemClause) {
                    val prev = itemsSeen[itemSlug]
                    if (prev != null) {
                        issues.add(
                            SlotValidationIssue(
                                slotIndex = idx,
                                pokemonNameFr = sp.nameFr,
                                severity = IssueSeverity.ERROR,
                                messageFr = "Item Clause violée : ${PokemonDatabase.translateItemToFr(member.item)} déjà équipé au slot ${prev + 1}."
                            )
                        )
                    } else {
                        itemsSeen[itemSlug] = idx
                    }
                }
                if (regulation.bannedItems.any { SpriteResolver.normalizeItemSlug(it) == itemSlug }) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Objet banni en ${regulation.shortName} : ${member.item}."
                        )
                    )
                }
                if (!regulation.allowMega && itemSlug in RegulationsCatalog.MEGA_STONES) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Méga-Gemme (${member.item}) interdite lorsque Méga est OFF."
                        )
                    )
                }
            }

            // Mega simulation consistency
            if (member.simulateMega) {
                if (!regulation.allowMega) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Méga-Évolution active alors que la mécanique est interdite en ${regulation.shortName}."
                        )
                    )
                } else {
                    val megaForm = member.activeMegaForm
                    if (megaForm == null) {
                        issues.add(
                            SlotValidationIssue(
                                slotIndex = idx,
                                pokemonNameFr = sp.nameFr,
                                severity = IssueSeverity.ERROR,
                                messageFr = "${sp.nameFr} ne possède aucune Méga-Évolution."
                            )
                        )
                    } else if (regulation.allowedSpecies.isNotEmpty() &&
                        megaForm.megaSlug.lowercase() !in regulation.allowedSpecies
                    ) {
                        issues.add(
                            SlotValidationIssue(
                                slotIndex = idx,
                                pokemonNameFr = sp.nameFr,
                                severity = IssueSeverity.ERROR,
                                messageFr = "${megaForm.nameFr} n'est pas disponible dans le roster officiel de ${regulation.shortName}."
                            )
                        )
                    } else if (megaForm.megaStone.isNotBlank() &&
                        SpriteResolver.normalizeItemSlug(member.item) != SpriteResolver.normalizeItemSlug(megaForm.megaStone)
                    ) {
                        issues.add(
                            SlotValidationIssue(
                                slotIndex = idx,
                                pokemonNameFr = sp.nameFr,
                                severity = IssueSeverity.WARNING,
                                messageFr = "Méga simulée sans la gemme requise (${megaForm.megaStone})."
                            )
                        )
                    }
                }
            }

            // Tera check
            if (member.simulateTera && !regulation.allowTera) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "Téracristallisation désactivée en ${regulation.shortName}."
                    )
                )
            }

            // Level check
            if (member.level !in 1..100) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "Niveau invalide (${member.level}) : doit être compris entre 1 et 100."
                    )
                )
            } else if (member.level > regulation.defaultLevel) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.WARNING,
                        messageFr = "Niveau ${member.level} (le format ${regulation.shortName} applique le Nv. ${regulation.defaultLevel})."
                    )
                )
            }

            // Ability legality check
            if (sp.abilities.isNotEmpty() && member.ability.isNotBlank()) {
                val allowedAbilities = (sp.abilities + sp.megaForms.map { it.ability })
                    .map { PokemonDatabase.normalizeKey(it) }.toSet()
                val chosenKey = PokemonDatabase.normalizeKey(PokemonDatabase.normalizeAbilityToEn(member.ability))
                if (chosenKey !in allowedAbilities) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Talent illégal pour ${sp.nameFr} : ${member.ability}."
                        )
                    )
                }
            } else if (sp.abilities.isEmpty()) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.UNVERIFIED,
                        messageFr = "Liste des talents non disponible pour ${sp.nameFr}."
                    )
                )
            }

            // Moves validation: count, duplicates, banned, learnability, unknown move metadata
            if (member.moves.isEmpty()) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "${sp.nameFr} doit posséder au moins une attaque."
                    )
                )
            }
            if (member.moves.size > 4) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "Trop d'attaques (${member.moves.size}/4 max)."
                    )
                )
            }
            val seenMoves = mutableSetOf<String>()
            member.moves.forEach { mv ->
                val mvNorm = PokemonDatabase.normalizeKey(mv)
                if (!seenMoves.add(mvNorm)) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Attaque en double sur ${sp.nameFr} : $mv."
                        )
                    )
                }
                if (regulation.bannedMoves.any { PokemonDatabase.normalizeKey(it) == mvNorm }) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Attaque bannie en ${regulation.shortName} : $mv."
                        )
                    )
                }
                val moveData = MoveCatalog.findMove(mv)
                val learnable = sp.canLearnMove(moveData?.nameEn ?: mv)
                when (learnable) {
                    false -> issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Attaque illégale / non apprenable par ${sp.nameFr} : $mv."
                        )
                    )
                    null -> issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.UNVERIFIED,
                            messageFr = "Learnset de ${sp.nameFr} non vérifié pour « $mv »."
                        )
                    )
                    true -> Unit
                }
            }

            // EV or Pokémon Champions SP validation
            if (regulation.useStatPoints) {
                val spSpread = member.effectiveSpSpread
                val badSingle = spSpread.valuesList().firstOrNull { it < 0 || it > regulation.maxSingleSp }
                if (badSingle != null) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Stat Point invalide ($badSingle) : chaque stat est limitée à 0–${regulation.maxSingleSp} SP."
                        )
                    )
                }
                if (spSpread.total > regulation.maxTotalSp) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Total Stat Points (${spSpread.total}) dépasse le plafond officiel de ${regulation.maxTotalSp} SP."
                        )
                    )
                }
            } else {
                val badEv = member.evs.valuesList().firstOrNull { it < 0 || it > 252 }
                if (badEv != null) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "EV individuel hors bornes ($badEv) : doit être entre 0 et 252."
                        )
                    )
                }
                if (member.evs.total > 510) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Total EVs (${member.evs.total}) dépasse la limite officielle de 510."
                        )
                    )
                }
                val badIv = member.ivs.valuesList().firstOrNull { it < 0 || it > 31 }
                if (badIv != null) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "IV hors bornes ($badIv) : doit être entre 0 et 31."
                        )
                    )
                }
            }
        }

        // Restricted Quota check
        if (restrictedCount > regulation.maxRestricted) {
            issues.add(
                0,
                SlotValidationIssue(
                    slotIndex = -1,
                    pokemonNameFr = "Équipe",
                    severity = IssueSeverity.ERROR,
                    messageFr = "Quota Restreints dépassé : $restrictedCount/${regulation.maxRestricted} autorisés en ${regulation.shortName}."
                )
            )
        }

        val errorCount = issues.count { it.severity == IssueSeverity.ERROR }
        val unverifiedCount = issues.count { it.severity == IssueSeverity.UNVERIFIED }

        val status = when {
            members.isEmpty() -> ValidationStatus.EMPTY
            errorCount > 0 -> ValidationStatus.NON_CONFORME
            unverifiedCount > 0 -> ValidationStatus.VERIFICATION_INCOMPLETE
            else -> ValidationStatus.CONFORME
        }

        val isCompliant = status == ValidationStatus.CONFORME

        val summary = when (status) {
            ValidationStatus.EMPTY -> "${regulation.shortName} · Ajoutez des Pokémon"
            ValidationStatus.CONFORME -> "Conforme · ${regulation.shortName}" +
                (if (regulation.useStatPoints) " · SP ${regulation.maxTotalSp}" else "") +
                (if (regulation.maxRestricted > 0) " · Restreints $restrictedCount/${regulation.maxRestricted}" else "")
            ValidationStatus.VERIFICATION_INCOMPLETE ->
                "Vérification incomplète ($unverifiedCount) · ${regulation.shortName}"
            ValidationStatus.NON_CONFORME ->
                "$errorCount erreur${if (errorCount > 1) "s" else ""} · ${regulation.shortName}"
        }

        val compatibleRegIds = if (status == ValidationStatus.NON_CONFORME && includeOtherFormats && members.isNotEmpty()) {
            findCompatibleRegulations(members, regulation.id).map { it.id }
        } else {
            emptyList()
        }

        return TeamValidationReport(
            status = status,
            isCompliant = isCompliant,
            restrictedCount = restrictedCount,
            maxRestricted = regulation.maxRestricted,
            slotStatuses = slotStatuses,
            issues = issues,
            summaryFr = summary,
            compatibleRegulationIds = compatibleRegIds
        )
    }

    /**
     * Finds preset regulations where this entire team is legal (preferring strict full compliance,
     * falling back to formats where at least every species in the team is playable).
     */
    fun findCompatibleRegulations(
        members: List<TeamMember>,
        currentRegulationId: String,
        allRegulations: List<RegulationRuleset> = RegulationsCatalog.ALL_PRESETS
    ): List<RegulationRuleset> {
        if (members.isEmpty()) return emptyList()
        val candidates = allRegulations.filter { it.id != currentRegulationId && !it.isCustom }
        val fullyCompliant = candidates.filter { reg ->
            validateTeam(members, reg, includeOtherFormats = false).status == ValidationStatus.CONFORME
        }
        if (fullyCompliant.isNotEmpty()) return fullyCompliant
        return candidates.filter { reg ->
            val restricted = members.count { evaluateSpeciesStatus(it.species, reg) == LegalityStatus.RESTRICTED }
            restricted <= reg.maxRestricted && members.all { isSpeciesPlayable(it.species, reg) }
        }
    }

    /**
     * Automatically adapts a non-compliant team so that every slot complies with [regulation]:
     * - Replaces out-of-format / banned / duplicate / excess-restricted Pokémon with legal meta staples
     *   matching role or typing when possible.
     * - Replaces banned or duplicate items (Item Clause) and disables disallowed Tera / Mega toggles.
     * - Normalizes level and EV / SP budgets.
     */
    fun adaptTeamToRegulation(
        members: List<TeamMember>,
        regulation: RegulationRuleset
    ): Pair<List<TeamMember>, List<String>> {
        if (members.isEmpty()) return emptyList<TeamMember>() to emptyList()

        val legalPool = MetaDataset.legalThreatsFor(regulation)
            .mapNotNull { entry ->
                val sp = PokemonDatabase.findBySlug(entry.slug) ?: return@mapNotNull null
                entry to sp
            }
        val fallbackItems = listOf(
            "Leftovers", "Sitrus Berry", "Focus Sash", "Life Orb", "Assault Vest",
            "Choice Scarf", "Covert Cloak", "Safety Goggles", "Rocky Helmet", "Heavy-Duty Boots"
        )

        val usedSpecies = mutableSetOf<String>()
        val usedItems = mutableSetOf<String>()
        var restrictedUsed = 0
        val changes = mutableListOf<String>()
        val adapted = mutableListOf<TeamMember>()

        // Reserve already-legal unique species so replacements never collide with kept teammates
        val keptSpeciesKeys = members.mapNotNull { m ->
            val st = evaluateSpeciesStatus(m.species, regulation)
            if (st == LegalityStatus.LEGAL || st == LegalityStatus.RESTRICTED) m.species.baseSpeciesKey else null
        }.toMutableSet()

        fun pickLegalItem(preferred: String, species: PokemonSpecies, allowMega: Boolean): String {
            fun isItemOk(itemName: String): Boolean {
                val slug = SpriteResolver.normalizeItemSlug(itemName)
                if (slug.isBlank()) return true
                if (slug in regulation.bannedItems) return false
                if (regulation.itemClause && slug in usedItems) return false
                if (slug in RegulationsCatalog.MEGA_STONES) {
                    if (!allowMega) return false
                    val mega = species.megaForm ?: return false
                    if (regulation.allowedSpecies.isNotEmpty() && mega.megaSlug !in regulation.allowedSpecies) return false
                    if (SpriteResolver.normalizeItemSlug(mega.megaStone) != slug) return false
                }
                return true
            }
            if (preferred.isNotBlank() && isItemOk(preferred)) {
                usedItems.add(SpriteResolver.normalizeItemSlug(preferred))
                return preferred
            }
            val candidate = fallbackItems.firstOrNull { isItemOk(it) } ?: ""
            if (candidate.isNotBlank()) usedItems.add(SpriteResolver.normalizeItemSlug(candidate))
            return candidate
        }

        for (member in members) {
            val st = evaluateSpeciesStatus(member.species, regulation)
            val speciesDup = regulation.speciesClause && member.species.baseSpeciesKey in usedSpecies
            val restrictedOverflow = st == LegalityStatus.RESTRICTED && restrictedUsed >= regulation.maxRestricted
            val needsSpeciesSwap = (st != LegalityStatus.LEGAL && st != LegalityStatus.RESTRICTED) ||
                speciesDup || restrictedOverflow

            if (needsSpeciesSwap) {
                val origMeta = MetaDataset.ALL_META_ENTRIES.firstOrNull { it.slug == member.species.slug }
                val origTypes = member.species.types.toSet()
                val replacement = legalPool
                    .filter { (_, sp) ->
                        val candStatus = evaluateSpeciesStatus(sp, regulation)
                        val fitsSpecies = !regulation.speciesClause ||
                            (sp.baseSpeciesKey !in usedSpecies && sp.baseSpeciesKey !in keptSpeciesKeys)
                        val fitsRestricted = candStatus != LegalityStatus.RESTRICTED || restrictedUsed < regulation.maxRestricted
                        (candStatus == LegalityStatus.LEGAL || candStatus == LegalityStatus.RESTRICTED) &&
                            fitsSpecies && fitsRestricted
                    }
                    .maxByOrNull { (entry, sp) ->
                        var score = entry.usagePercent
                        if (origMeta != null && entry.archetype == origMeta.archetype) score += 25.0
                        if (sp.types.any { it in origTypes }) score += 12.0
                        score
                    }
                    ?: legalPool.firstOrNull { (_, sp) ->
                        val candStatus = evaluateSpeciesStatus(sp, regulation)
                        val fitsSpecies = !regulation.speciesClause || sp.baseSpeciesKey !in usedSpecies
                        val fitsRestricted = candStatus != LegalityStatus.RESTRICTED || restrictedUsed < regulation.maxRestricted
                        (candStatus == LegalityStatus.LEGAL || candStatus == LegalityStatus.RESTRICTED) &&
                            fitsSpecies && fitsRestricted
                    }

                if (replacement != null) {
                    val (entry, sp) = replacement
                    usedSpecies.add(sp.baseSpeciesKey)
                    keptSpeciesKeys.add(sp.baseSpeciesKey)
                    if (evaluateSpeciesStatus(sp, regulation) == LegalityStatus.RESTRICTED) restrictedUsed++
                    val item = pickLegalItem(entry.item, sp, regulation.allowMega)
                    val legalMega = regulation.allowMega && sp.megaForm != null &&
                        SpriteResolver.normalizeItemSlug(sp.megaForm.megaStone) == SpriteResolver.normalizeItemSlug(item) &&
                        (regulation.allowedSpecies.isEmpty() || sp.megaForm.megaSlug in regulation.allowedSpecies)
                    val cleanEvs = entry.evs
                    val cleanSp = if (regulation.useStatPoints) cleanEvs.toChampionsSp() else null
                    adapted.add(
                        TeamMember(
                            uid = member.uid.ifBlank { UUID.randomUUID().toString() },
                            species = sp,
                            item = item,
                            ability = entry.ability.ifBlank { sp.abilities.firstOrNull().orEmpty() },
                            level = regulation.defaultLevel,
                            teraType = entry.teraType,
                            nature = entry.nature,
                            evs = cleanEvs,
                            ivs = StatSpread.PERFECT_IVS,
                            spSpread = cleanSp,
                            moves = entry.moves.take(4),
                            simulateTera = false,
                            simulateMega = legalMega
                        )
                    )
                    changes.add("${member.species.nameFr} → ${sp.nameFr}")
                }
            } else {
                usedSpecies.add(member.species.baseSpeciesKey)
                if (st == LegalityStatus.RESTRICTED) restrictedUsed++
                val cleanItem = pickLegalItem(member.item, member.species, regulation.allowMega)
                if (SpriteResolver.normalizeItemSlug(cleanItem) != SpriteResolver.normalizeItemSlug(member.item)) {
                    val oldFr = PokemonDatabase.translateItemToFr(member.item).ifBlank { "Sans objet" }
                    val newFr = PokemonDatabase.translateItemToFr(cleanItem).ifBlank { "Sans objet" }
                    changes.add("${member.species.nameFr} ($oldFr → $newFr)")
                }
                val legalMega = regulation.allowMega && member.simulateMega && member.activeMegaForm != null &&
                    (regulation.allowedSpecies.isEmpty() || member.activeMegaForm!!.megaSlug in regulation.allowedSpecies)
                val fixedSp = if (regulation.useStatPoints) {
                    val cur = member.effectiveSpSpread
                    if (cur.total > regulation.maxTotalSp || cur.valuesList().any { it < 0 || it > regulation.maxSingleSp }) {
                        member.evs.toChampionsSp()
                    } else cur
                } else member.spSpread
                val fixedEvs = if (!regulation.useStatPoints &&
                    (member.evs.total > 510 || member.evs.valuesList().any { it < 0 || it > 252 })
                ) {
                    StatSpread.ZERO_EVS
                } else member.evs
                val fixedIvs = StatSpread(
                    hp = member.ivs.hp.coerceIn(0, 31),
                    atk = member.ivs.atk.coerceIn(0, 31),
                    def = member.ivs.def.coerceIn(0, 31),
                    spa = member.ivs.spa.coerceIn(0, 31),
                    spd = member.ivs.spd.coerceIn(0, 31),
                    spe = member.ivs.spe.coerceIn(0, 31)
                )
                adapted.add(
                    member.copy(
                        item = cleanItem,
                        level = regulation.defaultLevel,
                        evs = fixedEvs,
                        ivs = fixedIvs,
                        spSpread = fixedSp,
                        simulateTera = if (regulation.allowTera) member.simulateTera else false,
                        simulateMega = legalMega
                    )
                )
            }
        }

        return adapted to changes
    }
}
