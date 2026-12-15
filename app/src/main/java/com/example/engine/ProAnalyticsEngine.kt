package com.example.engine

import com.example.data.*
import com.example.model.*
import kotlin.math.floor
import kotlin.math.roundToInt

enum class CalculationPrecision(val labelFr: String) {
    EXACT("Calcul exact"),
    META_ESTIMATION("Estimation méta")
}

data class MatchupScenario(
    val weather: WeatherCondition = WeatherCondition.NONE,
    val terrain: TerrainCondition = TerrainCondition.NONE,
    val attackerTailwind: Boolean = false,
    val defenderTailwind: Boolean = false,
    val trickRoom: Boolean = false,
    val attackerBurned: Boolean = false,
    val isDoubles: Boolean = true
)

data class DamageCalcResult(
    val moveName: String,
    val moveType: PokemonType,
    val categoryFr: String,
    val minDamage: Int,
    val maxDamage: Int,
    val minPercent: Double,
    val maxPercent: Double,
    val koSummaryFr: String,
    val precision: CalculationPrecision,
    val modifiersAppliedFr: List<String>
)

data class PokemonMatchupReport(
    val attacker: TeamMember,
    val defender: TeamMember,
    val attackerSpeed: Int,
    val defenderSpeed: Int,
    val speedVerdictFr: String,
    val attackerMoves: List<DamageCalcResult>,
    val defenderMoves: List<DamageCalcResult>,
    val precision: CalculationPrecision,
    val fieldNotesFr: List<String>
)

data class TeamMatrixCell(
    val myMember: TeamMember,
    val oppMember: TeamMember,
    val myBestPct: Double,
    val oppBestPct: Double,
    val myOutspeeds: Boolean,
    /** Deterministic tactical pressure index in -2..+2 (NOT a fabricated win probability). */
    val pressureIndex: Int
)

data class RadarAxis(
    val labelFr: String,
    val score: Int,
    val formulaFr: String
)

data class TypeHeatmapRow(
    val type: PokemonType,
    val weakCount: Int,
    val resistCount: Int,
    val immuneCount: Int,
    val superEffectiveCoverage: Int
)

data class RoleBreakdown(
    val roleFr: String,
    val count: Int,
    val membersFr: List<String>
)

data class SpeedProfileEntry(
    val nameFr: String,
    val effectiveSpeed: Int,
    val baseSpeed: Int,
    val speedTierNoteFr: String
)

data class AdvancedAnalyticsReport(
    val radarAxes: List<RadarAxis>,
    val heatmap: List<TypeHeatmapRow>,
    val roles: List<RoleBreakdown>,
    val speedProfile: List<SpeedProfileEntry>,
    val offensiveCoveragePercent: Int,
    val defensiveSafetyPercent: Int,
    val versatilityScore: Int,
    val versatilityFormulaFr: String,
    val methodologyNotesFr: List<String>
)

data class TeamComparisonSnapshot(
    val teamAName: String,
    val teamBName: String,
    val axisComparisons: List<Triple<String, Int, Int>>,
    val overallA: Int,
    val overallB: Int
)

/**
 * Deterministic Matchup Lab & Advanced Analytics Engine for PokéMeta Pro.
 * - Uses official Pokémon stat & damage formulas respecting format rules (Lv.50/100, EVs vs Champions SP, Doubles spread).
 * - Explicitly distinguishes EXACT calculations vs META_ESTIMATION.
 * - Never invents win probabilities. Every analytic score exposes its reproducible formula.
 */
object ProAnalyticsEngine {

    fun calculateStat(
        base: Int,
        iv: Int,
        evOrSp: Int,
        level: Int,
        isHp: Boolean,
        natureMultiplier: Double,
        useStatPoints: Boolean
    ): Int {
        val effectiveEv = if (useStatPoints) {
            if (evOrSp <= 0) 0 else ((evOrSp - 1) * 8 + 4).coerceIn(0, 252)
        } else {
            evOrSp.coerceIn(0, 252)
        }
        val effectiveIv = if (useStatPoints) 31 else iv.coerceIn(0, 31)
        return if (isHp) {
            if (base == 1) 1 else floor(((2 * base + effectiveIv + effectiveEv / 4) * level) / 100.0).toInt() + level + 10
        } else {
            val raw = floor(((2 * base + effectiveIv + effectiveEv / 4) * level) / 100.0).toInt() + 5
            floor(raw * natureMultiplier).toInt()
        }
    }

    fun effectiveSpeed(
        member: TeamMember,
        regulation: RegulationRuleset,
        tailwind: Boolean,
        weather: WeatherCondition,
        terrain: TerrainCondition
    ): Int {
        val spOrEv = if (regulation.useStatPoints) member.effectiveSpSpread.spe else member.evs.spe
        var spd = calculateStat(
            base = member.activeBaseStats.spe,
            iv = member.ivs.spe,
            evOrSp = spOrEv,
            level = regulation.defaultLevel,
            isHp = false,
            natureMultiplier = member.nature.multiplierFor(StatKey.SPE),
            useStatPoints = regulation.useStatPoints
        )
        if (member.item.equals("Choice Scarf", true)) spd = (spd * 1.5).toInt()
        if (tailwind) spd *= 2
        val ab = member.activeAbility
        if (weather == WeatherCondition.SUN && ab.equals("Chlorophyll", true)) spd *= 2
        if (weather == WeatherCondition.RAIN && ab.equals("Swift Swim", true)) spd *= 2
        if (weather == WeatherCondition.SAND && ab.equals("Sand Rush", true)) spd *= 2
        if (weather == WeatherCondition.SNOW && ab.equals("Slush Rush", true)) spd *= 2
        if (terrain == TerrainCondition.ELECTRIC && ab.equals("Surge Surfer", true)) spd *= 2
        return spd
    }

    fun calculateMoveDamage(
        attacker: TeamMember,
        defender: TeamMember,
        moveName: String,
        regulation: RegulationRuleset,
        scenario: MatchupScenario,
        precision: CalculationPrecision
    ): DamageCalcResult {
        val moveInfo = PokemonDatabase.findMove(moveName)
        val moveType = when {
            attacker.activeAbility.equals("Aerilate", true) && moveInfo?.type == PokemonType.NORMAL -> PokemonType.FLYING
            attacker.activeAbility.equals("Liquid Voice", true) && moveName.equals("Hyper Voice", true) -> PokemonType.WATER
            else -> moveInfo?.type ?: attacker.activeTypes.firstOrNull() ?: PokemonType.NORMAL
        }
        val category = moveInfo?.category ?: MoveCategory.SPECIAL
        val basePower = moveInfo?.power ?: 0
        val modifiers = mutableListOf<String>()

        if (category == MoveCategory.STATUS || basePower <= 0) {
            return DamageCalcResult(
                moveName = moveName,
                moveType = moveType,
                categoryFr = "Statut",
                minDamage = 0,
                maxDamage = 0,
                minPercent = 0.0,
                maxPercent = 0.0,
                koSummaryFr = "Soutien / Statut",
                precision = precision,
                modifiersAppliedFr = listOf("Capacité non offensive")
            )
        }

        // Check ability immunities
        val defAbility = defender.activeAbility
        val immuneByAbility = when {
            moveType == PokemonType.GROUND && defAbility.equals("Levitate", true) -> "Lévitation"
            moveType == PokemonType.GROUND && defAbility.equals("Earth Eater", true) -> "Absorbe-Terre"
            moveType == PokemonType.WATER && (defAbility.equals("Water Absorb", true) || defAbility.equals("Storm Drain", true)) -> defAbility
            moveType == PokemonType.FIRE && (defAbility.equals("Flash Fire", true) || defAbility.equals("Well-Baked Body", true)) -> defAbility
            moveType == PokemonType.ELECTRIC && defAbility.equals("Lightning Rod", true) -> "Paratonnerre"
            else -> null
        }

        val typeMult = if (immuneByAbility != null) {
            modifiers.add("Immunité ($immuneByAbility)")
            0.0
        } else {
            AffinityEngine.rawTypeEffectiveness(moveType, defender.activeTypes)
        }

        val level = regulation.defaultLevel
        val useSp = regulation.useStatPoints
        val atkSpread = if (useSp) attacker.effectiveSpSpread else attacker.evs
        val defSpread = if (useSp) defender.effectiveSpSpread else defender.evs

        val isPhysical = category == MoveCategory.PHYSICAL
        val isBodyPress = moveName.equals("Body Press", true)
        val atkStat = when {
            isBodyPress -> calculateStat(
                attacker.activeBaseStats.def, attacker.ivs.def, atkSpread.def, level, false,
                attacker.nature.multiplierFor(StatKey.DEF), useSp
            )
            isPhysical -> calculateStat(
                attacker.activeBaseStats.atk, attacker.ivs.atk, atkSpread.atk, level, false,
                attacker.nature.multiplierFor(StatKey.ATK), useSp
            )
            else -> calculateStat(
                attacker.activeBaseStats.spa, attacker.ivs.spa, atkSpread.spa, level, false,
                attacker.nature.multiplierFor(StatKey.SPA), useSp
            )
        }

        var defStat = if (isPhysical) {
            calculateStat(
                defender.activeBaseStats.def, defender.ivs.def, defSpread.def, level, false,
                defender.nature.multiplierFor(StatKey.DEF), useSp
            )
        } else {
            calculateStat(
                defender.activeBaseStats.spd, defender.ivs.spd, defSpread.spd, level, false,
                defender.nature.multiplierFor(StatKey.SPD), useSp
            )
        }

        val defHp = calculateStat(
            defender.activeBaseStats.hp, defender.ivs.hp, defSpread.hp, level, true, 1.0, useSp
        ).coerceAtLeast(1)

        // Defense stat modifiers
        if (!isPhysical && defender.item.equals("Assault Vest", true)) {
            defStat = (defStat * 1.5).toInt()
            modifiers.add("Veste de Combat (SpD x1.5)")
        }
        if (defender.item.equals("Eviolite", true)) {
            defStat = (defStat * 1.5).toInt()
            modifiers.add("Évoluroc (Def/SpD x1.5)")
        }
        if (!isPhysical && scenario.weather == WeatherCondition.SAND && PokemonType.ROCK in defender.activeTypes) {
            defStat = (defStat * 1.5).toInt()
            modifiers.add("Tempête de Sable (SpD Roche x1.5)")
        }
        if (isPhysical && scenario.weather == WeatherCondition.SNOW && PokemonType.ICE in defender.activeTypes) {
            defStat = (defStat * 1.5).toInt()
            modifiers.add("Neige (Def Glace x1.5)")
        }
        if (isPhysical && attacker.activeAbility.equals("Sword of Ruin", true)) {
            defStat = (defStat * 0.75).toInt()
            modifiers.add("Épée du Fléau (Def -25 %)")
        }
        if (!isPhysical && attacker.activeAbility.equals("Beads of Ruin", true)) {
            defStat = (defStat * 0.75).toInt()
            modifiers.add("Perles du Fléau (SpD -25 %)")
        }

        var effPower = basePower.toDouble()
        if (attacker.activeAbility.equals("Aerilate", true) && moveInfo?.type == PokemonType.NORMAL) {
            effPower *= 1.2
            modifiers.add("Peau Céleste (x1.2)")
        }
        if (attacker.activeAbility.equals("Technician", true) && basePower <= 60) {
            effPower *= 1.5
            modifiers.add("Technicien (x1.5)")
        }
        if (attacker.activeAbility.equals("Tough Claws", true) && isPhysical) {
            effPower *= 1.3
            modifiers.add("Griffe Dure (x1.3)")
        }
        if (attacker.activeAbility.equals("Sheer Force", true) && !isPhysical) {
            effPower *= 1.3
            modifiers.add("Sans Limite (x1.3)")
        }

        var effAtk = atkStat.toDouble()
        if (isPhysical && attacker.item.equals("Choice Band", true)) {
            effAtk *= 1.5
            modifiers.add("Bandeau Choix (x1.5)")
        }
        if (!isPhysical && attacker.item.equals("Choice Specs", true)) {
            effAtk *= 1.5
            modifiers.add("Lunettes Choix (x1.5)")
        }
        if (isPhysical && attacker.activeAbility.equals("Orichalcum Pulse", true) && scenario.weather == WeatherCondition.SUN) {
            effAtk *= 1.333
            modifiers.add("Pouls Orichalque (x1.33)")
        }
        if (!isPhysical && attacker.activeAbility.equals("Hadron Engine", true) && scenario.terrain == TerrainCondition.ELECTRIC) {
            effAtk *= 1.333
            modifiers.add("Moteur à Hadrons (x1.33)")
        }

        val baseDmg = floor(((2.0 * level / 5.0 + 2.0) * effPower * (effAtk / defStat.coerceAtLeast(1))) / 50.0) + 2.0

        var totalMod = 1.0
        // Doubles spread move reduction
        val isSpread = moveName.lowercase() in setOf(
            "heat wave", "dazzling gleam", "earthquake", "rock slide", "icy wind", "snarl",
            "astral barrage", "glacial lance", "precipice blades", "origin pulse", "water spout",
            "eruption", "hyper voice", "make it rain", "bleakwind storm", "sandsear storm", "muddy water", "blizzard"
        )
        if (scenario.isDoubles && isSpread) {
            totalMod *= 0.75
            modifiers.add("Cible multiple Duo (x0.75)")
        }

        // Weather damage modifiers
        when (scenario.weather) {
            WeatherCondition.SUN -> {
                if (moveType == PokemonType.FIRE) { totalMod *= 1.5; modifiers.add("Soleil (Feu x1.5)") }
                if (moveType == PokemonType.WATER) { totalMod *= 0.5; modifiers.add("Soleil (Eau x0.5)") }
            }
            WeatherCondition.RAIN -> {
                if (moveType == PokemonType.WATER) { totalMod *= 1.5; modifiers.add("Pluie (Eau x1.5)") }
                if (moveType == PokemonType.FIRE) { totalMod *= 0.5; modifiers.add("Pluie (Feu x0.5)") }
            }
            else -> Unit
        }

        // Terrain damage modifiers
        val attackerGrounded = PokemonType.FLYING !in attacker.activeTypes && !attacker.activeAbility.equals("Levitate", true)
        val defenderGrounded = PokemonType.FLYING !in defender.activeTypes && !defender.activeAbility.equals("Levitate", true)
        when (scenario.terrain) {
            TerrainCondition.ELECTRIC -> if (attackerGrounded && moveType == PokemonType.ELECTRIC) {
                totalMod *= 1.3; modifiers.add("Champ Électrifié (x1.3)")
            }
            TerrainCondition.GRASSY -> if (attackerGrounded && moveType == PokemonType.GRASS) {
                totalMod *= 1.3; modifiers.add("Champ Herbu (x1.3)")
            }
            TerrainCondition.PSYCHIC -> if (attackerGrounded && moveType == PokemonType.PSYCHIC) {
                totalMod *= 1.3; modifiers.add("Champ Psychique (x1.3)")
            }
            TerrainCondition.MISTY -> if (defenderGrounded && moveType == PokemonType.DRAGON) {
                totalMod *= 0.5; modifiers.add("Champ Brumeux (Dragon x0.5)")
            }
            TerrainCondition.NONE -> Unit
        }

        // STAB & Tera STAB
        val hasBaseStab = moveType in attacker.species.types
        val hasActiveStab = moveType in attacker.activeTypes
        if (attacker.simulateTera && regulation.allowTera && attacker.teraType == moveType) {
            val stab = if (hasBaseStab) 2.0 else 1.5
            totalMod *= stab
            modifiers.add(if (hasBaseStab) "Téra STAB (x2.0)" else "Téra STAB (x1.5)")
        } else if (hasActiveStab) {
            totalMod *= 1.5
            modifiers.add("STAB (x1.5)")
        }

        // Type effectiveness
        totalMod *= typeMult
        if (typeMult != 1.0 && immuneByAbility == null) {
            modifiers.add("Efficacité x${if (typeMult % 1.0 == 0.0) typeMult.toInt() else typeMult}")
        }

        // Burn
        if (scenario.attackerBurned && isPhysical && !attacker.activeAbility.equals("Guts", true)) {
            totalMod *= 0.5
            modifiers.add("Brûlure (x0.5)")
        }

        // Held item offensive boost
        when {
            attacker.item.equals("Life Orb", true) -> { totalMod *= 1.3; modifiers.add("Orbe Vie (x1.3)") }
            attacker.item.equals("Mystic Water", true) && moveType == PokemonType.WATER -> { totalMod *= 1.2; modifiers.add("Eau Mystique (x1.2)") }
            attacker.item.equals("Charcoal", true) && moveType == PokemonType.FIRE -> { totalMod *= 1.2; modifiers.add("Charbon (x1.2)") }
            attacker.item.equals("Black Glasses", true) && moveType == PokemonType.DARK -> { totalMod *= 1.2; modifiers.add("Lunettes Noires (x1.2)") }
        }

        // Multiscale / Shadow Shield full HP note
        if (defAbility.equals("Multiscale", true) || defAbility.equals("Shadow Shield", true)) {
            totalMod *= 0.5
            modifiers.add("$defAbility à PV pleins (x0.5)")
        }

        val minDmg = if (typeMult == 0.0) 0 else floor(baseDmg * 0.85 * totalMod).toInt().coerceAtLeast(1)
        val maxDmg = if (typeMult == 0.0) 0 else floor(baseDmg * 1.0 * totalMod).toInt().coerceAtLeast(1)
        val minPct = ((minDmg * 1000.0) / defHp).roundToInt() / 10.0
        val maxPct = ((maxDmg * 1000.0) / defHp).roundToInt() / 10.0

        val koSummary = when {
            maxDmg == 0 -> "Aucun dégât (Immunisé)"
            minPct >= 100.0 -> "OHKO garanti"
            maxPct >= 100.0 -> "Chance d'OHKO (${minPct}%–${maxPct}%)"
            minPct >= 50.0 -> "2HKO garanti"
            maxPct >= 50.0 -> "Chance de 2HKO"
            minPct >= 33.4 -> "3HKO garanti"
            maxPct >= 33.4 -> "Chance de 3HKO"
            else -> "4HKO ou plus"
        }

        return DamageCalcResult(
            moveName = moveName,
            moveType = moveType,
            categoryFr = if (isPhysical) "Physique" else "Spécial",
            minDamage = minDmg,
            maxDamage = maxDmg,
            minPercent = minPct,
            maxPercent = maxPct,
            koSummaryFr = koSummary,
            precision = precision,
            modifiersAppliedFr = modifiers
        )
    }

    fun evaluatePokemonMatchup(
        attacker: TeamMember,
        defender: TeamMember,
        regulation: RegulationRuleset,
        scenario: MatchupScenario,
        precision: CalculationPrecision
    ): PokemonMatchupReport {
        val spdA = effectiveSpeed(attacker, regulation, scenario.attackerTailwind, scenario.weather, scenario.terrain)
        val spdB = effectiveSpeed(defender, regulation, scenario.defenderTailwind, scenario.weather, scenario.terrain)

        val speedVerdict = when {
            spdA == spdB -> "Égalité de vitesse ($spdA vs $spdB — Speed Tie)"
            scenario.trickRoom -> if (spdA < spdB) {
                "${attacker.species.nameFr} agit en premier sous Distorsion ($spdA < $spdB)"
            } else {
                "${defender.species.nameFr} agit en premier sous Distorsion ($spdB < $spdA)"
            }
            else -> if (spdA > spdB) {
                "${attacker.species.nameFr} dépasse ${defender.species.nameFr} ($spdA > $spdB)"
            } else {
                "${defender.species.nameFr} dépasse ${attacker.species.nameFr} ($spdB > $spdA)"
            }
        }

        val atkMoves = attacker.moves.ifEmpty { attacker.species.notableMoves.take(4) }
            .map { calculateMoveDamage(attacker, defender, it, regulation, scenario, precision) }
            .sortedByDescending { it.maxPercent }
        val defMoves = defender.moves.ifEmpty { defender.species.notableMoves.take(4) }
            .map { calculateMoveDamage(defender, attacker, it, regulation, scenario.copy(
                attackerTailwind = scenario.defenderTailwind,
                defenderTailwind = scenario.attackerTailwind,
                attackerBurned = false
            ), precision) }
            .sortedByDescending { it.maxPercent }

        val notes = buildList {
            add("Format : ${regulation.shortName} (Nv. ${regulation.defaultLevel}, ${if (regulation.useStatPoints) "66 SP" else "EVs 510"}, ${if (scenario.isDoubles) "Duo" else "Solo"})")
            if (scenario.weather != WeatherCondition.NONE) add("Météo : ${scenario.weather.labelFr}")
            if (scenario.terrain != TerrainCondition.NONE) add("Terrain : ${scenario.terrain.labelFr}")
            if (scenario.trickRoom) add("Distorsion active (ordre de vitesse inversé)")
            if (precision == CalculationPrecision.META_ESTIMATION) {
                add("Estimation basée sur le set méta de référence pour l'adversaire.")
            }
        }

        return PokemonMatchupReport(
            attacker = attacker,
            defender = defender,
            attackerSpeed = spdA,
            defenderSpeed = spdB,
            speedVerdictFr = speedVerdict,
            attackerMoves = atkMoves,
            defenderMoves = defMoves,
            precision = precision,
            fieldNotesFr = notes
        )
    }

    fun computeTeamMatchupMatrix(
        myTeam: List<TeamMember>,
        oppTeam: List<TeamMember>,
        regulation: RegulationRuleset,
        scenario: MatchupScenario,
        precision: CalculationPrecision
    ): List<List<TeamMatrixCell>> {
        return myTeam.map { mine ->
            oppTeam.map { opp ->
                val report = evaluatePokemonMatchup(mine, opp, regulation, scenario, precision)
                val myBest = report.attackerMoves.firstOrNull()?.maxPercent ?: 0.0
                val oppBest = report.defenderMoves.firstOrNull()?.maxPercent ?: 0.0
                val myFirst = if (scenario.trickRoom) report.attackerSpeed < report.defenderSpeed else report.attackerSpeed > report.defenderSpeed
                val pressure = when {
                    myBest >= 100.0 && myFirst -> 2
                    myBest >= 65.0 && oppBest < 55.0 -> 2
                    myBest > oppBest + 18.0 -> 1
                    oppBest >= 100.0 && !myFirst -> -2
                    oppBest >= 65.0 && myBest < 55.0 -> -2
                    oppBest > myBest + 18.0 -> -1
                    else -> 0
                }
                TeamMatrixCell(
                    myMember = mine,
                    oppMember = opp,
                    myBestPct = myBest,
                    oppBestPct = oppBest,
                    myOutspeeds = myFirst,
                    pressureIndex = pressure
                )
            }
        }
    }

    /**
     * Produces explainable, reproducible Advanced Analytics for an active team.
     */
    fun computeAdvancedAnalytics(
        members: List<TeamMember>,
        analysis: FullCompetitiveAnalysis
    ): AdvancedAnalyticsReport {
        val reg = analysis.regulation
        if (members.isEmpty()) {
            return AdvancedAnalyticsReport(
                radarAxes = emptyList(),
                heatmap = emptyList(),
                roles = emptyList(),
                speedProfile = emptyList(),
                offensiveCoveragePercent = 0,
                defensiveSafetyPercent = 0,
                versatilityScore = 0,
                versatilityFormulaFr = "Ajoutez des Pokémon pour calculer les métriques.",
                methodologyNotesFr = emptyList()
            )
        }

        // 1) 18-type heatmap (defensive profile + offensive super-effective move count)
        val offensiveMoveTypes = members.flatMap { m ->
            m.moves.mapNotNull { mv ->
                val info = PokemonDatabase.findMove(mv)
                if (info != null && info.category != MoveCategory.STATUS && info.power > 0) info.type else null
            }
        }

        val heatmap = PokemonType.entries.map { attackType ->
            var weak = 0
            var resist = 0
            var immune = 0
            for (m in members) {
                val eff = AffinityEngine.rawTypeEffectiveness(attackType, m.activeTypes)
                when {
                    eff == 0.0 -> immune++
                    eff < 1.0 -> resist++
                    eff > 1.0 -> weak++
                }
            }
            val seCoverage = offensiveMoveTypes.count { mvType ->
                AffinityEngine.rawTypeEffectiveness(mvType, listOf(attackType)) > 1.0
            }
            TypeHeatmapRow(
                type = attackType,
                weakCount = weak,
                resistCount = resist,
                immuneCount = immune,
                superEffectiveCoverage = seCoverage
            )
        }

        val typesCoveredOffensively = heatmap.count { it.superEffectiveCoverage > 0 }
        val offensiveCoveragePct = ((typesCoveredOffensively * 100.0) / PokemonType.entries.size).roundToInt()

        val unexposedTypes = heatmap.count { it.weakCount <= 1 || (it.resistCount + it.immuneCount) >= it.weakCount }
        val defensiveSafetyPct = ((unexposedTypes * 100.0) / PokemonType.entries.size).roundToInt()

        // 2) Speed profile
        val speedProfile = members.map { m ->
            val eff = effectiveSpeed(m, reg, false, analysis.battleContext.weather, analysis.battleContext.terrain)
            val note = when {
                eff >= 175 -> "Très rapide"
                eff >= 130 -> "Rapide"
                eff >= 85 -> "Vitesse moyenne"
                else -> "Lent / Distorsion"
            }
            SpeedProfileEntry(
                nameFr = m.species.nameFr,
                effectiveSpeed = eff,
                baseSpeed = m.activeBaseStats.spe,
                speedTierNoteFr = note
            )
        }.sortedByDescending { it.effectiveSpeed }

        val hasSpeedControl = members.any { m ->
            m.moves.any {
                it.equals("Tailwind", true) || it.equals("Trick Room", true) ||
                    it.equals("Icy Wind", true) || it.equals("Electroweb", true)
            }
        }
        val maxSpeed = speedProfile.firstOrNull()?.effectiveSpeed ?: 0
        val minSpeed = speedProfile.lastOrNull()?.effectiveSpeed ?: 0
        val speedSpreadRange = (maxSpeed - minSpeed).coerceAtMost(140)
        val speedScore = (40 + (speedSpreadRange * 0.25).roundToInt() + if (hasSpeedControl) 25 else 0).coerceIn(0, 100)

        // 3) Role distribution
        val roleMap = linkedMapOf<String, MutableList<String>>(
            "Sweeper Physique" to mutableListOf(),
            "Sweeper Spécial" to mutableListOf(),
            "Support / Contrôle" to mutableListOf(),
            "Pivot / Bulky" to mutableListOf()
        )
        for (m in members) {
            val movesLower = m.moves.map { it.lowercase() }
            val supportCount = movesLower.count {
                it in setOf("fake out", "tailwind", "trick room", "follow me", "rage powder", "helping hand", "spore", "parting shot", "wide guard", "reflect", "light screen", "encore", "taunt")
            }
            val role = when {
                supportCount >= 2 -> "Support / Contrôle"
                m.activeBaseStats.hp + m.activeBaseStats.def + m.activeBaseStats.spd >= 300 && supportCount >= 1 -> "Pivot / Bulky"
                m.activeBaseStats.atk >= m.activeBaseStats.spa -> "Sweeper Physique"
                else -> "Sweeper Spécial"
            }
            roleMap.getValue(role).add(m.species.nameFr)
        }
        val roles = roleMap.filterValues { it.isNotEmpty() }.map { (k, v) -> RoleBreakdown(k, v.size, v) }

        // 4) Versatility score (explainable formula)
        val distinctRoles = roles.size
        val distinctTypes = members.flatMap { it.activeTypes }.distinct().size
        val hasPriority = members.any { m ->
            m.moves.any { it.lowercase() in setOf("fake out", "extreme speed", "aqua jet", "sucker punch", "grassy glide", "bullet punch", "thunderclap", "vacuum wave") }
        }
        val versatilityScore = (
            distinctRoles * 14 +
                (distinctTypes.coerceAtMost(9) * 4) +
                (if (hasSpeedControl) 12 else 0) +
                (if (hasPriority) 8 else 0)
            ).coerceIn(0, 100)
        val versatilityFormula = "Rôles distincts ($distinctRoles × 14) + Types distincts (${distinctTypes.coerceAtMost(9)} × 4) + Contrôle vitesse (${if (hasSpeedControl) "+12" else "+0"}) + Priorité (${if (hasPriority) "+8" else "+0"}) = $versatilityScore/100"

        val radarAxes = listOf(
            RadarAxis("Défense", analysis.scores.defense, "Score défensif du moteur d'affinités : ${analysis.scores.explanations.defenseFr.ifBlank { "${analysis.scores.defense}/100" }}"),
            RadarAxis("Offense", analysis.scores.offense, "Score offensif du moteur d'affinités : ${analysis.scores.explanations.offenseFr.ifBlank { "${analysis.scores.offense}/100" }}"),
            RadarAxis("Synergie", analysis.scores.synergy, "Complémentarité des résistances & rôles : ${analysis.scores.explanations.synergyFr.ifBlank { "${analysis.scores.synergy}/100" }}"),
            RadarAxis("Vitesse", speedScore, "Base 40 + amplitude vitesse (${speedSpreadRange} × 0.25) + contrôle vitesse (${if (hasSpeedControl) "+25" else "+0"})"),
            RadarAxis("Couverture", offensiveCoveragePct, "$typesCoveredOffensively/18 types touchés super efficacement par les attaques de l'équipe"),
            RadarAxis("Polyvalence", versatilityScore, versatilityFormula)
        )

        val methodology = listOf(
            "Tous les scores sont 100 % déterministes et reproductibles à partir des stats, types, talents et attaques du format ${reg.shortName}.",
            "Couverture offensive = part des 18 types Pokémon touchés en super efficace (x2 ou x4) par au moins une attaque offensive de l'équipe.",
            "Sécurité défensive = part des 18 types pour lesquels l'équipe dispose d'au moins autant de résistances/immunités que de faiblesses (ou ≤ 1 faiblesse).",
            "Aucune probabilité de victoire arbitraire n'est calculée ni affichée."
        )

        return AdvancedAnalyticsReport(
            radarAxes = radarAxes,
            heatmap = heatmap,
            roles = roles,
            speedProfile = speedProfile,
            offensiveCoveragePercent = offensiveCoveragePct,
            defensiveSafetyPercent = defensiveSafetyPct,
            versatilityScore = versatilityScore,
            versatilityFormulaFr = versatilityFormula,
            methodologyNotesFr = methodology
        )
    }

    fun compareTeams(
        teamAName: String,
        teamAMembers: List<TeamMember>,
        teamBName: String,
        teamBMembers: List<TeamMember>,
        regulation: RegulationRuleset,
        liveMeta: LiveMetaSnapshot? = null
    ): TeamComparisonSnapshot {
        val overrides = liveMeta?.usageOverrides.orEmpty()
        val analysisA = ThreatAndRecommenderEngine.runFullAnalysis(teamAMembers, regulation, liveUsageOverrides = overrides)
        val analysisB = ThreatAndRecommenderEngine.runFullAnalysis(teamBMembers, regulation, liveUsageOverrides = overrides)
        val advA = computeAdvancedAnalytics(teamAMembers, analysisA)
        val advB = computeAdvancedAnalytics(teamBMembers, analysisB)

        val pairs = advA.radarAxes.zip(advB.radarAxes).map { (a, b) ->
            Triple(a.labelFr, a.score, b.score)
        }
        return TeamComparisonSnapshot(
            teamAName = teamAName,
            teamBName = teamBName,
            axisComparisons = pairs,
            overallA = analysisA.scores.overall,
            overallB = analysisB.scores.overall
        )
    }
}
