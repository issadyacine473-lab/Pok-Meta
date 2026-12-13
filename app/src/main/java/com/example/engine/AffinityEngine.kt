package com.example.engine

import com.example.data.PokemonDatabase
import com.example.model.*
import com.example.utils.SpriteResolver

data class DefensiveModifierNote(
    val sourceFr: String,
    val effectFr: String
)

data class TypeRowSummary(
    val attackingType: PokemonType,
    val multipliersBySlot: List<Double>,
    val notesBySlot: List<String?>,
    val weakCount: Int,
    val quadWeakCount: Int,
    val resistCount: Int,
    val immuneCount: Int,
    val isCriticalWeakness: Boolean
)

data class DualTypeCoverageCheck(
    val labelFr: String,
    val types: List<PokemonType>,
    val bestMultiplier: Double,
    val bestMoveFr: String?,
    val bestUserFr: String?
)

data class OffensiveCoverageReport(
    val superEffectiveCounts: Map<PokemonType, Int>,
    val uncoveredSingleTypes: List<PokemonType>,
    val dualTypeWalls: List<DualTypeCoverageCheck>,
    val physicalCount: Int,
    val specialCount: Int,
    val statusCount: Int,
    val stabMoveCount: Int,
    val coverageScore: Int
)

data class AffinityReport(
    val rows: List<TypeRowSummary>,
    val criticalWeaknesses: List<TypeRowSummary>,
    val offensive: OffensiveCoverageReport,
    val defenseScore: Int
)

object AffinityEngine {

    private val TYPE_CHART: Map<PokemonType, Map<PokemonType, Double>> = mapOf(
        PokemonType.NORMAL to mapOf(
            PokemonType.ROCK to 0.5, PokemonType.STEEL to 0.5, PokemonType.GHOST to 0.0
        ),
        PokemonType.FIRE to mapOf(
            PokemonType.FIRE to 0.5, PokemonType.WATER to 0.5, PokemonType.GRASS to 2.0,
            PokemonType.ICE to 2.0, PokemonType.BUG to 2.0, PokemonType.ROCK to 0.5,
            PokemonType.DRAGON to 0.5, PokemonType.STEEL to 2.0
        ),
        PokemonType.WATER to mapOf(
            PokemonType.FIRE to 2.0, PokemonType.WATER to 0.5, PokemonType.GRASS to 0.5,
            PokemonType.GROUND to 2.0, PokemonType.ROCK to 2.0, PokemonType.DRAGON to 0.5
        ),
        PokemonType.ELECTRIC to mapOf(
            PokemonType.WATER to 2.0, PokemonType.ELECTRIC to 0.5, PokemonType.GRASS to 0.5,
            PokemonType.GROUND to 0.0, PokemonType.FLYING to 2.0, PokemonType.DRAGON to 0.5
        ),
        PokemonType.GRASS to mapOf(
            PokemonType.FIRE to 0.5, PokemonType.WATER to 2.0, PokemonType.GRASS to 0.5,
            PokemonType.POISON to 0.5, PokemonType.GROUND to 2.0, PokemonType.FLYING to 0.5,
            PokemonType.BUG to 0.5, PokemonType.ROCK to 2.0, PokemonType.DRAGON to 0.5,
            PokemonType.STEEL to 0.5
        ),
        PokemonType.ICE to mapOf(
            PokemonType.FIRE to 0.5, PokemonType.WATER to 0.5, PokemonType.GRASS to 2.0,
            PokemonType.ICE to 0.5, PokemonType.GROUND to 2.0, PokemonType.FLYING to 2.0,
            PokemonType.DRAGON to 2.0, PokemonType.STEEL to 0.5
        ),
        PokemonType.FIGHTING to mapOf(
            PokemonType.NORMAL to 2.0, PokemonType.ICE to 2.0, PokemonType.POISON to 0.5,
            PokemonType.FLYING to 0.5, PokemonType.PSYCHIC to 0.5, PokemonType.BUG to 0.5,
            PokemonType.ROCK to 2.0, PokemonType.GHOST to 0.0, PokemonType.DARK to 2.0,
            PokemonType.STEEL to 2.0, PokemonType.FAIRY to 0.5
        ),
        PokemonType.POISON to mapOf(
            PokemonType.GRASS to 2.0, PokemonType.POISON to 0.5, PokemonType.GROUND to 0.5,
            PokemonType.ROCK to 0.5, PokemonType.GHOST to 0.5, PokemonType.STEEL to 0.0,
            PokemonType.FAIRY to 2.0
        ),
        PokemonType.GROUND to mapOf(
            PokemonType.FIRE to 2.0, PokemonType.ELECTRIC to 2.0, PokemonType.GRASS to 0.5,
            PokemonType.POISON to 2.0, PokemonType.FLYING to 0.0, PokemonType.BUG to 0.5,
            PokemonType.ROCK to 2.0, PokemonType.STEEL to 2.0
        ),
        PokemonType.FLYING to mapOf(
            PokemonType.ELECTRIC to 0.5, PokemonType.GRASS to 2.0, PokemonType.FIGHTING to 2.0,
            PokemonType.BUG to 2.0, PokemonType.ROCK to 0.5, PokemonType.STEEL to 0.5
        ),
        PokemonType.PSYCHIC to mapOf(
            PokemonType.FIGHTING to 2.0, PokemonType.POISON to 2.0, PokemonType.PSYCHIC to 0.5,
            PokemonType.DARK to 0.0, PokemonType.STEEL to 0.5
        ),
        PokemonType.BUG to mapOf(
            PokemonType.FIRE to 0.5, PokemonType.GRASS to 2.0, PokemonType.FIGHTING to 0.5,
            PokemonType.POISON to 0.5, PokemonType.FLYING to 0.5, PokemonType.PSYCHIC to 2.0,
            PokemonType.GHOST to 0.5, PokemonType.DARK to 2.0, PokemonType.STEEL to 0.5,
            PokemonType.FAIRY to 0.5
        ),
        PokemonType.ROCK to mapOf(
            PokemonType.FIRE to 2.0, PokemonType.ICE to 2.0, PokemonType.FIGHTING to 0.5,
            PokemonType.GROUND to 0.5, PokemonType.FLYING to 2.0, PokemonType.BUG to 2.0,
            PokemonType.STEEL to 0.5
        ),
        PokemonType.GHOST to mapOf(
            PokemonType.NORMAL to 0.0, PokemonType.PSYCHIC to 2.0, PokemonType.GHOST to 2.0,
            PokemonType.DARK to 0.5
        ),
        PokemonType.DRAGON to mapOf(
            PokemonType.DRAGON to 2.0, PokemonType.STEEL to 0.5, PokemonType.FAIRY to 0.0
        ),
        PokemonType.DARK to mapOf(
            PokemonType.FIGHTING to 0.5, PokemonType.PSYCHIC to 2.0, PokemonType.GHOST to 2.0,
            PokemonType.DARK to 0.5, PokemonType.FAIRY to 0.5
        ),
        PokemonType.STEEL to mapOf(
            PokemonType.FIRE to 0.5, PokemonType.WATER to 0.5, PokemonType.ELECTRIC to 0.5,
            PokemonType.ICE to 2.0, PokemonType.ROCK to 2.0, PokemonType.STEEL to 0.5,
            PokemonType.FAIRY to 2.0
        ),
        PokemonType.FAIRY to mapOf(
            PokemonType.FIRE to 0.5, PokemonType.FIGHTING to 2.0, PokemonType.POISON to 0.5,
            PokemonType.DRAGON to 2.0, PokemonType.DARK to 2.0, PokemonType.STEEL to 0.5
        )
    )

    fun rawTypeEffectiveness(attacking: PokemonType, defendingTypes: List<PokemonType>): Double {
        var mult = 1.0
        val chart = TYPE_CHART[attacking] ?: emptyMap()
        defendingTypes.distinct().forEach { defType ->
            mult *= chart[defType] ?: 1.0
        }
        return mult
    }

    /**
     * Evaluates defensive multiplier for a TeamMember including Tera/Mega typing,
     * defensive abilities (Levitate, Flash Fire, Water Absorb, Thick Fat, Earth Eater,
     * Well-Baked Body, Purifying Salt, Dry Skin, Sap Sipper, etc.) and key items (Air Balloon).
     */
    fun defensiveMultiplierFor(
        member: TeamMember,
        attacking: PokemonType
    ): Pair<Double, String?> {
        var mult = rawTypeEffectiveness(attacking, member.activeTypes)
        var note: String? = null

        val abilityKey = PokemonDatabase.normalizeKey(member.activeAbility)
        val itemSlug = SpriteResolver.normalizeItemSlug(member.item)

        // Held item: Air Balloon grants Ground immunity
        if (attacking == PokemonType.GROUND && itemSlug == "air-balloon") {
            return 0.0 to "Ballon"
        }

        // Ability-based immunities & reductions
        when (abilityKey) {
            "levitate", "levitation" -> if (attacking == PokemonType.GROUND) {
                return 0.0 to "Lévitation"
            }
            "eartheater", "absorbeeterre", "absorbeterre" -> if (attacking == PokemonType.GROUND) {
                return 0.0 to "Absorbe-Terre"
            }
            "flashfire", "torche" -> if (attacking == PokemonType.FIRE) {
                return 0.0 to "Torche"
            }
            "wellbakedbody", "biencuit" -> if (attacking == PokemonType.FIRE) {
                return 0.0 to "Bien Cuit"
            }
            "waterabsorb", "absorbeau" -> if (attacking == PokemonType.WATER) {
                return 0.0 to "Absorb-Eau"
            }
            "stormdrain", "lavabo" -> if (attacking == PokemonType.WATER) {
                return 0.0 to "Lavabo"
            }
            "dryskin", "peauseche" -> when (attacking) {
                PokemonType.WATER -> return 0.0 to "Peau Sèche"
                PokemonType.FIRE -> {
                    mult *= 1.25
                    note = "Peau Sèche"
                }
                else -> Unit
            }
            "voltabsorb", "absorbvolt" -> if (attacking == PokemonType.ELECTRIC) {
                return 0.0 to "Absorb-Volt"
            }
            "lightningrod", "paratonnerre" -> if (attacking == PokemonType.ELECTRIC) {
                return 0.0 to "Paratonnerre"
            }
            "motordrive", "motorise" -> if (attacking == PokemonType.ELECTRIC) {
                return 0.0 to "Motorisé"
            }
            "sapsipper", "herbivore" -> if (attacking == PokemonType.GRASS) {
                return 0.0 to "Herbivore"
            }
            "thickfat", "isograisse" -> if (attacking == PokemonType.FIRE || attacking == PokemonType.ICE) {
                mult *= 0.5
                note = "Isograisse"
            }
            "purifyingsalt", "selpurificateur" -> if (attacking == PokemonType.GHOST) {
                mult *= 0.5
                note = "Sel Purif."
            }
            "heatproof", "ignifuge" -> if (attacking == PokemonType.FIRE) {
                mult *= 0.5
                note = "Ignifugé"
            }
            "waterbubble", "aquabulle" -> if (attacking == PokemonType.FIRE) {
                mult *= 0.5
                note = "Aquabulle"
            }
            "fluffy", "bouledepoils" -> if (attacking == PokemonType.FIRE) {
                mult *= 2.0
                note = "Boule de Poils"
            }
            "deltastream", "souffledelta" -> if (
                PokemonType.FLYING in member.activeTypes &&
                (attacking == PokemonType.ELECTRIC || attacking == PokemonType.ICE || attacking == PokemonType.ROCK)
            ) {
                mult /= 2.0
                note = "Souffle Delta"
            }
            "goodasgold", "corpsenor" -> Unit // Highlighted as status-immunity tag in UI
            "bulletproof", "pareballes" -> Unit // Highlighted as ballistic-immunity tag in UI
        }

        return mult to note
    }

    fun analyzeTeam(members: List<TeamMember>, context:BattleContext?=null): AffinityReport {
        val rows = PokemonType.entries.map { atkType ->
            val mults = mutableListOf<Double>()
            val notes = mutableListOf<String?>()
            var weak = 0
            var quadWeak = 0
            var resist = 0
            var immune = 0

            members.forEach { m ->
                val (mult, note) = defensiveMultiplierFor(m, atkType)
                mults.add(mult)
                notes.add(note)
                when {
                    mult == 0.0 -> immune++
                    mult < 1.0 -> resist++
                    mult >= 4.0 -> {
                        weak++
                        quadWeak++
                    }
                    mult > 1.0 -> weak++
                }
            }

            val isCritical = (weak >= 3 && (resist + immune) == 0) ||
                (weak >= 4 && (resist + immune) <= 1) ||
                (quadWeak >= 2 && (resist + immune) == 0)

            TypeRowSummary(
                attackingType = atkType,
                multipliersBySlot = mults,
                notesBySlot = notes,
                weakCount = weak,
                quadWeakCount = quadWeak,
                resistCount = resist,
                immuneCount = immune,
                isCriticalWeakness = isCritical
            )
        }

        val criticals = rows.filter { it.isCriticalWeakness }
        val offensive = analyzeOffensiveCoverage(members,context)

        // Compute deterministic Defense Score (0..100)
        val defenseScore = if (members.isEmpty()) 0 else {
            val coveredResistTypes = rows.count { it.resistCount + it.immuneCount >= 1 }
            val wellCoveredTypes = rows.count { it.resistCount + it.immuneCount >= 2 }
            val unresistedWeakRows = rows.count { it.weakCount >= 2 && (it.resistCount + it.immuneCount) == 0 }
            val quadTotal = rows.sumOf { it.quadWeakCount }
            val raw = 46 +
                (coveredResistTypes * 2.1) +
                (wellCoveredTypes * 1.1) -
                (criticals.size * 12.0) -
                (unresistedWeakRows * 5.0) -
                (quadTotal * 2.5)
            raw.toInt().coerceIn(10, 100)
        }

        return AffinityReport(
            rows = rows,
            criticalWeaknesses = criticals,
            offensive = offensive,
            defenseScore = defenseScore
        )
    }

    private val KEY_META_DUAL_TYPES: List<Pair<String, List<PokemonType>>> = listOf(
        "Acier / Fée (Zacian, Mysdibule)" to listOf(PokemonType.STEEL, PokemonType.FAIRY),
        "Eau / Sol (Tritosor, Laggron)" to listOf(PokemonType.WATER, PokemonType.GROUND),
        "Acier / Vol (Corvaillus)" to listOf(PokemonType.STEEL, PokemonType.FLYING),
        "Acier / Dragon (Pondralugon)" to listOf(PokemonType.STEEL, PokemonType.DRAGON),
        "Acier / Spectre (Gromago)" to listOf(PokemonType.STEEL, PokemonType.GHOST),
        "Feu / Ténèbres (Félinferno, Yuyu)" to listOf(PokemonType.FIRE, PokemonType.DARK),
        "Spectre / Fée (Flotte-Mèche)" to listOf(PokemonType.GHOST, PokemonType.FAIRY),
        "Électrik / Dragon (Miraidon, Ire-Foudre)" to listOf(PokemonType.ELECTRIC, PokemonType.DRAGON),
        "Plante / Eau (Ogerpon-Puits)" to listOf(PokemonType.GRASS, PokemonType.WATER),
        "Psy / Glace (Sylveroy-Froid)" to listOf(PokemonType.PSYCHIC, PokemonType.ICE)
    )

    private fun analyzeOffensiveCoverage(members: List<TeamMember>,context:BattleContext?): OffensiveCoverageReport {
        if (members.isEmpty()) {
            return OffensiveCoverageReport(
                superEffectiveCounts = PokemonType.entries.associateWith { 0 },
                uncoveredSingleTypes = PokemonType.entries.toList(),
                dualTypeWalls = emptyList(),
                physicalCount = 0,
                specialCount = 0,
                statusCount = 0,
                stabMoveCount = 0,
                coverageScore = 0
            )
        }

        val seCounts = PokemonType.entries.associateWith { 0 }.toMutableMap()
        var phys = 0
        var spec = 0
        var status = 0
        var stab = 0

        data class EquippedAttack(val user: TeamMember, val move: MoveData, val effectiveType: PokemonType)
        val attacks = mutableListOf<EquippedAttack>()

        members.forEach { member ->
            member.moves.take(4).forEach moveLoop@{ moveName ->
                val move = (context?.let { com.example.data.Catalog.move(moveName,it.rules) } ?: PokemonDatabase.findMove(moveName)) ?: return@moveLoop
                when (move.category) {
                    MoveCategory.PHYSICAL -> phys++
                    MoveCategory.SPECIAL -> spec++
                    MoveCategory.STATUS -> status++
                }
                if (move.category != MoveCategory.STATUS && move.power > 0) {
                    val effType = if (context!=null && move.id=="weather-ball") DamageEngine.type(member,move,context) else if (move.id == "tera-blast" && member.simulateTera) {
                        member.teraType
                    } else if (PokemonDatabase.normalizeKey(member.activeAbility) == "aerilate" && move.type == PokemonType.NORMAL) {
                        PokemonType.FLYING
                    } else if (PokemonDatabase.normalizeKey(member.activeAbility) == "pixilate" && move.type == PokemonType.NORMAL) {
                        PokemonType.FAIRY
                    } else {
                        move.type
                    }
                    if (effType in member.activeTypes) stab++
                    attacks.add(EquippedAttack(member, move, effType))
                }
            }
        }

        // Count how many distinct team members can hit each single type super effectively
        PokemonType.entries.forEach { defType ->
            val hittingMembers = attacks
                .filter { atk ->
                    val mult = if (atk.move.id == "freeze-dry" && defType == PokemonType.WATER) 2.0
                    else rawTypeEffectiveness(atk.effectiveType, listOf(defType))
                    mult >= 2.0
                }
                .map { it.user.uid }
                .distinct()
                .size
            seCounts[defType] = hittingMembers
        }

        val uncovered = PokemonType.entries.filter { (seCounts[it] ?: 0) == 0 }

        val dualChecks = KEY_META_DUAL_TYPES.map { (label, defTypes) ->
            var bestMult = 0.0
            var bestMove: String? = null
            var bestUser: String? = null
            attacks.forEach { atk ->
                var mult = rawTypeEffectiveness(atk.effectiveType, defTypes)
                if (atk.move.id == "freeze-dry" && PokemonType.WATER in defTypes) {
                    mult = rawTypeEffectiveness(PokemonType.ICE, defTypes.filter { it != PokemonType.WATER }) * 2.0
                }
                if (mult > bestMult) {
                    bestMult = mult
                    bestMove = atk.move.nameFr
                    bestUser = atk.user.species.nameFr
                }
            }
            DualTypeCoverageCheck(
                labelFr = label,
                types = defTypes,
                bestMultiplier = bestMult,
                bestMoveFr = bestMove,
                bestUserFr = bestUser
            )
        }

        val walls = dualChecks.filter { it.bestMultiplier <= 1.0 }

        // Deterministic Offensive Score (0..100)
        val coveredSingle = PokemonType.entries.size - uncovered.size
        // Equal weight to the observed single and dual type coverage rates.
        val score = (50*coveredSingle/PokemonType.entries.size +
            50*(dualChecks.size-walls.size)/dualChecks.size.coerceAtLeast(1))

        return OffensiveCoverageReport(
            superEffectiveCounts = seCounts,
            uncoveredSingleTypes = uncovered,
            dualTypeWalls = dualChecks,
            physicalCount = phys,
            specialCount = spec,
            statusCount = status,
            stabMoveCount = stab,
            coverageScore = score
        )
    }
}
