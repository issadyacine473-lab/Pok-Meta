package com.example.engine

import com.example.data.MoveCatalog
import com.example.data.PokemonDatabase
import com.example.model.*
import com.example.utils.SpriteResolver
import kotlin.math.floor
import kotlin.math.roundToInt

data class DamageResult(
    val moveNameFr: String,
    val moveNameEn: String,
    val effectiveType: PokemonType,
    val typeEffectiveness: Double,
    val minDamage: Int,
    val maxDamage: Int,
    val defenderMaxHp: Int,
    val minPercent: Double,
    val maxPercent: Double,
    val ohkoChancePercent: Double,
    val twoHkoChancePercent: Double,
    val hitsToKoLabelFr: String,
    val isComplete: Boolean = true,
    val notes: List<String> = emptyList()
)

data class ThreatDamageSample(
    val typeEffectiveness: Double,
    val maxPercent: Double,
    val ohkoChancePercent: Double
)

/**
 * Deterministic Gen 9 / Pokémon Champions damage calculation engine producing exact 16-roll
 * damage ranges, OHKO/2HKO probabilities, dynamic move typing (Weather Ball, Tera Blast,
 * Aerilate, Pixilate, Liquid Voice), STAB/Tera STAB, items, abilities, weather, terrain,
 * screens, burn, spread penalty, and special mechanics (Body Press, Foul Play, Psyshock,
 * Freeze-Dry, multi-hit, weight-based moves).
 */
object DamageCalculationEngine {

    fun resolveEffectiveMoveType(
        move: MoveData,
        attacker: TeamMember,
        weather: WeatherCondition
    ): PokemonType {
        val abilityKey = PokemonDatabase.normalizeKey(attacker.activeAbility)
        return when {
            move.id == "weather-ball" -> when (weather) {
                WeatherCondition.SUN -> PokemonType.FIRE
                WeatherCondition.RAIN -> PokemonType.WATER
                WeatherCondition.SAND -> PokemonType.ROCK
                WeatherCondition.SNOW -> PokemonType.ICE
                WeatherCondition.NONE -> PokemonType.NORMAL
            }
            move.id == "tera-blast" && attacker.simulateTera -> attacker.teraType
            abilityKey == "aerilate" && move.type == PokemonType.NORMAL -> PokemonType.FLYING
            abilityKey == "pixilate" && move.type == PokemonType.NORMAL -> PokemonType.FAIRY
            abilityKey in setOf("liquidvoice", "hydratafon") && move.isSound -> PokemonType.WATER
            else -> move.type
        }
    }

    fun calculateDamage(
        attacker: TeamMember,
        defender: TeamMember,
        moveNameOrId: String,
        context: BattleContext,
        attackerIsUser: Boolean = true
    ): DamageResult {
        val move = MoveCatalog.findMove(moveNameOrId)
        val defStats = StatCalculationEngine.calculateMemberStats(defender, context.level, context.useStatPoints)
        val defHp = defStats.hp.coerceAtLeast(1)

        if (move == null) {
            return DamageResult(
                moveNameFr = moveNameOrId,
                moveNameEn = moveNameOrId,
                effectiveType = PokemonType.NORMAL,
                typeEffectiveness = 1.0,
                minDamage = 0,
                maxDamage = 0,
                defenderMaxHp = defHp,
                minPercent = 0.0,
                maxPercent = 0.0,
                ohkoChancePercent = 0.0,
                twoHkoChancePercent = 0.0,
                hitsToKoLabelFr = "Inconnu",
                isComplete = false,
                notes = listOf("Attaque absente du catalogue de dégâts")
            )
        }

        val effType = resolveEffectiveMoveType(move, attacker, context.weather)
        if (move.category == MoveCategory.STATUS) {
            return DamageResult(
                moveNameFr = move.nameFr,
                moveNameEn = move.nameEn,
                effectiveType = effType,
                typeEffectiveness = 1.0,
                minDamage = 0,
                maxDamage = 0,
                defenderMaxHp = defHp,
                minPercent = 0.0,
                maxPercent = 0.0,
                ohkoChancePercent = 0.0,
                twoHkoChancePercent = 0.0,
                hitsToKoLabelFr = "Statut",
                isComplete = true
            )
        }

        val atkStats = StatCalculationEngine.calculateMemberStats(attacker, context.level, context.useStatPoints)
        val atkAbility = PokemonDatabase.normalizeKey(attacker.activeAbility)
        val defAbility = PokemonDatabase.normalizeKey(defender.activeAbility)
        val atkItem = SpriteResolver.normalizeItemSlug(attacker.item)
        val defItem = SpriteResolver.normalizeItemSlug(defender.item)
        val notes = mutableListOf<String>()

        // Type effectiveness (with Freeze-Dry & ability/item immunities)
        var effectiveness = if (move.id == "freeze-dry" && PokemonType.WATER in defender.activeTypes) {
            val nonWater = defender.activeTypes.filter { it != PokemonType.WATER }
            val baseEff = AffinityEngine.rawTypeEffectiveness(PokemonType.ICE, nonWater) * 2.0
            if (defAbility == "thickfat") baseEff * 0.5 else baseEff
        } else {
            val (mult, note) = AffinityEngine.defensiveMultiplierFor(defender, effType)
            if (note != null) notes.add(note)
            // Scrappy / Mind's Eye hit Ghost with Normal/Fighting
            if (mult == 0.0 && PokemonType.GHOST in defender.activeTypes &&
                (effType == PokemonType.NORMAL || effType == PokemonType.FIGHTING) &&
                atkAbility in setOf("scrappy", "mindseye")
            ) {
                AffinityEngine.rawTypeEffectiveness(effType, defender.activeTypes.filter { it != PokemonType.GHOST })
            } else mult
        }

        if (effectiveness == 0.0) {
            return DamageResult(
                moveNameFr = move.nameFr,
                moveNameEn = move.nameEn,
                effectiveType = effType,
                typeEffectiveness = 0.0,
                minDamage = 0,
                maxDamage = 0,
                defenderMaxHp = defHp,
                minPercent = 0.0,
                maxPercent = 0.0,
                ohkoChancePercent = 0.0,
                twoHkoChancePercent = 0.0,
                hitsToKoLabelFr = "Immunisé",
                isComplete = true,
                notes = notes
            )
        }

        // Dynamic Base Power
        var basePower = when {
            move.id == "weather-ball" && context.weather != WeatherCondition.NONE -> {
                notes.add("Ball'Météo 100 BP (${context.weather.labelFr})")
                100.0
            }
            move.id == "low-kick" || move.id == "grass-knot" -> weightPower(defender.species.weightKg)
            move.id == "heavy-slam" -> heavySlamPower(attacker.species.weightKg, defender.species.weightKg)
            move.id == "electro-drift" || move.id == "collision-course" -> {
                if (effectiveness >= 2.0) move.power * 1.3333 else move.power.toDouble()
            }
            else -> move.power.toDouble()
        }

        // Power-modifying abilities
        if (atkAbility in setOf("aerilate", "pixilate") && move.type == PokemonType.NORMAL) {
            basePower *= 1.2
        }
        if (atkAbility == "technician" && basePower <= 60.0) {
            basePower *= 1.5
            notes.add("Technicien ×1.5")
        }
        if (atkAbility == "toughclaws" && move.isContact) {
            basePower *= 1.3
            notes.add("Griffe Dure ×1.3")
        }
        if (atkAbility == "sheerforce" && move.category != MoveCategory.STATUS) {
            basePower *= 1.3
        }
        if (atkAbility == "ironfist" && move.isPunch) {
            basePower *= 1.2
        }
        if (atkAbility == "sharpness" && move.id in setOf("sacred-sword", "kowtow-cleave", "aqua-cutter", "night-slash")) {
            basePower *= 1.5
        }
        if (atkAbility == "waterbubble" && effType == PokemonType.WATER) {
            basePower *= 2.0
        }
        if (atkAbility == "transistor" && effType == PokemonType.ELECTRIC) {
            basePower *= 1.3
        }
        if (atkAbility == "dragonsmaw" && effType == PokemonType.DRAGON) {
            basePower *= 1.5
        }

        // Category resolution (Tera Blast uses Atk if Atk > SpA when Tera active)
        val isPhysical = when {
            move.id == "tera-blast" && attacker.simulateTera -> atkStats.atk > atkStats.spa
            else -> move.category == MoveCategory.PHYSICAL
        }

        // Offensive stat selection
        val atkParadox = StatCalculationEngine.activeParadoxBoost(attacker, atkStats, context)
        var attackStat = when {
            move.usesDefenseAsAttack -> atkStats.def.toDouble()
            move.usesTargetAttack -> defStats.atk.toDouble()
            isPhysical -> atkStats.atk.toDouble()
            else -> atkStats.spa.toDouble()
        }

        if (isPhysical && !move.usesDefenseAsAttack && !move.usesTargetAttack) {
            if (atkAbility in setOf("hugepower", "purepower")) {
                attackStat *= 2.0
                notes.add("Coloforce ×2")
            }
            if (atkAbility == "orichalcumpulse" && context.weather == WeatherCondition.SUN) {
                attackStat *= 1.3333
            }
            if (atkItem == "choice-band") attackStat *= 1.5
            if (atkParadox == StatKey.ATK) attackStat *= 1.3
            if (defAbility == "tabletsofruin" && atkAbility != "tabletsofruin") attackStat *= 0.75
        } else if (!isPhysical) {
            if (atkAbility == "hadronengine" && context.terrain == TerrainCondition.ELECTRIC) {
                attackStat *= 1.3333
            }
            if (atkItem == "choice-specs") attackStat *= 1.5
            if (atkParadox == StatKey.SPA) attackStat *= 1.3
            if (defAbility == "vesselofruin" && atkAbility != "vesselofruin") attackStat *= 0.75
        } else if (move.usesDefenseAsAttack && atkParadox == StatKey.DEF) {
            attackStat *= 1.3
        }

        // Defensive stat selection
        val targetsDef = isPhysical || move.targetsPhysicalDefense
        val defParadox = StatCalculationEngine.activeParadoxBoost(defender, defStats, context)
        var defenseStat = if (targetsDef) defStats.def.toDouble() else defStats.spd.toDouble()

        if (targetsDef) {
            if (context.weather == WeatherCondition.SNOW && PokemonType.ICE in defender.activeTypes) {
                defenseStat *= 1.5
            }
            if (defParadox == StatKey.DEF) defenseStat *= 1.3
            if (atkAbility == "swordofruin" && defAbility != "swordofruin") defenseStat *= 0.75
        } else {
            if (context.weather == WeatherCondition.SAND && PokemonType.ROCK in defender.activeTypes) {
                defenseStat *= 1.5
            }
            if (defItem == "assault-vest") defenseStat *= 1.5
            if (defParadox == StatKey.SPD) defenseStat *= 1.3
            if (atkAbility == "beadsofruin" && defAbility != "beadsofruin") defenseStat *= 0.75
        }
        if (defItem == "eviolite") {
            defenseStat *= 1.5
        }

        // Core Pokémon damage formula
        val levelFactor = floor((2.0 * context.level) / 5.0) + 2.0
        val baseDamage = floor(floor(levelFactor * basePower * (attackStat / defenseStat.coerceAtLeast(1.0))) / 50.0) + 2.0

        // Multipliers
        var modifier = 1.0
        if (context.isDoubles && move.isSpread) modifier *= 0.75

        // Weather modifier
        when (context.weather) {
            WeatherCondition.SUN -> when (effType) {
                PokemonType.FIRE -> modifier *= 1.5
                PokemonType.WATER -> modifier *= 0.5
                else -> Unit
            }
            WeatherCondition.RAIN -> when (effType) {
                PokemonType.WATER -> modifier *= 1.5
                PokemonType.FIRE -> modifier *= 0.5
                else -> Unit
            }
            else -> Unit
        }

        // Terrain modifier
        when (context.terrain) {
            TerrainCondition.ELECTRIC -> if (effType == PokemonType.ELECTRIC) modifier *= 1.3
            TerrainCondition.GRASSY -> {
                if (effType == PokemonType.GRASS) modifier *= 1.3
                if (move.id == "earthquake") modifier *= 0.5
            }
            TerrainCondition.PSYCHIC -> if (effType == PokemonType.PSYCHIC) modifier *= 1.3
            TerrainCondition.MISTY -> if (effType == PokemonType.DRAGON) modifier *= 0.5
            TerrainCondition.NONE -> Unit
        }

        // Critical hit
        val isCrit = move.alwaysCrits
        if (isCrit) {
            modifier *= 1.5
            notes.add("Critique garanti")
        }

        // STAB & Tera STAB
        val isOriginalStab = effType in attacker.species.types ||
            (attacker.simulateMega && attacker.activeMegaForm != null && effType in attacker.activeMegaForm!!.types)
        val isTeraStab = attacker.simulateTera && attacker.teraType == effType
        val isAdaptability = atkAbility == "adaptability"
        val stabMult = when {
            isTeraStab && isOriginalStab -> if (isAdaptability) 2.25 else 2.0
            isTeraStab || isOriginalStab -> if (isAdaptability) 2.0 else 1.5
            else -> 1.0
        }
        modifier *= stabMult

        // Type effectiveness
        modifier *= effectiveness

        // Burn halving (physical non-Facade/non-Guts)
        val attackerStatus = if (attackerIsUser) context.userStatus else context.opponentStatus
        if (isPhysical && attackerStatus == StatusCondition.BURN && atkAbility != "guts" && move.id != "facade") {
            modifier *= 0.5
            notes.add("Brûlure ×0.5")
        }

        // Screens (bypassed by Crits or Infiltrator)
        val screenActive = if (attackerIsUser) {
            if (targetsDef) context.opponentReflect else context.opponentLightScreen
        } else {
            if (targetsDef) context.userReflect else context.userLightScreen
        }
        if (screenActive && !isCrit && atkAbility != "infiltrator") {
            modifier *= if (context.isDoubles) 0.6667 else 0.5
        }

        // Held item damage boosts
        when (atkItem) {
            "life-orb" -> modifier *= 1.3
            "expert-belt" -> if (effectiveness >= 2.0) modifier *= 1.2
            "mystic-water" -> if (effType == PokemonType.WATER) modifier *= 1.2
            "charcoal" -> if (effType == PokemonType.FIRE) modifier *= 1.2
            "magnet" -> if (effType == PokemonType.ELECTRIC) modifier *= 1.2
            "black-glasses" -> if (effType == PokemonType.DARK) modifier *= 1.2
            "soul-dew" -> if (attacker.species.baseSpeciesKey in setOf("latias", "latios") &&
                (effType == PokemonType.DRAGON || effType == PokemonType.PSYCHIC)
            ) modifier *= 1.2
        }

        // Multiscale / Shadow Shield / Parental Bond
        if (defAbility in setOf("multiscale", "shadowshield")) {
            modifier *= 0.5
            notes.add("Multiécaille/Spectro-Bouclier ×0.5")
        }
        if (atkAbility == "parentalbond" && !move.isSpread && !move.isMultiHit) {
            modifier *= 1.25
        }

        val hitCount = if (move.isMultiHit) {
            if (atkItem == "loaded-dice" && move.maxHits >= 4) 4 else ((move.minHits + move.maxHits) / 2).coerceAtLeast(move.minHits)
        } else 1

        // 16 official damage rolls (85..100)
        val rolls = (85..100).map { r ->
            val singleHit = floor(floor(baseDamage * r / 100.0) * modifier).toInt().coerceAtLeast(1)
            singleHit * hitCount
        }
        val minDmg = rolls.first()
        val maxDmg = rolls.last()
        val minPct = (minDmg * 100.0 / defHp)
        val maxPct = (maxDmg * 100.0 / defHp)

        val ohkoCount = rolls.count { it >= defHp }
        val ohkoChance = (ohkoCount * 100.0 / 16.0)

        var twoHkoPairs = 0
        for (r1 in rolls) {
            for (r2 in rolls) {
                if (r1 + r2 >= defHp) twoHkoPairs++
            }
        }
        val twoHkoChance = (twoHkoPairs * 100.0 / 256.0)

        val koLabel = when {
            ohkoChance >= 100.0 -> "OHKO garanti"
            ohkoChance > 0.0 -> "OHKO ${ohkoChance.roundToInt()}%"
            twoHkoChance >= 100.0 -> "2HKO garanti"
            twoHkoChance > 0.0 -> "2HKO ${twoHkoChance.roundToInt()}%"
            maxPct >= 33.4 -> "3HKO"
            maxPct >= 25.0 -> "4HKO"
            else -> "5HKO+"
        }

        return DamageResult(
            moveNameFr = move.nameFr,
            moveNameEn = move.nameEn,
            effectiveType = effType,
            typeEffectiveness = effectiveness,
            minDamage = minDmg,
            maxDamage = maxDmg,
            defenderMaxHp = defHp,
            minPercent = minPct,
            maxPercent = maxPct,
            ohkoChancePercent = ohkoChance,
            twoHkoChancePercent = twoHkoChance,
            hitsToKoLabelFr = koLabel,
            isComplete = true,
            notes = notes
        )
    }

    /**
     * Bit-exact lightweight damage evaluator for [ThreatAndRecommenderEngine] using precomputed
     * actor stats, ability keys, item slugs, and Paradox boosts (avoids 256-pair 2HKO loops and
     * per-call string/list allocations).
     */
    fun calculateThreatSample(
        attacker: TeamMember,
        atkStats: CalculatedStats,
        atkAbility: String,
        atkItem: String,
        atkParadox: StatKey?,
        defender: TeamMember,
        defStats: CalculatedStats,
        defAbility: String,
        defItem: String,
        defParadox: StatKey?,
        move: MoveData,
        context: BattleContext,
        attackerIsUser: Boolean
    ): ThreatDamageSample {
        if (move.category == MoveCategory.STATUS) {
            return ThreatDamageSample(1.0, 0.0, 0.0)
        }
        val defHp = defStats.hp.coerceAtLeast(1)
        val effType = when {
            move.id == "weather-ball" -> when (context.weather) {
                WeatherCondition.SUN -> PokemonType.FIRE
                WeatherCondition.RAIN -> PokemonType.WATER
                WeatherCondition.SAND -> PokemonType.ROCK
                WeatherCondition.SNOW -> PokemonType.ICE
                WeatherCondition.NONE -> PokemonType.NORMAL
            }
            move.id == "tera-blast" && attacker.simulateTera -> attacker.teraType
            atkAbility == "aerilate" && move.type == PokemonType.NORMAL -> PokemonType.FLYING
            atkAbility == "pixilate" && move.type == PokemonType.NORMAL -> PokemonType.FAIRY
            (atkAbility == "liquidvoice" || atkAbility == "hydratafon") && move.isSound -> PokemonType.WATER
            else -> move.type
        }

        val defTypes = defender.activeTypes
        val effectiveness = if (move.id == "freeze-dry" && PokemonType.WATER in defTypes) {
            val nonWater = defTypes.filter { it != PokemonType.WATER }
            val baseEff = AffinityEngine.rawTypeEffectiveness(PokemonType.ICE, nonWater) * 2.0
            if (defAbility == "thickfat") baseEff * 0.5 else baseEff
        } else {
            val mult = AffinityEngine.defensiveMultiplierFor(defender, effType).first
            if (mult == 0.0 && PokemonType.GHOST in defTypes &&
                (effType == PokemonType.NORMAL || effType == PokemonType.FIGHTING) &&
                (atkAbility == "scrappy" || atkAbility == "mindseye")
            ) {
                AffinityEngine.rawTypeEffectiveness(effType, defTypes.filter { it != PokemonType.GHOST })
            } else mult
        }

        if (effectiveness == 0.0) {
            return ThreatDamageSample(0.0, 0.0, 0.0)
        }

        var basePower = when (move.id) {
            "weather-ball" -> if (context.weather != WeatherCondition.NONE) 100.0 else move.power.toDouble()
            "low-kick", "grass-knot" -> weightPower(defender.species.weightKg)
            "heavy-slam" -> heavySlamPower(attacker.species.weightKg, defender.species.weightKg)
            "electro-drift", "collision-course" -> if (effectiveness >= 2.0) move.power * 1.3333 else move.power.toDouble()
            else -> move.power.toDouble()
        }

        if ((atkAbility == "aerilate" || atkAbility == "pixilate") && move.type == PokemonType.NORMAL) basePower *= 1.2
        if (atkAbility == "technician" && basePower <= 60.0) basePower *= 1.5
        if (atkAbility == "toughclaws" && move.isContact) basePower *= 1.3
        if (atkAbility == "sheerforce") basePower *= 1.3
        if (atkAbility == "ironfist" && move.isPunch) basePower *= 1.2
        if (atkAbility == "sharpness" && (move.id == "sacred-sword" || move.id == "kowtow-cleave" || move.id == "aqua-cutter" || move.id == "night-slash")) {
            basePower *= 1.5
        }
        if (atkAbility == "waterbubble" && effType == PokemonType.WATER) basePower *= 2.0
        if (atkAbility == "transistor" && effType == PokemonType.ELECTRIC) basePower *= 1.3
        if (atkAbility == "dragonsmaw" && effType == PokemonType.DRAGON) basePower *= 1.5

        val isPhysical = if (move.id == "tera-blast" && attacker.simulateTera) {
            atkStats.atk > atkStats.spa
        } else {
            move.category == MoveCategory.PHYSICAL
        }

        var attackStat = when {
            move.usesDefenseAsAttack -> atkStats.def.toDouble()
            move.usesTargetAttack -> defStats.atk.toDouble()
            isPhysical -> atkStats.atk.toDouble()
            else -> atkStats.spa.toDouble()
        }

        if (isPhysical && !move.usesDefenseAsAttack && !move.usesTargetAttack) {
            if (atkAbility == "hugepower" || atkAbility == "purepower") attackStat *= 2.0
            if (atkAbility == "orichalcumpulse" && context.weather == WeatherCondition.SUN) attackStat *= 1.3333
            if (atkItem == "choice-band") attackStat *= 1.5
            if (atkParadox == StatKey.ATK) attackStat *= 1.3
            if (defAbility == "tabletsofruin" && atkAbility != "tabletsofruin") attackStat *= 0.75
        } else if (!isPhysical) {
            if (atkAbility == "hadronengine" && context.terrain == TerrainCondition.ELECTRIC) attackStat *= 1.3333
            if (atkItem == "choice-specs") attackStat *= 1.5
            if (atkParadox == StatKey.SPA) attackStat *= 1.3
            if (defAbility == "vesselofruin" && atkAbility != "vesselofruin") attackStat *= 0.75
        } else if (move.usesDefenseAsAttack && atkParadox == StatKey.DEF) {
            attackStat *= 1.3
        }

        val targetsDef = isPhysical || move.targetsPhysicalDefense
        var defenseStat = if (targetsDef) defStats.def.toDouble() else defStats.spd.toDouble()
        if (targetsDef) {
            if (context.weather == WeatherCondition.SNOW && PokemonType.ICE in defTypes) defenseStat *= 1.5
            if (defParadox == StatKey.DEF) defenseStat *= 1.3
            if (atkAbility == "swordofruin" && defAbility != "swordofruin") defenseStat *= 0.75
        } else {
            if (context.weather == WeatherCondition.SAND && PokemonType.ROCK in defTypes) defenseStat *= 1.5
            if (defItem == "assault-vest") defenseStat *= 1.5
            if (defParadox == StatKey.SPD) defenseStat *= 1.3
            if (atkAbility == "beadsofruin" && defAbility != "beadsofruin") defenseStat *= 0.75
        }
        if (defItem == "eviolite") defenseStat *= 1.5

        val levelFactor = floor((2.0 * context.level) / 5.0) + 2.0
        val baseDamage = floor(floor(levelFactor * basePower * (attackStat / defenseStat.coerceAtLeast(1.0))) / 50.0) + 2.0

        var modifier = 1.0
        if (context.isDoubles && move.isSpread) modifier *= 0.75
        when (context.weather) {
            WeatherCondition.SUN -> when (effType) {
                PokemonType.FIRE -> modifier *= 1.5
                PokemonType.WATER -> modifier *= 0.5
                else -> Unit
            }
            WeatherCondition.RAIN -> when (effType) {
                PokemonType.WATER -> modifier *= 1.5
                PokemonType.FIRE -> modifier *= 0.5
                else -> Unit
            }
            else -> Unit
        }
        when (context.terrain) {
            TerrainCondition.ELECTRIC -> if (effType == PokemonType.ELECTRIC) modifier *= 1.3
            TerrainCondition.GRASSY -> {
                if (effType == PokemonType.GRASS) modifier *= 1.3
                if (move.id == "earthquake") modifier *= 0.5
            }
            TerrainCondition.PSYCHIC -> if (effType == PokemonType.PSYCHIC) modifier *= 1.3
            TerrainCondition.MISTY -> if (effType == PokemonType.DRAGON) modifier *= 0.5
            TerrainCondition.NONE -> Unit
        }
        val isCrit = move.alwaysCrits
        if (isCrit) modifier *= 1.5

        val isOriginalStab = effType in attacker.species.types ||
            (attacker.simulateMega && attacker.activeMegaForm != null && effType in attacker.activeMegaForm!!.types)
        val isTeraStab = attacker.simulateTera && attacker.teraType == effType
        val isAdaptability = atkAbility == "adaptability"
        modifier *= when {
            isTeraStab && isOriginalStab -> if (isAdaptability) 2.25 else 2.0
            isTeraStab || isOriginalStab -> if (isAdaptability) 2.0 else 1.5
            else -> 1.0
        }
        modifier *= effectiveness

        val attackerStatus = if (attackerIsUser) context.userStatus else context.opponentStatus
        if (isPhysical && attackerStatus == StatusCondition.BURN && atkAbility != "guts" && move.id != "facade") {
            modifier *= 0.5
        }
        val screenActive = if (attackerIsUser) {
            if (targetsDef) context.opponentReflect else context.opponentLightScreen
        } else {
            if (targetsDef) context.userReflect else context.userLightScreen
        }
        if (screenActive && !isCrit && atkAbility != "infiltrator") {
            modifier *= if (context.isDoubles) 0.6667 else 0.5
        }
        when (atkItem) {
            "life-orb" -> modifier *= 1.3
            "expert-belt" -> if (effectiveness >= 2.0) modifier *= 1.2
            "mystic-water" -> if (effType == PokemonType.WATER) modifier *= 1.2
            "charcoal" -> if (effType == PokemonType.FIRE) modifier *= 1.2
            "magnet" -> if (effType == PokemonType.ELECTRIC) modifier *= 1.2
            "black-glasses" -> if (effType == PokemonType.DARK) modifier *= 1.2
            "soul-dew" -> if ((attacker.species.baseSpeciesKey == "latias" || attacker.species.baseSpeciesKey == "latios") &&
                (effType == PokemonType.DRAGON || effType == PokemonType.PSYCHIC)
            ) modifier *= 1.2
        }
        if (defAbility == "multiscale" || defAbility == "shadowshield") modifier *= 0.5
        if (atkAbility == "parentalbond" && !move.isSpread && !move.isMultiHit) modifier *= 1.25

        val hitCount = if (move.isMultiHit) {
            if (atkItem == "loaded-dice" && move.maxHits >= 4) 4 else ((move.minHits + move.maxHits) / 2).coerceAtLeast(move.minHits)
        } else 1

        var ohkoCount = 0
        var maxDmg = 0
        for (r in 85..100) {
            val dmg = floor(floor(baseDamage * r / 100.0) * modifier).toInt().coerceAtLeast(1) * hitCount
            if (dmg >= defHp) ohkoCount++
            maxDmg = dmg
        }
        return ThreatDamageSample(
            typeEffectiveness = effectiveness,
            maxPercent = maxDmg * 100.0 / defHp,
            ohkoChancePercent = ohkoCount * 100.0 / 16.0
        )
    }

    private fun weightPower(weightKg: Double): Double = when {
        weightKg < 10.0 -> 20.0
        weightKg < 25.0 -> 40.0
        weightKg < 50.0 -> 60.0
        weightKg < 100.0 -> 80.0
        weightKg < 200.0 -> 100.0
        else -> 120.0
    }

    private fun heavySlamPower(attackerKg: Double, defenderKg: Double): Double {
        val ratio = attackerKg / defenderKg.coerceAtLeast(0.1)
        return when {
            ratio >= 5.0 -> 120.0
            ratio >= 4.0 -> 100.0
            ratio >= 3.0 -> 80.0
            ratio >= 2.0 -> 60.0
            else -> 40.0
        }
    }
}
