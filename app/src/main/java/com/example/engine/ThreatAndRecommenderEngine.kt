package com.example.engine

import com.example.data.*
import com.example.model.*
import com.example.utils.SpriteResolver
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class ThreatSeverity(val labelFr: String) {
    CRITICAL("Critique"),
    WATCH("À surveiller"),
    HANDLED("Gérée")
}

data class ThreatAssessment(
    val entry: MetaThreatEntry,
    val species: PokemonSpecies,
    val severity: ThreatSeverity,
    val threatScore: Int, // 0..100 danger level
    val threatSpeed: Int,
    val outspeedsCount: Int,
    val superEffectiveHitsOnTeam: Int,
    val reliableSwitchIns: List<String>,
    val revengeKillers: List<String>,
    val justificationFr: String,
    val maxDamagePercentOnTeam: Double = 0.0,
    val mostThreatenedSlotFr: String? = null
)

data class ArchetypeMatchup(
    val archetype: MetaArchetype,
    val score: Int, // 0..100 favorability
    val verdictFr: String,
    val detailFr: String
)

data class ScoreExplanation(
    val defenseFr: String = "",
    val offenseFr: String = "",
    val synergyFr: String = "",
    val metaFr: String = "",
    val antiMetaFr: String = "",
    val overallFr: String = ""
)

data class TeamScores(
    val defense: Int,
    val offense: Int,
    val synergy: Int,
    val metaIndex: Int,
    val antiMetaIndex: Int,
    val overall: Int,
    val explanations: ScoreExplanation = ScoreExplanation()
)

data class MicroAdjustment(
    val memberUid: String,
    val memberNameFr: String,
    val kind: AdjustmentKind,
    val titleFr: String,
    val rationaleFr: String,
    val newValue: String,
    val replaceMoveIndex: Int = 3
)

enum class AdjustmentKind(val labelFr: String) {
    TERA_TYPE("Téra-Type"),
    MOVE("Couverture"),
    ITEM("Objet")
}

data class ReplacementCandidate(
    val isAntiMeta: Boolean,
    val replaceMemberUid: String,
    val replaceMemberNameFr: String,
    val candidateMember: TeamMember,
    val usagePercent: Double,
    val rationaleFr: String,
    val beforeScores: TeamScores,
    val afterScores: TeamScores,
    val criticalThreatsBefore: Int,
    val criticalThreatsAfter: Int,
    val threatChanges: List<ThreatChange> = emptyList()
)

data class FullCompetitiveAnalysis(
    val regulation: RegulationRuleset,
    val battleContext: BattleContext = BattleContext.fromRegulation(regulation),
    val validation: TeamValidationReport,
    val affinity: AffinityReport,
    val speed: SpeedReport,
    val threats: List<ThreatAssessment>,
    val archetypeMatchups: List<ArchetypeMatchup>,
    val scores: TeamScores,
    val weakestLinkUid: String?,
    val weakestLinkNameFr: String?,
    val weakestLinkReasonFr: String?,
    val microAdjustments: List<MicroAdjustment>,
    val metaReplacements: List<ReplacementCandidate>,
    val antiMetaReplacements: List<ReplacementCandidate>
) {
    /**
     * Generates the compact deterministic JSON report sent to Gemini AI Coach
     * so Gemini bases 100% of its strategic audit on verified deterministic numbers.
     */
    fun toDeterministicJsonReport(members: List<TeamMember>): String {
        val root = JSONObject()
        root.put("regulation", JSONObject().apply {
            put("id", regulation.id)
            put("name", regulation.nameFr)
            put("version", regulation.version)
            put("isDoubles", regulation.isDoubles)
            put("level", regulation.defaultLevel)
            put("useStatPoints", regulation.useStatPoints)
            put("maxRestricted", regulation.maxRestricted)
            put("itemClause", regulation.itemClause)
            put("allowMega", regulation.allowMega)
            put("allowTera", regulation.allowTera)
            put("validationStatus", validation.status.labelFr)
            put("isCompliant", validation.isCompliant)
            put("complianceIssues", JSONArray(validation.issues.map { "${it.severity}: ${it.messageFr}" }))
        })
        root.put("battleContext", JSONObject().apply {
            put("userTailwind", battleContext.userTailwind)
            put("opponentTailwind", battleContext.opponentTailwind)
            put("trickRoom", battleContext.trickRoomActive)
            put("weather", battleContext.weather.labelFr)
            put("terrain", battleContext.terrain.labelFr)
        })
        root.put("scores", JSONObject().apply {
            put("defense", scores.defense)
            put("offense", scores.offense)
            put("synergy", scores.synergy)
            put("metaIndex", scores.metaIndex)
            put("antiMetaIndex", scores.antiMetaIndex)
            put("overall", scores.overall)
        })
        root.put("team", JSONArray(members.map { m ->
            val calc = StatCalculationEngine.calculateMemberStats(m, battleContext.level, battleContext.useStatPoints)
            JSONObject().apply {
                put("name", "${m.species.nameFr} (${m.species.nameEn})")
                put("types", JSONArray(m.activeTypes.map { it.nameFr }))
                put("item", m.item)
                put("ability", m.activeAbility)
                if (regulation.allowTera) put("teraType", m.teraType.nameFr)
                if (m.simulateMega) put("megaActive", true)
                put("nature", m.nature.nameFr)
                put("isLocked", m.isLocked)
                if (regulation.useStatPoints) {
                    put("spSpread", m.effectiveSpSpread.valuesList().joinToString("/"))
                } else {
                    put("evs", m.evs.valuesList().joinToString("/"))
                    put("ivs", m.ivs.valuesList().joinToString("/"))
                }
                put("calculatedStats", "PV ${calc.hp} / Atk ${calc.atk} / Déf ${calc.def} / SpA ${calc.spa} / SpD ${calc.spd} / Vit ${calc.spe}")
                put("moves", JSONArray(m.moves))
                put("roles", JSONArray((speed.rolesByMemberUid[m.uid] ?: emptyList()).map { it.labelFr }))
            }
        }))
        root.put("criticalWeaknesses", JSONArray(affinity.criticalWeaknesses.map {
            "${it.attackingType.nameFr} (${it.weakCount} faibles, ${it.resistCount + it.immuneCount} résistances)"
        }))
        root.put("uncoveredOffensiveTypes", JSONArray(affinity.offensive.uncoveredSingleTypes.map { it.nameFr }))
        root.put("physicalSpecialSplit", "${affinity.offensive.physicalCount} PHY / ${affinity.offensive.specialCount} SPÉ / ${affinity.offensive.statusCount} STA")
        root.put("topCriticalThreats", JSONArray(threats.take(6).map { t ->
            JSONObject().apply {
                put("pokemon", t.species.nameFr)
                put("severity", t.severity.labelFr)
                put("threatScore", t.threatScore)
                put("usagePercent", t.entry.usagePercent)
                put("archetype", t.entry.archetype.labelFr)
                put("maxDamagePct", t.maxDamagePercentOnTeam.roundToInt())
                put("justification", t.justificationFr)
            }
        }))
        root.put("archetypeMatchups", JSONArray(archetypeMatchups.map {
            "${it.archetype.labelFr}: ${it.score}/100 (${it.verdictFr})"
        }))
        weakestLinkNameFr?.let {
            root.put("weakestLink", "$it — $weakestLinkReasonFr")
        }
        return root.toString(2)
    }
}

object ThreatAndRecommenderEngine {

    private class PrecomputedActor(
        val member: TeamMember,
        val stats: CalculatedStats,
        val abilityKey: String,
        val itemSlug: String,
        val paradoxBoost: StatKey?,
        val effectiveSpeed: Int,
        val offMoves: List<MoveData>,
        val bestPriority: Int
    )

    private class PrecomputedThreat(
        val entry: MetaThreatEntry,
        val species: PokemonSpecies,
        val actor: PrecomputedActor
    )

    private fun precomputeActor(
        member: TeamMember,
        context: BattleContext,
        isUserSide: Boolean
    ): PrecomputedActor {
        val stats = StatCalculationEngine.calculateMemberStats(member, context.level, context.useStatPoints)
        val abilityKey = PokemonDatabase.normalizeKey(member.activeAbility)
        val itemSlug = SpriteResolver.normalizeItemSlug(member.item)
        val paradoxBoost = StatCalculationEngine.activeParadoxBoost(member, stats, context)
        val effSpd = SpeedEngine.calculateEffectiveSpeed(member, context, isUserSide = isUserSide).first
        val offMoves = member.moves.mapNotNull { MoveCatalog.findMove(it) }
            .filter { it.category != MoveCategory.STATUS && (it.power > 0 || it.isWeightDependent) }
        val bestPriority = offMoves.maxOfOrNull { it.priority } ?: 0
        return PrecomputedActor(
            member = member,
            stats = stats,
            abilityKey = abilityKey,
            itemSlug = itemSlug,
            paradoxBoost = paradoxBoost,
            effectiveSpeed = effSpd,
            offMoves = offMoves,
            bestPriority = bestPriority
        )
    }

    fun runFullAnalysis(
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        battleContext: BattleContext,
        liveUsageOverrides: Map<String, Double> = emptyMap()
    ): FullCompetitiveAnalysis {
        val validation = RegulationEngine.validateTeam(members, regulation)
        val affinity = AffinityEngine.analyzeTeam(members, battleContext.weather)
        val speed = SpeedEngine.analyzeSpeedTiers(members, regulation, battleContext)

        val legalMeta = MetaDataset.legalThreatsFor(regulation, liveUsageOverrides)
        val usageMap = HashMap<String, Double>(legalMeta.size * 2)
        val precomputedThreats = ArrayList<PrecomputedThreat>(legalMeta.size)
        for (entry in legalMeta) {
            usageMap[entry.slug] = entry.usagePercent
            val sp = PokemonDatabase.findBySlug(entry.slug) ?: continue
            val threatMember = buildThreatMember(entry, sp, regulation)
            precomputedThreats.add(
                PrecomputedThreat(
                    entry = entry,
                    species = sp,
                    actor = precomputeActor(threatMember, battleContext, isUserSide = false)
                )
            )
        }
        val teamActors = members.map { precomputeActor(it, battleContext, isUserSide = true) }

        val threats = evaluateThreatsFast(teamActors, precomputedThreats, battleContext, buildJustifications = true)
        val archetypeMatchups = computeArchetypeMatchups(threats, speed, affinity)
        val scores = computeScores(members, validation, affinity, speed, threats, usageMap)

        val (weakUid, weakName, weakReason) = identifyWeakestLink(members, affinity, threats, validation)
        val microAdjustments = computeMicroAdjustments(members, affinity, threats, regulation)
        val (metaReps, antiMetaReps) = if (weakUid != null && members.isNotEmpty()) {
            computeReplacements(
                members = members,
                teamActors = teamActors,
                replaceUid = weakUid,
                regulation = regulation,
                battleContext = battleContext,
                legalMeta = legalMeta,
                precomputedThreats = precomputedThreats,
                usageMap = usageMap,
                currentScores = scores,
                currentThreats = threats
            )
        } else {
            emptyList<ReplacementCandidate>() to emptyList()
        }

        return FullCompetitiveAnalysis(
            regulation = regulation,
            battleContext = battleContext,
            validation = validation,
            affinity = affinity,
            speed = speed,
            threats = threats,
            archetypeMatchups = archetypeMatchups,
            scores = scores,
            weakestLinkUid = weakUid,
            weakestLinkNameFr = weakName,
            weakestLinkReasonFr = weakReason,
            microAdjustments = microAdjustments,
            metaReplacements = metaReps,
            antiMetaReplacements = antiMetaReps
        )
    }

    /**
     * Backward-compatible overload constructing [BattleContext] from legacy boolean/weather params.
     */
    fun runFullAnalysis(
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        tailwindActive: Boolean = false,
        trickRoomActive: Boolean = false,
        weather: WeatherCondition = WeatherCondition.NONE,
        terrain: TerrainCondition = TerrainCondition.NONE,
        opponentTailwind: Boolean = false,
        liveUsageOverrides: Map<String, Double> = emptyMap()
    ): FullCompetitiveAnalysis = runFullAnalysis(
        members = members,
        regulation = regulation,
        battleContext = BattleContext.fromRegulation(
            regulation = regulation,
            userTailwind = tailwindActive,
            trickRoomActive = trickRoomActive,
            weather = weather,
            terrain = terrain,
            opponentTailwind = opponentTailwind
        ),
        liveUsageOverrides = liveUsageOverrides
    )

    private fun buildThreatMember(entry: MetaThreatEntry, sp: PokemonSpecies, regulation: RegulationRuleset): TeamMember {
        val isMinSpd = entry.nature == Nature.BRAVE || entry.nature == Nature.QUIET || entry.nature == Nature.RELAXED
        val ivs = if (isMinSpd && !regulation.useStatPoints) StatSpread(31, 31, 31, 31, 31, 0) else StatSpread.PERFECT_IVS
        return TeamMember(
            uid = "threat_${entry.slug}",
            species = sp,
            item = entry.item,
            ability = entry.ability,
            level = regulation.defaultLevel,
            teraType = entry.teraType,
            nature = entry.nature,
            evs = entry.evs,
            spSpread = if (regulation.useStatPoints) entry.evs.toChampionsSp() else null,
            ivs = ivs,
            moves = entry.moves
        )
    }

    private fun evaluateThreatsFast(
        teamActors: List<PrecomputedActor>,
        precomputedThreats: List<PrecomputedThreat>,
        context: BattleContext,
        buildJustifications: Boolean
    ): List<ThreatAssessment> {
        if (teamActors.isEmpty()) return emptyList()
        val teamSize = teamActors.size
        val results = ArrayList<ThreatAssessment>(precomputedThreats.size)

        for (pt in precomputedThreats) {
            val entry = pt.entry
            val sp = pt.species
            val threatActor = pt.actor
            val threatSpd = threatActor.effectiveSpeed
            val threatBestPriority = threatActor.bestPriority

            var outspeeds = 0
            var seHitsOnTeam = 0
            var ohkoCountOnTeam = 0
            var overallMaxDamagePct = 0.0
            var mostThreatenedName: String? = null
            var switchInCount = 0
            var revengeKillerCount = 0
            val switchIns = if (buildJustifications) ArrayList<String>(teamSize) else null
            val revengeKillers = if (buildJustifications) ArrayList<String>(teamSize) else null

            for (myActor in teamActors) {
                val member = myActor.member
                val mySpd = myActor.effectiveSpeed
                if (TurnOrderEngine.firstActsBeforeSecond(
                        firstSpeed = threatSpd,
                        secondSpeed = mySpd,
                        trickRoomActive = context.trickRoomActive
                    )
                ) {
                    outspeeds++
                }

                var maxMultOnMember = 0.0
                var worstPct = 0.0
                var worstOhko = 0.0
                for (mv in threatActor.offMoves) {
                    val sample = DamageCalculationEngine.calculateThreatSample(
                        attacker = threatActor.member,
                        atkStats = threatActor.stats,
                        atkAbility = threatActor.abilityKey,
                        atkItem = threatActor.itemSlug,
                        atkParadox = threatActor.paradoxBoost,
                        defender = member,
                        defStats = myActor.stats,
                        defAbility = myActor.abilityKey,
                        defItem = myActor.itemSlug,
                        defParadox = myActor.paradoxBoost,
                        move = mv,
                        context = context,
                        attackerIsUser = false
                    )
                    if (sample.typeEffectiveness > maxMultOnMember) maxMultOnMember = sample.typeEffectiveness
                    if (sample.maxPercent > worstPct) {
                        worstPct = sample.maxPercent
                        worstOhko = sample.ohkoChancePercent
                    }
                }

                if (maxMultOnMember >= 2.0) seHitsOnTeam++
                if (worstOhko >= 50.0) ohkoCountOnTeam++
                if (worstPct > overallMaxDamagePct) {
                    overallMaxDamagePct = worstPct
                    if (buildJustifications) mostThreatenedName = member.species.nameFr
                }

                var canRevengeKill = false
                for (mv in myActor.offMoves) {
                    val actsFirst = TurnOrderEngine.firstActsBeforeSecond(
                        firstSpeed = mySpd,
                        secondSpeed = threatSpd,
                        trickRoomActive = context.trickRoomActive,
                        firstPriority = mv.priority,
                        secondPriority = if (mv.priority > 0) threatBestPriority else 0
                    )
                    if (!actsFirst) continue
                    val retSample = DamageCalculationEngine.calculateThreatSample(
                        attacker = member,
                        atkStats = myActor.stats,
                        atkAbility = myActor.abilityKey,
                        atkItem = myActor.itemSlug,
                        atkParadox = myActor.paradoxBoost,
                        defender = threatActor.member,
                        defStats = threatActor.stats,
                        defAbility = threatActor.abilityKey,
                        defItem = threatActor.itemSlug,
                        defParadox = threatActor.paradoxBoost,
                        move = mv,
                        context = context,
                        attackerIsUser = true
                    )
                    if (retSample.maxPercent >= 65.0) {
                        canRevengeKill = true
                        break
                    }
                }

                if (worstPct <= 42.0) {
                    switchInCount++
                    switchIns?.add(member.species.nameFr)
                }
                if (canRevengeKill) {
                    revengeKillerCount++
                    revengeKillers?.add(member.species.nameFr)
                }
            }

            val damagePressure = (overallMaxDamagePct * 0.24).coerceIn(0.0, 28.0) +
                (ohkoCountOnTeam.toDouble() / teamSize) * 18.0
            val speedPressure = (outspeeds.toDouble() / teamSize) * 24.0
            val sePressure = (seHitsOnTeam.toDouble() / teamSize) * 20.0
            val switchInMitigation = switchInCount * 15.0
            val revengeMitigation = revengeKillerCount * 10.0
            val usageWeight = (entry.usagePercent * 0.22).coerceAtMost(11.0)

            val rawDanger = (18.0 + damagePressure + speedPressure + sePressure + usageWeight - switchInMitigation - revengeMitigation)
                .toInt()
                .coerceIn(5, 99)

            val severity = when {
                rawDanger >= 64 || (ohkoCountOnTeam >= 2 && switchInCount == 0) -> ThreatSeverity.CRITICAL
                rawDanger >= 42 || switchInCount == 0 -> ThreatSeverity.WATCH
                else -> ThreatSeverity.HANDLED
            }

            val justification = if (buildJustifications) {
                val trTag = if (context.trickRoomActive) " sous Distorsion" else ""
                buildString {
                    if (overallMaxDamagePct >= 100.0 && mostThreatenedName != null) {
                        append("K.O. possible en un coup sur $mostThreatenedName (${overallMaxDamagePct.roundToInt()} % max). ")
                    } else if (mostThreatenedName != null && overallMaxDamagePct >= 50.0) {
                        append("K.O. possible en deux coups sur $mostThreatenedName (${overallMaxDamagePct.roundToInt()} % max). ")
                    } else if (seHitsOnTeam >= 1) {
                        append("Touche $seHitsOnTeam/$teamSize membres en super efficace. ")
                    } else {
                        append("Dégâts contenus (${overallMaxDamagePct.roundToInt()}% max). ")
                    }
                    if (outspeeds >= (teamSize + 1) / 2) {
                        append("Agit avant $outspeeds/$teamSize membres$trTag (Vit. $threatSpd). ")
                    }
                    if (switchIns.isNullOrEmpty()) {
                        append("Aucun switch-in fiable (<42% max).")
                    } else {
                        append("Switch-in(s) : ${switchIns.take(2).joinToString(", ")}.")
                    }
                }
            } else ""

            results.add(
                ThreatAssessment(
                    entry = entry,
                    species = sp,
                    severity = severity,
                    threatScore = rawDanger,
                    threatSpeed = threatSpd,
                    outspeedsCount = outspeeds,
                    superEffectiveHitsOnTeam = seHitsOnTeam,
                    reliableSwitchIns = switchIns ?: emptyList(),
                    revengeKillers = revengeKillers ?: emptyList(),
                    justificationFr = justification,
                    maxDamagePercentOnTeam = overallMaxDamagePct,
                    mostThreatenedSlotFr = mostThreatenedName
                )
            )
        }

        results.sortWith(compareByDescending<ThreatAssessment> { it.threatScore }.thenByDescending { it.entry.usagePercent })
        return results
    }

    private fun computeArchetypeMatchups(
        threats: List<ThreatAssessment>,
        speed: SpeedReport,
        affinity: AffinityReport
    ): List<ArchetypeMatchup> {
        return MetaArchetype.entries.map { arch ->
            val group = threats.filter { it.entry.archetype == arch }
            val avgDanger = if (group.isEmpty()) 45.0 else group.map { it.threatScore }.average()
            var favorability = (100 - avgDanger).toInt()

            when (arch) {
                MetaArchetype.HYPER_OFFENSE -> {
                    if (speed.hasTailwind || TeamRole.SPEED_CONTROL in speed.teamRolesCovered) favorability += 8
                }
                MetaArchetype.TRICK_ROOM -> {
                    if (speed.hasTrickRoom) favorability += 10
                    if (speed.slowestTeamSpeed <= 75) favorability += 6
                }
                MetaArchetype.STALL -> {
                    if (affinity.offensive.coverageScore >= 75) favorability += 7
                    if (TeamRole.WALLBREAKER in speed.teamRolesCovered) favorability += 6
                }
                MetaArchetype.WEATHER -> {
                    if (affinity.criticalWeaknesses.none { it.attackingType == PokemonType.WATER || it.attackingType == PokemonType.FIRE }) {
                        favorability += 6
                    }
                }
                else -> Unit
            }

            val clamped = favorability.coerceIn(15, 95)
            val verdict = when {
                clamped >= 68 -> "Favorable"
                clamped >= 48 -> "Équilibré"
                else -> "Difficile"
            }
            val topThreat = group.firstOrNull()?.species?.nameFr
            val detail = if (topThreat != null) {
                "Menace clé : $topThreat (${group.size} menaces évaluées)."
            } else {
                "Peu représenté dans la réglementation active."
            }

            ArchetypeMatchup(arch, clamped, verdict, detail)
        }
    }

    private fun computeScores(
        members: List<TeamMember>,
        validation: TeamValidationReport,
        affinity: AffinityReport,
        speed: SpeedReport,
        threats: List<ThreatAssessment>,
        usageMap: Map<String, Double>
    ): TeamScores {
        if (members.isEmpty()) return TeamScores(0, 0, 0, 0, 0, 0)

        val defScore = affinity.defenseScore
        val offScore = affinity.offensive.coverageScore

        val roleVariety = (speed.teamRolesCovered.size * 13).coerceAtMost(65)
        val controlBonus = (if (speed.hasTailwind || speed.hasTrickRoom) 12 else 0) +
            (if (TeamRole.PIVOT in speed.teamRolesCovered) 8 else 0) +
            (if (TeamRole.WALL_SUPPORT in speed.teamRolesCovered) 8 else 0)
        val complianceMod = when (validation.status) {
            ValidationStatus.CONFORME -> 7
            ValidationStatus.EMPTY, ValidationStatus.VERIFICATION_INCOMPLETE -> 0
            ValidationStatus.NON_CONFORME -> -15
        }
        val synergyScore = (roleVariety + controlBonus + complianceMod).coerceIn(10, 100)

        val avgUsage = members.map { usageMap[it.species.slug] ?: 2.0 }.average()
        val metaIndex = (avgUsage * 2.65).toInt().coerceIn(8, 99)

        val top15 = threats.take(15)
        val handledTop15 = top15.count { it.severity == ThreatSeverity.HANDLED }
        val handledTop15Ratio = if (top15.isEmpty()) 0.5 else handledTop15.toDouble() / top15.size
        val watchTop15Ratio = if (top15.isEmpty()) 0.0 else top15.count { it.severity == ThreatSeverity.WATCH }.toDouble() / top15.size
        val offMetaPicks = members.count { (usageMap[it.species.slug] ?: 0.0) < 18.0 }
        val offMetaFactor = (offMetaPicks * 11.0).coerceAtMost(44.0)
        val performanceFactor = (handledTop15Ratio * 58.0 + watchTop15Ratio * 20.0)
        val antiMetaIndex = (performanceFactor + offMetaFactor - (if (metaIndex > 78) 12 else 0))
            .toInt()
            .coerceIn(12, 99)

        val top10DangerAvg = threats.take(10).map { it.threatScore }.average().takeIf { !it.isNaN() } ?: 50.0
        val overall = ((defScore * 0.32) + (offScore * 0.28) + (synergyScore * 0.25) + ((100 - top10DangerAvg) * 0.15))
            .toInt()
            .coerceIn(10, 100)

        val explanations = ScoreExplanation(
            defenseFr = "${affinity.criticalWeaknesses.size} faiblesse(s) critique(s), ${affinity.rows.count { it.resistCount + it.immuneCount >= 1 }}/18 types résistés.",
            offenseFr = "${18 - affinity.offensive.uncoveredSingleTypes.size}/18 types couverts en SE (${affinity.offensive.physicalCount} PHY / ${affinity.offensive.specialCount} SPÉ).",
            synergyFr = "${speed.teamRolesCovered.size} rôles couverts • Speed Control ${if (speed.hasTailwind || speed.hasTrickRoom) "actif" else "absent"} • Statut ${validation.status.labelFr}.",
            metaFr = "Usage moyen estimé de l'équipe : ${"%.1f".format(avgUsage)}% dans ce format.",
            antiMetaFr = "$handledTop15/${top15.size} menaces Top 15 gérées avec $offMetaPicks pick(s) hors-meta.",
            overallFr = "Synthèse pondérée : 32% Défense, 28% Offense, 25% Synergie, 15% Résilience Top 10."
        )

        return TeamScores(
            defense = defScore,
            offense = offScore,
            synergy = synergyScore,
            metaIndex = metaIndex,
            antiMetaIndex = antiMetaIndex,
            overall = overall,
            explanations = explanations
        )
    }

    private fun identifyWeakestLink(
        members: List<TeamMember>,
        affinity: AffinityReport,
        threats: List<ThreatAssessment>,
        validation: TeamValidationReport
    ): Triple<String?, String?, String?> {
        val eligible = members.filter { !it.isLocked }
        if (eligible.isEmpty()) return Triple(null, null, null)

        val criticalTypes = affinity.criticalWeaknesses.map { it.attackingType }.toSet()
        var worstMember: TeamMember? = null
        var worstContribution = Int.MAX_VALUE
        var worstReason = ""

        eligible.forEach { m ->
            var score = 50
            val reasons = mutableListOf<String>()

            val legality = validation.slotStatuses[m.uid]
            if (legality != null && !legality.isPlayable) {
                score -= 60
                reasons.add("illégal dans le format actif")
            }

            val critWeakHits = criticalTypes.count { ct ->
                AffinityEngine.defensiveMultiplierFor(m, ct).first >= 2.0
            }
            if (critWeakHits > 0) {
                score -= critWeakHits * 14
                reasons.add(if (critWeakHits == 1) "accentue une faiblesse critique" else "accentue $critWeakHits faiblesses critiques")
            }

            val top15 = threats.take(15)
            val checksProvided = top15.count {
                m.species.nameFr in it.reliableSwitchIns || m.species.nameFr in it.revengeKillers
            }
            score += checksProvided * 6
            if (checksProvided <= 1) reasons.add("peu de réponses face aux ${top15.size} principales menaces")

            if (m.activeBaseStats.bst < 490) score -= 8

            if (score < worstContribution) {
                worstContribution = score
                worstMember = m
                worstReason = if (reasons.isEmpty()) {
                    "Contribution défensive et anti-menaces la plus faible ($checksProvided réponses au Top 15)."
                } else {
                    reasons.joinToString(", ").replaceFirstChar { it.uppercase() } + "."
                }
            }
        }

        return Triple(worstMember?.uid, worstMember?.species?.nameFr, worstReason)
    }

    private fun computeMicroAdjustments(
        members: List<TeamMember>,
        affinity: AffinityReport,
        threats: List<ThreatAssessment>,
        regulation: RegulationRuleset
    ): List<MicroAdjustment> {
        val tips = mutableListOf<MicroAdjustment>()
        val unlocked = members.filter { !it.isLocked }
        if (unlocked.isEmpty()) return tips

        // 1. Tera-Type fix ONLY when Tera is allowed in the active regulation (OFF in Champions M-D!)
        val topCritWeak = affinity.criticalWeaknesses.firstOrNull()
        if (topCritWeak != null && regulation.allowTera) {
            val vulnerableMember = unlocked.firstOrNull { m ->
                AffinityEngine.defensiveMultiplierFor(m, topCritWeak.attackingType).first >= 2.0 &&
                    AffinityEngine.rawTypeEffectiveness(topCritWeak.attackingType, listOf(m.teraType)) >= 1.0
            }
            if (vulnerableMember != null) {
                val bestTera = PokemonType.entries.firstOrNull { candidate ->
                    candidate != vulnerableMember.teraType &&
                        AffinityEngine.rawTypeEffectiveness(topCritWeak.attackingType, listOf(candidate)) <= 0.5 &&
                        candidate in listOf(PokemonType.FAIRY, PokemonType.WATER, PokemonType.FIRE, PokemonType.STEEL, PokemonType.GHOST, PokemonType.GRASS, PokemonType.FLYING)
                }
                if (bestTera != null) {
                    tips.add(
                        MicroAdjustment(
                            memberUid = vulnerableMember.uid,
                            memberNameFr = vulnerableMember.species.nameFr,
                            kind = AdjustmentKind.TERA_TYPE,
                            titleFr = "Passer ${vulnerableMember.species.nameFr} en Téra ${bestTera.nameFr}",
                            rationaleFr = "Résiste au type ${topCritWeak.attackingType.nameFr} (${topCritWeak.weakCount} faiblesses critiques dans l'équipe).",
                            newValue = bestTera.id
                        )
                    )
                }
            }
        }

        // 2. Strictly legal & learnable coverage move fix for top critical threat
        val topThreat = threats.firstOrNull { it.severity == ThreatSeverity.CRITICAL } ?: threats.firstOrNull()
        if (topThreat != null) {
            val weakTypesOfThreat = PokemonType.entries.filter { atk ->
                AffinityEngine.rawTypeEffectiveness(atk, topThreat.species.types) >= 2.0
            }
            var chosenMove: MoveData? = null
            var chosenUser: TeamMember? = null
            outer@ for (m in unlocked) {
                val equippedKeys = m.moves.map { PokemonDatabase.normalizeKey(it) }.toSet()
                val learnableMoves = m.species.notableMoves
                    .mapNotNull { MoveCatalog.findMove(it) }
                    .filter { mv ->
                        mv.category != MoveCategory.STATUS &&
                            mv.power >= 65 &&
                            mv.type in weakTypesOfThreat &&
                            m.species.canLearnMove(mv.nameEn) == true &&
                            PokemonDatabase.normalizeKey(mv.nameEn) !in equippedKeys &&
                            regulation.bannedMoves.none { PokemonDatabase.normalizeKey(it) == PokemonDatabase.normalizeKey(mv.nameEn) }
                    }
                    .sortedByDescending { it.power }
                val best = learnableMoves.firstOrNull()
                if (best != null) {
                    chosenMove = best
                    chosenUser = m
                    break@outer
                }
            }
            if (chosenMove != null && chosenUser != null) {
                val replaceIdx = if (chosenUser.moves.size < 4) chosenUser.moves.size else 3
                tips.add(
                    MicroAdjustment(
                        memberUid = chosenUser.uid,
                        memberNameFr = chosenUser.species.nameFr,
                        kind = AdjustmentKind.MOVE,
                        titleFr = "${chosenMove.nameFr} pour ${chosenUser.species.nameFr}",
                        rationaleFr = "Cette capacité de type ${chosenMove.type.nameFr} est super efficace contre ${topThreat.species.nameFr}.",
                        newValue = chosenMove.nameEn,
                        replaceMoveIndex = replaceIdx.coerceIn(0, 3)
                    )
                )
            }
        }

        // 3. Legal held item suggestion (never breaks Mega Stone, Item Clause, or banned items)
        val groundWeak = affinity.rows.firstOrNull { it.attackingType == PokemonType.GROUND && it.weakCount >= 2 && it.immuneCount == 0 }
        val usedItems = members.map { SpriteResolver.normalizeItemSlug(it.item) }.toSet()
        if (groundWeak != null && (!regulation.itemClause || "air-balloon" !in usedItems) &&
            regulation.bannedItems.none { SpriteResolver.normalizeItemSlug(it) == "air-balloon" }
        ) {
            val target = unlocked.firstOrNull { m ->
                !m.simulateMega &&
                    SpriteResolver.normalizeItemSlug(m.item) != "air-balloon" &&
                    AffinityEngine.defensiveMultiplierFor(m, PokemonType.GROUND).first >= 2.0
            }
            if (target != null) {
                tips.add(
                    MicroAdjustment(
                        memberUid = target.uid,
                        memberNameFr = target.species.nameFr,
                        kind = AdjustmentKind.ITEM,
                        titleFr = "Équiper Ballon sur ${target.species.nameFr}",
                        rationaleFr = "Crée une immunité Sol immédiate pour casser la pression Séisme / Telluriforce.",
                        newValue = "Air Balloon"
                    )
                )
            }
        } else if ((!regulation.itemClause || "covert-cloak" !in usedItems) &&
            regulation.bannedItems.none { SpriteResolver.normalizeItemSlug(it) == "covert-cloak" }
        ) {
            val support = unlocked.firstOrNull { m ->
                !m.simulateMega &&
                    SpriteResolver.normalizeItemSlug(m.item) != "covert-cloak" &&
                    (TeamRole.SPEED_CONTROL in SpeedEngine.detectRoles(m) || TeamRole.WALL_SUPPORT in SpeedEngine.detectRoles(m))
            }
            if (support != null) {
                tips.add(
                    MicroAdjustment(
                        memberUid = support.uid,
                        memberNameFr = support.species.nameFr,
                        kind = AdjustmentKind.ITEM,
                        titleFr = "Équiper Cape Obscure sur ${support.species.nameFr}",
                        rationaleFr = "Bloque Bluff (Fake Out) et Vent Glace pour sécuriser votre Speed Control.",
                        newValue = "Covert Cloak"
                    )
                )
            }
        }

        return tips.take(3)
    }

    private fun computeReplacements(
        members: List<TeamMember>,
        teamActors: List<PrecomputedActor>,
        replaceUid: String,
        regulation: RegulationRuleset,
        battleContext: BattleContext,
        legalMeta: List<MetaThreatEntry>,
        precomputedThreats: List<PrecomputedThreat>,
        usageMap: Map<String, Double>,
        currentScores: TeamScores,
        currentThreats: List<ThreatAssessment>
    ): Pair<List<ReplacementCandidate>, List<ReplacementCandidate>> {
        val baseline = currentThreats.associateBy { it.entry.slug }
        val currentCriticalCount = currentThreats.count { it.severity == ThreatSeverity.CRITICAL }
        val replaceIdx = members.indexOfFirst { it.uid == replaceUid }
        if (replaceIdx == -1) return emptyList<ReplacementCandidate>() to emptyList()
        val replacedMember = members[replaceIdx]
        if (replacedMember.isLocked) return emptyList<ReplacementCandidate>() to emptyList()

        val otherMembers = members.filterIndexed { i, _ -> i != replaceIdx }
        val otherSpeciesKeys = otherMembers.map { it.species.baseSpeciesKey }.toSet()
        val otherItems = otherMembers.map { SpriteResolver.normalizeItemSlug(it.item) }.toSet()
        val otherRestrictedCount = otherMembers.count {
            RegulationEngine.evaluateSpeciesStatus(it.species, regulation) == LegalityStatus.RESTRICTED
        }

        val fallbackItems = listOf("Sitrus Berry", "Life Orb", "Focus Sash", "Covert Cloak", "Safety Goggles", "Leftovers", "Assault Vest", "Rocky Helmet")

        class ScoredTrial(
            val entry: MetaThreatEntry,
            val candidateMember: TeamMember,
            val trialScores: TeamScores,
            val critAfter: Int,
            val trialThreats: List<ThreatAssessment>
        )

        fun evaluateTrial(entry: MetaThreatEntry): ScoredTrial? {
            val sp = PokemonDatabase.findBySlug(entry.slug) ?: return null
            val status = RegulationEngine.evaluateSpeciesStatus(sp, regulation)
            if (status != LegalityStatus.LEGAL && status != LegalityStatus.RESTRICTED) return null
            if (regulation.speciesClause && sp.baseSpeciesKey in otherSpeciesKeys) return null
            if (status == LegalityStatus.RESTRICTED && otherRestrictedCount + 1 > regulation.maxRestricted) return null

            var item = entry.item
            if (regulation.itemClause && SpriteResolver.normalizeItemSlug(item) in otherItems) {
                item = fallbackItems.firstOrNull { SpriteResolver.normalizeItemSlug(it) !in otherItems } ?: ""
            }
            if (!regulation.allowMega && SpriteResolver.normalizeItemSlug(item) in RegulationsCatalog.MEGA_STONES) {
                return null
            }

            val legalMoves = entry.moves.filter { sp.canLearnMove(it) != false }.take(4)
                .ifEmpty { sp.notableMoves.take(4) }

            val candidateMember = TeamMember(
                species = sp,
                item = item,
                ability = entry.ability,
                level = regulation.defaultLevel,
                teraType = entry.teraType,
                nature = entry.nature,
                evs = entry.evs,
                spSpread = if (regulation.useStatPoints) entry.evs.toChampionsSp() else null,
                moves = legalMoves
            )

            val trialTeam = members.toMutableList().apply { set(replaceIdx, candidateMember) }
            val trialVal = RegulationEngine.validateTeam(trialTeam, regulation, includeOtherFormats = false)
            if (trialVal.issues.any { it.severity == IssueSeverity.ERROR && it.slotIndex == replaceIdx }) {
                return null
            }

            val trialActors = teamActors.toMutableList().apply {
                set(replaceIdx, precomputeActor(candidateMember, battleContext, isUserSide = true))
            }
            val trialAff = AffinityEngine.analyzeTeam(trialTeam, battleContext.weather)
            val trialSpd = SpeedEngine.analyzeTeamRolesReport(trialTeam)
            val trialThreats = evaluateThreatsFast(trialActors, precomputedThreats, battleContext, buildJustifications = false)
            val trialScores = computeScores(trialTeam, trialVal, trialAff, trialSpd, trialThreats, usageMap)
            val critAfter = trialThreats.count { it.severity == ThreatSeverity.CRITICAL }
            return ScoredTrial(entry, candidateMember, trialScores, critAfter, trialThreats)
        }

        fun materialize(t: ScoredTrial): ReplacementCandidate = ReplacementCandidate(
            isAntiMeta = t.entry.isAntiMetaPick || t.entry.usagePercent < 15.0,
            replaceMemberUid = replacedMember.uid,
            replaceMemberNameFr = replacedMember.species.nameFr,
            candidateMember = t.candidateMember,
            usagePercent = t.entry.usagePercent,
            rationaleFr = replacementSummary(currentScores, t.trialScores, currentCriticalCount, t.critAfter),
            beforeScores = currentScores,
            afterScores = t.trialScores,
            criticalThreatsBefore = currentCriticalCount,
            criticalThreatsAfter = t.critAfter,
            threatChanges = compareThreats(baseline, t.trialThreats)
        )

        val metaPool = legalMeta.filter { !it.isAntiMetaPick && it.usagePercent >= 16.0 }
            .mapNotNull(::evaluateTrial)
            .sortedByDescending { (it.trialScores.overall - currentScores.overall) + (currentCriticalCount - it.critAfter) * 5 }
            .take(3)
            .map(::materialize)

        val antiMetaPool = legalMeta.filter { it.isAntiMetaPick || it.usagePercent < 16.0 }
            .mapNotNull(::evaluateTrial)
            .sortedByDescending { (it.trialScores.antiMetaIndex - currentScores.antiMetaIndex) + (it.trialScores.overall - currentScores.overall) + (currentCriticalCount - it.critAfter) * 6 }
            .take(3)
            .map(::materialize)

        return metaPool to antiMetaPool
    }
}
