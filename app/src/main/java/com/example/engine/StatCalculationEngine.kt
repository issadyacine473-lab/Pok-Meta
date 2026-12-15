package com.example.engine

import com.example.data.PokemonDatabase
import com.example.model.*
import com.example.utils.SpriteResolver
import kotlin.math.floor

data class CalculatedStats(
    val hp: Int,
    val atk: Int,
    val def: Int,
    val spa: Int,
    val spd: Int,
    val spe: Int
) {
    fun get(key: StatKey): Int = when (key) {
        StatKey.HP -> hp
        StatKey.ATK -> atk
        StatKey.DEF -> def
        StatKey.SPA -> spa
        StatKey.SPD -> spd
        StatKey.SPE -> spe
    }
}

/**
 * Exact Gen 9 (EV/IV) & Pokémon Champions (Stat Points: 66 SP total, 32 max/stat, fixed 31 IVs)
 * stat calculation engine, including official stage multipliers and Protosynthesis / Quark Drive
 * highest-stat calculation with exact tie-break priority (Atk > Def > SpA > SpD > Spe).
 */
object StatCalculationEngine {

    fun calculateHpStat(
        baseHp: Int,
        iv: Int,
        ev: Int,
        level: Int,
        useStatPoints: Boolean = false,
        sp: Int = 0
    ): Int {
        if (baseHp <= 0) return 1
        if (baseHp == 1) return 1 // Shedinja official rule
        val safeLevel = level.coerceIn(1, 100)
        return if (useStatPoints) {
            floor(((2.0 * baseHp) + 31.0) * safeLevel / 100.0).toInt() + safeLevel + 10 + sp.coerceIn(0, 32)
        } else {
            floor(((2.0 * baseHp) + iv.coerceIn(0, 31) + floor(ev.coerceIn(0, 252) / 4.0)) * safeLevel / 100.0).toInt() + safeLevel + 10
        }
    }

    fun calculateOtherStat(
        base: Int,
        iv: Int,
        ev: Int,
        level: Int,
        nature: Nature,
        statKey: StatKey,
        useStatPoints: Boolean = false,
        sp: Int = 0
    ): Int {
        if (base <= 0) return 1
        val safeLevel = level.coerceIn(1, 100)
        val core = if (useStatPoints) {
            floor(((2.0 * base) + 31.0) * safeLevel / 100.0) + 5.0 + sp.coerceIn(0, 32)
        } else {
            floor(((2.0 * base) + iv.coerceIn(0, 31) + floor(ev.coerceIn(0, 252) / 4.0)) * safeLevel / 100.0) + 5.0
        }
        return floor(core * nature.multiplierFor(statKey)).toInt().coerceAtLeast(1)
    }

    fun calculateAllStats(
        baseStats: BaseStats,
        ivs: StatSpread,
        evs: StatSpread,
        level: Int,
        nature: Nature,
        useStatPoints: Boolean = false,
        spSpread: StatSpread? = null
    ): CalculatedStats {
        val sp = if (useStatPoints) (spSpread ?: evs.toChampionsSp()) else StatSpread.ZERO_SP
        return CalculatedStats(
            hp = calculateHpStat(baseStats.hp, ivs.hp, evs.hp, level, useStatPoints, sp.hp),
            atk = calculateOtherStat(baseStats.atk, ivs.atk, evs.atk, level, nature, StatKey.ATK, useStatPoints, sp.atk),
            def = calculateOtherStat(baseStats.def, ivs.def, evs.def, level, nature, StatKey.DEF, useStatPoints, sp.def),
            spa = calculateOtherStat(baseStats.spa, ivs.spa, evs.spa, level, nature, StatKey.SPA, useStatPoints, sp.spa),
            spd = calculateOtherStat(baseStats.spd, ivs.spd, evs.spd, level, nature, StatKey.SPD, useStatPoints, sp.spd),
            spe = calculateOtherStat(baseStats.spe, ivs.spe, evs.spe, level, nature, StatKey.SPE, useStatPoints, sp.spe)
        )
    }

    fun calculateMemberStats(
        member: TeamMember,
        level: Int = member.level,
        useStatPoints: Boolean = false
    ): CalculatedStats = calculateAllStats(
        baseStats = member.activeBaseStats,
        ivs = member.ivs,
        evs = member.evs,
        level = level,
        nature = member.nature,
        useStatPoints = useStatPoints,
        spSpread = if (useStatPoints) member.effectiveSpSpread else null
    )

    fun stageMultiplier(stage: Int): Double {
        val s = stage.coerceIn(-6, 6)
        return if (s >= 0) (2.0 + s) / 2.0 else 2.0 / (2.0 - s)
    }

    /**
     * Exact official highest-stat selection for Protosynthesis & Quark Drive.
     * Tie-break order: Atk > Def > SpA > SpD > Spe.
     */
    fun paradoxHighestStat(stats: CalculatedStats): StatKey {
        var bestKey = StatKey.ATK
        var bestVal = stats.atk
        if (stats.def > bestVal) { bestVal = stats.def; bestKey = StatKey.DEF }
        if (stats.spa > bestVal) { bestVal = stats.spa; bestKey = StatKey.SPA }
        if (stats.spd > bestVal) { bestVal = stats.spd; bestKey = StatKey.SPD }
        if (stats.spe > bestVal) { bestKey = StatKey.SPE }
        return bestKey
    }

    /**
     * Returns the boosted StatKey if Protosynthesis or Quark Drive is active in [context], or null otherwise.
     */
    fun activeParadoxBoost(
        member: TeamMember,
        calculatedStats: CalculatedStats,
        context: BattleContext
    ): StatKey? {
        val abilityKey = PokemonDatabase.normalizeKey(member.activeAbility)
        val isProto = abilityKey == "protosynthesis" || abilityKey == "paleosynthese"
        val isQuark = !isProto && (abilityKey == "quarkdrive" || abilityKey == "chargequark")
        if (!isProto && !isQuark) return null
        val itemSlug = SpriteResolver.normalizeItemSlug(member.item)
        val triggered = (isProto && (context.weather == WeatherCondition.SUN || itemSlug == "booster-energy")) ||
            (isQuark && (context.terrain == TerrainCondition.ELECTRIC || itemSlug == "booster-energy"))
        return if (triggered) paradoxHighestStat(calculatedStats) else null
    }
}
