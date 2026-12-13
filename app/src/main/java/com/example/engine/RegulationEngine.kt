package com.example.engine

import com.example.data.MoveCatalog
import com.example.data.PokemonDatabase
import com.example.data.RegulationRuleset
import com.example.data.RegulationsCatalog
import com.example.model.PokedexIndexEntry
import com.example.model.PokemonSpecies
import com.example.model.SpeciesCategory
import com.example.model.TeamMember
import com.example.utils.SpriteResolver

enum class LegalityStatus(val labelFr: String) {
    LEGAL("Légal"),
    RESTRICTED("Restreint"),
    BANNED("Banni"),
    OUT_OF_FORMAT("Hors format"),
    UNVERIFIED("Non vérifié")
}

enum class ValidationStatus(val labelFr: String) {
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
    val summaryFr: String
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
        allRegulations: List<RegulationRuleset> = RegulationsCatalog.ALL_PRESETS
    ): PokemonLegalityResult {
        val (status, reason) = checkSingleRule(slug, category, inGen9Dex, isDataComplete, regulation)
        val otherFormats = allRegulations
            .filter { it.id != regulation.id && !it.isCustom }
            .filter {
                checkSingleRule(slug, category, inGen9Dex, isDataComplete, it).first.let { st ->
                    st == LegalityStatus.LEGAL || st == LegalityStatus.RESTRICTED
                }
            }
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
        isDataComplete = species.isDataComplete,
        allRegulations = allRegulations
    )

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

        if (!reg.isOfficialRosterVerified) {
            return LegalityStatus.UNVERIFIED to "Liste officielle de ${reg.shortName} non vérifiée intégralement."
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
            val legality = evaluateSpecies(sp, regulation)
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
                if (moveData == null) {
                    issues.add(
                        SlotValidationIssue(
                            slotIndex = idx,
                            pokemonNameFr = sp.nameFr,
                            severity = IssueSeverity.UNVERIFIED,
                            messageFr = "Attaque « $mv » absente du catalogue de dégâts — vérification partielle."
                        )
                    )
                }
                when (sp.canLearnMove(moveData?.nameEn ?: mv)) {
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
            members.isEmpty() -> ValidationStatus.VERIFICATION_INCOMPLETE
            errorCount > 0 -> ValidationStatus.NON_CONFORME
            unverifiedCount > 0 -> ValidationStatus.VERIFICATION_INCOMPLETE
            else -> ValidationStatus.CONFORME
        }

        val isCompliant = status == ValidationStatus.CONFORME

        val summary = when {
            members.isEmpty() -> "Ajoutez des Pokémon pour valider l'équipe."
            status == ValidationStatus.CONFORME -> "Équipe 100 % conforme (${regulation.shortName})" +
                (if (regulation.useStatPoints) " • SP ${regulation.maxTotalSp}" else "") +
                (if (regulation.maxRestricted > 0) " • Restreints $restrictedCount/${regulation.maxRestricted}" else "")
            status == ValidationStatus.VERIFICATION_INCOMPLETE ->
                "Vérification incomplète ($unverifiedCount point${if (unverifiedCount > 1) "s" else ""} non vérifié${if (unverifiedCount > 1) "s" else ""}) — ${regulation.shortName}"
            else -> "$errorCount erreur${if (errorCount > 1) "s" else ""} de conformité détectée${if (errorCount > 1) "s" else ""} en ${regulation.shortName}"
        }

        return TeamValidationReport(
            status = status,
            isCompliant = isCompliant,
            restrictedCount = restrictedCount,
            maxRestricted = regulation.maxRestricted,
            slotStatuses = slotStatuses,
            issues = issues,
            summaryFr = summary
        )
    }
}
