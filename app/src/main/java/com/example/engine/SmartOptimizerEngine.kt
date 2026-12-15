package com.example.engine

import com.example.data.*
import com.example.model.*
import java.util.UUID

enum class OptimizationOrientation(
    val labelFr: String,
    val descriptionFr: String
) {
    BALANCED("Équilibré", "Synergie globale, couverture défensive et pression offensive"),
    OFFENSIVE("Offensif", "Maximise la pression offensive, le speed control et les KOs"),
    DEFENSIVE("Défensif", "Réduit les faiblesses critiques et renforce les switch-ins"),
    ANTI_META("Anti-méta", "Cible en priorité le top des menaces Live Meta du format"),
    SPEED_CONTROL("Vitesse & Tempo", "Ajoute Vent Arrière, priorités et menaces rapides"),
    TRICK_ROOM("Distorsion", "Optimise les profils lents et poseurs de Distorsion")
}

data class OptimizationConfig(
    val lockedMemberUids: Set<String> = emptySet(),
    val orientation: OptimizationOrientation = OptimizationOrientation.BALANCED,
    val maxReplacements: Int = 2
)

data class OptimizerSlotSwap(
    val slotIndex: Int,
    val outgoing: TeamMember,
    val incoming: TeamMember,
    val reasonFr: String
)

data class OptimizerProposal(
    val id: String,
    val titleFr: String,
    val subtitleFr: String,
    val orientation: OptimizationOrientation,
    val proposedMembers: List<TeamMember>,
    val swaps: List<OptimizerSlotSwap>,
    val beforeScores: TeamScores,
    val afterScores: TeamScores,
    val criticalThreatsBefore: Int,
    val criticalThreatsAfter: Int,
    val gainsFr: List<String>,
    val tradeoffsFr: List<String>,
    val justificationsFr: List<String>
) {
    val overallDelta: Int get() = afterScores.overall - beforeScores.overall
    val defenseDelta: Int get() = afterScores.defense - beforeScores.defense
    val offenseDelta: Int get() = afterScores.offense - beforeScores.offense
    val synergyDelta: Int get() = afterScores.synergy - beforeScores.synergy
}

/**
 * PokéMeta Pro — Smart Optimizer Engine.
 * Deterministic, 100% legality-verified team optimization respecting locked slots,
 * replacement budget, strategic orientation, and Live Meta threats.
 * Never mutates the active roster directly — returns verifiable before/after proposals.
 */
object SmartOptimizerEngine {

    fun generateProposals(
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        config: OptimizationConfig,
        liveMeta: LiveMetaSnapshot? = null,
        battleContext: BattleContext = BattleContext.fromRegulation(regulation)
    ): List<OptimizerProposal> {
        if (members.isEmpty()) return emptyList()

        val usageOverrides = liveMeta?.usageOverrides.orEmpty()
        val beforeAnalysis = ThreatAndRecommenderEngine.runFullAnalysis(
            members = members,
            regulation = regulation,
            battleContext = battleContext,
            liveUsageOverrides = usageOverrides
        )
        val criticalBefore = beforeAnalysis.threats.count { it.severity == ThreatSeverity.CRITICAL }

        val unlockedIndices = members.indices.filter { idx ->
            val m = members[idx]
            !m.isLocked && m.uid !in config.lockedMemberUids
        }
        val effectiveBudget = config.maxReplacements.coerceIn(0, unlockedIndices.size)
        if (effectiveBudget == 0) return emptyList()

        // Rank unlocked slots by vulnerability / weakest contribution first
        val rankedSlots = unlockedIndices.sortedByDescending { idx ->
            val m = members[idx]
            var priority = 0.0
            if (m.uid == beforeAnalysis.weakestLinkUid) priority += 50.0
            val memberName = m.species.nameFr
            val threatenedHits = beforeAnalysis.threats.count {
                it.severity == ThreatSeverity.CRITICAL && it.mostThreatenedSlotFr == memberName
            }
            priority += threatenedHits * 15.0
            // Lower usage / weaker BST slightly increases swap eligibility
            priority += (600 - m.activeBaseStats.bst).coerceAtLeast(0) / 30.0
            priority
        }

        // Legal candidate pool sorted by Live Meta usage & orientation affinity
        val legalEntries = MetaDataset.legalThreatsFor(regulation)
            .map { entry ->
                val liveUsage = usageOverrides[entry.slug]
                if (liveUsage != null) entry.copy(usagePercent = liveUsage) else entry
            }
            .sortedByDescending { it.usagePercent }

        // Produce up to 3 complementary proposals
        val strategies = listOf(
            Triple(
                "primary",
                "Optimisation ${config.orientation.labelFr}",
                config.orientation
            ),
            Triple(
                "antimeta",
                "Correction Menaces Critiques",
                if (config.orientation == OptimizationOrientation.ANTI_META) OptimizationOrientation.DEFENSIVE else OptimizationOrientation.ANTI_META
            ),
            Triple(
                "synergy",
                "Synergie & Couverture Maximale",
                if (config.orientation == OptimizationOrientation.BALANCED) OptimizationOrientation.SPEED_CONTROL else OptimizationOrientation.BALANCED
            )
        )

        val proposals = mutableListOf<OptimizerProposal>()
        val seenSignatures = mutableSetOf<String>()

        for ((key, title, strategyOrientation) in strategies) {
            val proposal = buildSingleProposal(
                id = "opt_${key}_${strategyOrientation.name.lowercase()}",
                titleFr = title,
                orientation = strategyOrientation,
                baseMembers = members,
                rankedUnlockedSlots = rankedSlots,
                maxSwaps = effectiveBudget,
                regulation = regulation,
                battleContext = battleContext,
                usageOverrides = usageOverrides,
                liveMeta = liveMeta,
                candidates = legalEntries,
                beforeAnalysis = beforeAnalysis,
                criticalBefore = criticalBefore,
                excludeFirstSlugs = proposals.flatMap { p -> p.swaps.map { it.incoming.species.slug } }.toSet()
            )
            if (proposal != null) {
                val sig = proposal.proposedMembers.map { it.species.slug }.sorted().joinToString(",")
                if (seenSignatures.add(sig)) {
                    proposals.add(proposal)
                }
            }
        }

        return proposals.sortedByDescending {
            it.overallDelta * 3 + (it.criticalThreatsBefore - it.criticalThreatsAfter) * 8
        }
    }

    private fun buildSingleProposal(
        id: String,
        titleFr: String,
        orientation: OptimizationOrientation,
        baseMembers: List<TeamMember>,
        rankedUnlockedSlots: List<Int>,
        maxSwaps: Int,
        regulation: RegulationRuleset,
        battleContext: BattleContext,
        usageOverrides: Map<String, Double>,
        liveMeta: LiveMetaSnapshot?,
        candidates: List<MetaThreatEntry>,
        beforeAnalysis: FullCompetitiveAnalysis,
        criticalBefore: Int,
        excludeFirstSlugs: Set<String>
    ): OptimizerProposal? {
        val working = baseMembers.toMutableList()
        val swaps = mutableListOf<OptimizerSlotSwap>()
        var currentAnalysis = beforeAnalysis

        for (slotIdx in rankedUnlockedSlots.take(maxSwaps)) {
            val outgoing = working[slotIdx]
            val existingBaseKeys = working.mapIndexedNotNull { i, m ->
                if (i == slotIdx) null else m.species.baseSpeciesKey
            }.toSet()
            val usedItems = working.mapIndexedNotNull { i, m ->
                if (i == slotIdx) null else m.item.lowercase().takeIf { it.isNotBlank() }
            }.toSet()

            val pool = candidates
                .asSequence()
                .filter { entry ->
                    val sp = PokemonDatabase.findBySlug(entry.slug) ?: return@filter false
                    sp.baseSpeciesKey !in existingBaseKeys &&
                        sp.slug != outgoing.species.slug &&
                        (excludeFirstSlugs.isEmpty() || sp.slug !in excludeFirstSlugs || swaps.isNotEmpty())
                }
                .sortedByDescending { orientationAffinity(it, orientation) }
                .take(18)
                .toList()

            var bestCandidate: TeamMember? = null
            var bestEvalScore = Double.NEGATIVE_INFINITY
            var bestAnalysis: FullCompetitiveAnalysis? = null

            val baselineObjective = objectiveScore(currentAnalysis, orientation)

            for (entry in pool) {
                val candidate = instantiateLegalCandidate(entry, regulation, usedItems, liveMeta) ?: continue
                val trial = working.toMutableList().apply { set(slotIdx, candidate) }
                val validation = RegulationEngine.validateTeam(trial, regulation)
                if (validation.issues.any { it.severity == IssueSeverity.ERROR }) continue

                val trialAnalysis = ThreatAndRecommenderEngine.runFullAnalysis(
                    members = trial,
                    regulation = regulation,
                    battleContext = battleContext,
                    liveUsageOverrides = usageOverrides
                )
                val obj = objectiveScore(trialAnalysis, orientation)
                if (obj > bestEvalScore && obj >= baselineObjective - 1.5) {
                    bestEvalScore = obj
                    bestCandidate = candidate
                    bestAnalysis = trialAnalysis
                }
            }

            if (bestCandidate != null && bestAnalysis != null) {
                val reason = buildSwapReason(outgoing, bestCandidate, currentAnalysis, bestAnalysis, orientation)
                working[slotIdx] = bestCandidate
                swaps.add(
                    OptimizerSlotSwap(
                        slotIndex = slotIdx,
                        outgoing = outgoing,
                        incoming = bestCandidate,
                        reasonFr = reason
                    )
                )
                currentAnalysis = bestAnalysis
            }
        }

        if (swaps.isEmpty()) return null

        val criticalAfter = currentAnalysis.threats.count { it.severity == ThreatSeverity.CRITICAL }
        val gains = mutableListOf<String>()
        val tradeoffs = mutableListOf<String>()
        val justifications = mutableListOf<String>()

        val overallDelta = currentAnalysis.scores.overall - beforeAnalysis.scores.overall
        val defDelta = currentAnalysis.scores.defense - beforeAnalysis.scores.defense
        val offDelta = currentAnalysis.scores.offense - beforeAnalysis.scores.offense
        val synDelta = currentAnalysis.scores.synergy - beforeAnalysis.scores.synergy

        if (overallDelta > 0) gains.add("Score global +$overallDelta pts (${beforeAnalysis.scores.overall} → ${currentAnalysis.scores.overall})")
        if (defDelta > 0) gains.add("Solidité défensive +$defDelta pts")
        if (offDelta > 0) gains.add("Couverture offensive +$offDelta pts")
        if (synDelta > 0) gains.add("Synergie d'équipe +$synDelta pts")
        if (criticalAfter < criticalBefore) {
            gains.add("Menaces critiques réduites de $criticalBefore à $criticalAfter")
        }
        if (gains.isEmpty()) {
            gains.add("Meilleur alignement avec l'orientation ${orientation.labelFr} (${swaps.size} ajustement(s) légal/légaux)")
        }

        if (defDelta < 0) tradeoffs.add("Défense brute ${defDelta} pts en échange d'une meilleure pression")
        if (offDelta < 0) tradeoffs.add("Pression offensive ${offDelta} pts pour sécuriser les switch-ins")
        if (synDelta < 0) tradeoffs.add("Synergie brute ${synDelta} pts (rôle plus spécialisé)")
        if (criticalAfter > criticalBefore) {
            tradeoffs.add("Menaces critiques passent de $criticalBefore à $criticalAfter — surveillez les nouveaux leads")
        }
        if (tradeoffs.isEmpty()) {
            tradeoffs.add("Aucun compromis majeur détecté sur les métriques déterministes")
        }

        swaps.forEach { sw ->
            justifications.add("Slot ${sw.slotIndex + 1} (${sw.outgoing.species.nameFr} → ${sw.incoming.species.nameFr}) : ${sw.reasonFr}")
        }
        justifications.add("Conformité vérifiée à 100 % sur ${regulation.shortName} (verrous respectés).")

        return OptimizerProposal(
            id = id,
            titleFr = titleFr,
            subtitleFr = "${swaps.size} remplacement${if (swaps.size > 1) "s" else ""} · ${orientation.labelFr}",
            orientation = orientation,
            proposedMembers = working,
            swaps = swaps,
            beforeScores = beforeAnalysis.scores,
            afterScores = currentAnalysis.scores,
            criticalThreatsBefore = criticalBefore,
            criticalThreatsAfter = criticalAfter,
            gainsFr = gains,
            tradeoffsFr = tradeoffs,
            justificationsFr = justifications
        )
    }

    private fun instantiateLegalCandidate(
        entry: MetaThreatEntry,
        regulation: RegulationRuleset,
        usedItemsLower: Set<String>,
        liveMeta: LiveMetaSnapshot?
    ): TeamMember? {
        // Resolve base species if entry is a Mega slug (e.g. "salamence-mega" -> "salamence")
        val directSpecies = PokemonDatabase.findBySlug(entry.slug)
        val baseSlug = entry.slug.removeSuffix("-mega-x").removeSuffix("-mega-y").removeSuffix("-mega")
        val species = if (directSpecies != null && !entry.slug.contains("-mega")) {
            directSpecies
        } else {
            PokemonDatabase.findBySlug(baseSlug) ?: directSpecies ?: return null
        }

        val liveStats = liveMeta?.pokemonStats?.get(species.slug)
        val preferredItem = liveStats?.topItems?.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: entry.item
        val fallbackItems = listOf("Sitrus Berry", "Focus Sash", "Covert Cloak", "Safety Goggles", "Leftovers", "Life Orb", "Rocky Helmet", "Clear Amulet", "Assault Vest")
        val item = if (!regulation.itemClause || preferredItem.lowercase() !in usedItemsLower) {
            preferredItem
        } else {
            fallbackItems.firstOrNull { it.lowercase() !in usedItemsLower } ?: ""
        }

        val megaIdx = if (regulation.allowMega) {
            species.megaForms.indexOfFirst { it.megaStone.equals(item, ignoreCase = true) }
        } else -1

        val ability = liveStats?.topAbilities?.firstOrNull()?.name
            ?.takeIf { candidateAb -> species.abilities.any { it.equals(candidateAb, ignoreCase = true) } }
            ?: entry.ability.takeIf { ab -> species.abilities.any { it.equals(ab, ignoreCase = true) } }
            ?: species.abilities.firstOrNull().orEmpty()

        val legalMoves = entry.moves
            .filter { species.canLearnMove(it) != false }
            .ifEmpty { species.notableMoves.take(4) }
            .distinctBy { it.lowercase() }
            .take(4)

        return TeamMember(
            uid = UUID.randomUUID().toString(),
            species = species,
            item = item,
            ability = ability,
            level = regulation.defaultLevel,
            teraType = entry.teraType,
            nature = entry.nature,
            evs = entry.evs,
            spSpread = if (regulation.useStatPoints) entry.evs.toChampionsSp() else null,
            moves = legalMoves,
            simulateMega = megaIdx >= 0,
            selectedMegaIndex = megaIdx.coerceAtLeast(0),
            isLocked = false
        )
    }

    private fun orientationAffinity(entry: MetaThreatEntry, orientation: OptimizationOrientation): Double {
        var score = entry.usagePercent
        when (orientation) {
            OptimizationOrientation.BALANCED -> {
                if (entry.archetype == MetaArchetype.BALANCE || entry.archetype == MetaArchetype.BULKY_OFFENSE) score += 18.0
            }
            OptimizationOrientation.OFFENSIVE -> {
                if (entry.archetype == MetaArchetype.HYPER_OFFENSE || entry.archetype == MetaArchetype.BULKY_OFFENSE) score += 22.0
            }
            OptimizationOrientation.DEFENSIVE -> {
                if (entry.archetype == MetaArchetype.STALL || entry.archetype == MetaArchetype.BALANCE) score += 22.0
            }
            OptimizationOrientation.ANTI_META -> {
                if (entry.isAntiMetaPick) score += 35.0
            }
            OptimizationOrientation.SPEED_CONTROL -> {
                val hasSpeedControl = entry.moves.any {
                    it.equals("Tailwind", true) || it.equals("Icy Wind", true) || it.equals("Electroweb", true)
                }
                if (hasSpeedControl) score += 32.0
            }
            OptimizationOrientation.TRICK_ROOM -> {
                if (entry.archetype == MetaArchetype.TRICK_ROOM || entry.moves.any { it.equals("Trick Room", true) }) score += 36.0
            }
        }
        return score
    }

    private fun objectiveScore(analysis: FullCompetitiveAnalysis, orientation: OptimizationOrientation): Double {
        val s = analysis.scores
        val critPenalty = analysis.threats.count { it.severity == ThreatSeverity.CRITICAL } * 4.5
        val base = when (orientation) {
            OptimizationOrientation.BALANCED -> s.overall * 1.4 + s.synergy * 0.5 + s.defense * 0.4 + s.offense * 0.4
            OptimizationOrientation.OFFENSIVE -> s.offense * 1.5 + s.overall * 0.9 + s.metaIndex * 0.4
            OptimizationOrientation.DEFENSIVE -> s.defense * 1.6 + s.synergy * 0.8 + s.overall * 0.7
            OptimizationOrientation.ANTI_META -> s.antiMetaIndex * 1.5 + s.defense * 0.8 + s.overall * 0.8
            OptimizationOrientation.SPEED_CONTROL -> s.overall * 1.1 + s.offense * 0.9 + s.synergy * 0.8
            OptimizationOrientation.TRICK_ROOM -> s.defense * 1.1 + s.synergy * 1.0 + s.overall * 0.9
        }
        return base - critPenalty
    }

    private fun buildSwapReason(
        outgoing: TeamMember,
        incoming: TeamMember,
        before: FullCompetitiveAnalysis,
        after: FullCompetitiveAnalysis,
        orientation: OptimizationOrientation
    ): String {
        val critBefore = before.threats.count { it.severity == ThreatSeverity.CRITICAL }
        val critAfter = after.threats.count { it.severity == ThreatSeverity.CRITICAL }
        val delta = after.scores.overall - before.scores.overall
        val typesFr = incoming.activeTypes.joinToString("/") { it.nameFr }
        return buildString {
            append("Apporte le typage $typesFr (${incoming.ability})")
            if (critAfter < critBefore) {
                append(", neutralise ${critBefore - critAfter} menace(s) critique(s)")
            }
            if (delta > 0) {
                append(" et améliore le score global de +$delta pts")
            } else {
                append(" en renforçant le profil ${orientation.labelFr.lowercase()}")
            }
            append(".")
        }
    }
}
