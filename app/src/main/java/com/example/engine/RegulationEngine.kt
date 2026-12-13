package com.example.engine

import com.example.data.*
import com.example.model.*
import com.example.data.RegulationRuleset
import com.example.data.RegulationsCatalog
import com.example.model.PokedexIndexEntry
import com.example.model.PokemonSpecies
import com.example.model.SpeciesCategory
import com.example.model.TeamMember
import com.example.utils.SpriteResolver

enum class LegalityStatus(val labelFr: String) {
    LEGAL("Admissible"),
    RESTRICTED("Restreint"),
    BANNED("Banni"),
    OUT_OF_FORMAT("Hors format")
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

enum class IssueSeverity { ERROR, WARNING }

enum class Compliance(val label: String) {
    VALID("Conforme"), INVALID("Non conforme"), UNKNOWN("Vérification incomplète")
}

data class TeamValidationReport(
    val compliance: Compliance,
    val isCompliant: Boolean,
    val restrictedCount: Int,
    val maxRestricted: Int,
    val slotStatuses: Map<String, PokemonLegalityResult>,
    val issues: List<SlotValidationIssue>,
    val summaryFr: String
)

object RegulationEngine {

    fun evaluateSpecies(
        slug: String,
        category: SpeciesCategory,
        inGen9Dex: Boolean,
        regulation: RegulationRuleset,
        allRegulations: List<RegulationRuleset> = RegulationsCatalog.ALL_PRESETS
    ): PokemonLegalityResult {
        val (status, reason) = checkSingleRule(slug, category, inGen9Dex, regulation)
        val otherFormats = allRegulations
            .filter { it.id != regulation.id && !it.isCustom }
            .filter { checkSingleRule(slug, category, inGen9Dex, it).first.let { st -> st == LegalityStatus.LEGAL || st == LegalityStatus.RESTRICTED } }
            .map { it.shortName }

        return PokemonLegalityResult(
            status = status,
            reasonFr = reason,
            allowedInOtherFormats = otherFormats
        )
    }

    fun evaluateSpecies(
        species: PokemonSpecies,
        regulation: RegulationRuleset,
        allRegulations: List<RegulationRuleset> = RegulationsCatalog.ALL_PRESETS
    ): PokemonLegalityResult = evaluateSpecies(
        slug = species.slug,
        category = species.category,
        inGen9Dex = species.inGen9Dex,
        regulation = regulation,
        allRegulations = allRegulations
    )

    fun evaluateIndexEntry(
        entry: PokedexIndexEntry,
        regulation: RegulationRuleset
    ): PokemonLegalityResult = evaluateSpecies(
        slug = entry.slug,
        category = entry.category,
        inGen9Dex = entry.inGen9Dex,
        regulation = regulation
    )

    private fun checkSingleRule(
        slug: String,
        category: SpeciesCategory,
        inGen9Dex: Boolean,
        reg: RegulationRuleset
    ): Pair<LegalityStatus, String> {
        val normSlug = slug.lowercase()
        val sp = Catalog.resolve(slug)
        val form = Catalog.forms[sp?.catalogKey]
        if (reg.champions && form != null && !form.champions)
            return LegalityStatus.OUT_OF_FORMAT to "Absent de la liste Showdown M-D."
        if (reg.allowedSpecies?.none { Catalog.key(it) == Catalog.key(slug) || Catalog.key(it)==sp?.catalogKey } == true)
            return LegalityStatus.OUT_OF_FORMAT to "Hors liste autorisée."
        if (reg.id in setOf("smogon_ou","smogon_uu","smogon_ubers") && (form?.tier=="AG" ||
            (reg.id!="smogon_ubers" && form?.tier=="Uber") || (reg.id=="smogon_uu" && form?.tier in setOf("OU","UUBL"))))
            return LegalityStatus.BANNED to "Tier exclu : "+form?.tier

        if (reg.bannedSpecies.any { it.equals(normSlug, ignoreCase = true) || (sp!=null && Catalog.resolve(it)?.slug==sp.slug) }) {
            return LegalityStatus.BANNED to "Espèce explicitement bannie en ${reg.shortName}."
        }

        if (category == SpeciesCategory.MEGA || normSlug.contains("-mega")) {
            if (!reg.allowMega) {
                return LegalityStatus.OUT_OF_FORMAT to "Méga-Évolutions désactivées en ${reg.shortName}."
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

        if (category == SpeciesCategory.SUB_LEGENDARY && !reg.allowSubLegendaries) {
            return LegalityStatus.BANNED to "Sous-Légendaire interdit en ${reg.shortName}."
        }

        if (category == SpeciesCategory.RESTRICTED) {
            return if (reg.maxRestricted > 0) {
                LegalityStatus.RESTRICTED to "Légendaire Restreint autorisé (quota max : ${reg.maxRestricted})."
            } else {
                LegalityStatus.BANNED to "Légendaires Restreints interdits en ${reg.shortName}."
            }
        }

        return LegalityStatus.LEGAL to "Autorisé en ${reg.shortName}."
    }

    fun validateTeam(
        members: List<TeamMember>,
        regulation: RegulationRuleset
    ): TeamValidationReport {
        val issues = mutableListOf<SlotValidationIssue>()
        val slotStatuses = mutableMapOf<String, PokemonLegalityResult>()
        var restrictedCount = 0

        val speciesSeen = mutableMapOf<String, Int>()
        val itemsSeen = mutableMapOf<String, Int>()
        fun global(msg: String, severity: IssueSeverity = IssueSeverity.ERROR) {
            issues.add(SlotValidationIssue(-1,"Équipe",severity,msg))
        }
        if (members.size !in regulation.minTeam..regulation.maxTeam)
            global("Effectif requis : "+regulation.minTeam+" à "+regulation.maxTeam, if (members.size < regulation.minTeam) IssueSeverity.WARNING else IssueSeverity.ERROR)
        if (members.count { it.simulateMega } > 1 || members.count { it.simulateTera } > 1)
            global("Une seule activation par mécanique en combat.")
        if (!regulation.champions && !regulation.isCustom) global("Listes et combinaisons du règlement non exhaustives.",IssueSeverity.WARNING)
        if (regulation.isCustom && (regulation.allowedSpecies==null || regulation.allowedMoves==null ||
            regulation.allowedItems==null || regulation.allowedAbilities==null)) global("Listes personnalisées incomplètes.",IssueSeverity.WARNING)

        members.forEachIndexed { idx, member ->
            val sp = member.species
            val legality = evaluateSpecies(sp, regulation)
            slotStatuses[member.uid] = legality

            if (legality.status == LegalityStatus.RESTRICTED) {
                restrictedCount++
            } else if (!legality.isPlayable) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "${sp.nameFr} : ${legality.reasonFr}"
                    )
                )
            }

            fun issue(message: String, unknown: Boolean = false) {
                issues.add(SlotValidationIssue(idx,sp.nameFr,if (unknown) IssueSeverity.WARNING else IssueSeverity.ERROR, sp.nameFr+" · "+message))
            }
            fun allowed(list: Set<String>?, value: String) = list == null || list.any { Catalog.key(it)==Catalog.key(value) }
            val form = Catalog.forms[sp.catalogKey]
            if (regulation.champions && member.nickname.isNotBlank() &&
                members.count { it.nickname.equals(member.nickname,true) }>1)issue("Surnom déjà utilisé")
            if (regulation.champions && member.nickname.isNotBlank() && Catalog.resolve(member.nickname)?.let { it.baseSpeciesKey!=sp.baseSpeciesKey }==true)
                issue("Surnom d’une autre espèce")
            if (form == null) issue("Fiche non vérifiée",true)
            if (member.level !in 1..100) issue("Niveau invalide")
            if (regulation.champions) {
                if (member.points.values().any { it !in 0..32 } || member.points.total > 66) issue("Maximum 32 points par statistique, 66 en tout")
            } else {
                if (member.evs.values().any { it !in 0..252 }) issue("EV hors limites")
                if (member.ivs.values().any { it !in 0..31 }) issue("IV hors limites")
            }
            val ab = Catalog.ability(member.ability)
            if (member.ability.isBlank() || ab==null) issue("Talent non identifié",true)
            else if (ab.en !in sp.abilities || regulation.bannedAbilities.any { Catalog.key(it)==ab.id } ||
                !allowed(regulation.allowedAbilities,ab.en) || regulation.champions && !ab.champions)
                issue("Talent incompatible : "+member.ability)
            val item = Catalog.item(member.item)
            if (member.item.isNotBlank()) {
                if (item==null) issue("Objet inconnu : "+member.item,true)
                else if (!allowed(regulation.allowedItems,item.en) || regulation.champions && !item.champions ||
                    regulation.requireGen9Dex && !item.sv) issue("Objet indisponible : "+member.item)
            }
            if (sp.requiredItem.isNotEmpty() && item?.en!=sp.requiredItem) issue("Objet requis : "+sp.requiredItem)
            if (!form?.requiredMove.isNullOrEmpty() && form?.requiredMove !in member.moves) issue("Attaque de transformation manquante")
            if (sp.battleOnly || sp.category==SpeciesCategory.MEGA) issue("Sélectionnez la forme de départ et simulez la transformation")
            if (member.simulateMega && (member.selectedMega==null || member.simulateTera || !regulation.allowMega))
                issue("Transformation incompatible avec la forme, l’objet ou le règlement")
            if (member.simulateMega && !evaluateSpecies(member.activeSlug,SpeciesCategory.MEGA,false,regulation).isPlayable)
                issue("Méga-Évolution hors format")
            if (member.moves.isEmpty()) issue("Aucune attaque",true)
            if (member.moves.size>4 || member.moves.map { PokemonDatabase.findMove(it)?.id ?: Catalog.key(it) }.distinct().size != member.moves.size)
                issue("Attaques en double ou trop nombreuses")
            for (mv in member.moves) {
                val move = PokemonDatabase.findMove(mv)
                if (move==null) issue("Attaque inconnue : "+mv,true)
                else if (regulation.id.startsWith("smogon_") && move.id in setOf("fissure","sheer-cold","guillotine","horn-drill","double-team","minimize"))
                    issue("Clause de combat : "+mv)
                else if (!allowed(regulation.allowedMoves,move.nameEn)) issue("Attaque hors liste : "+mv)
                else when (Catalog.learnable(sp,mv,regulation)) {
                    false -> issue("Attaque incompatible : "+mv)
                    null -> issue("Apprentissage non vérifié : "+mv,true)
                    true -> Unit
                }
            }

            // Species Clause
            if (regulation.speciesClause) {
                val prev = speciesSeen[sp.baseSpeciesKey]
                if (prev != null) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.ERROR,
                            messageFr = "Species Clause violée : doublon d'espèce avec le slot ${prev + 1}."
                        )
                    )
                } else {
                    speciesSeen[sp.baseSpeciesKey] = idx
                }
            }

            // Item Clause & Banned Items & Mega Stones
            val itemSlug = SpriteResolver.normalizeItemSlug(PokemonDatabase.normalizeItemToEn(member.item))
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

            // Mega simulation check
            if (member.simulateMega && !regulation.allowMega) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.WARNING,
                        messageFr = "Simulation Méga active alors que les Méga-Évolutions sont désactivées."
                    )
                )
            }

            // Tera check
            if (member.simulateTera && !regulation.allowTera) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "Téracristallisation désactivée dans cette réglementation."
                    )
                )
            }

            // Level check
            if (!regulation.champions && member.level > regulation.defaultLevel) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.WARNING,
                        messageFr = "Niveau ${member.level} (le format ${regulation.shortName} applique le Nv. ${regulation.defaultLevel})."
                    )
                )
            }

            // Banned moves check
            member.moves.forEach { mv ->
                val mvNorm = PokemonDatabase.normalizeKey(mv)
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
            }

            // EV total check
            if (!regulation.champions && member.evs.total > 510) {
                issues.add(
                    SlotValidationIssue(
                        slotIndex = idx,
                        pokemonNameFr = sp.nameFr,
                        severity = IssueSeverity.ERROR,
                        messageFr = "Total EVs (${member.evs.total}) dépasse la limite officielle de 510."
                    )
                )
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
        val status = when {
            errorCount > 0 -> Compliance.INVALID
            members.isEmpty() || issues.isNotEmpty() -> Compliance.UNKNOWN
            else -> Compliance.VALID
        }
        val summary = status.label + " · " + regulation.shortName + if (regulation.champions) " (Showdown)" else ""

        return TeamValidationReport(
            compliance = status,
            isCompliant = status == Compliance.VALID,
            restrictedCount = restrictedCount,
            maxRestricted = regulation.maxRestricted,
            slotStatuses = slotStatuses,
            issues = issues,
            summaryFr = summary
        )
    }
}
