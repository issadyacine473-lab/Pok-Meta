package com.example.engine

import com.example.data.PokemonDatabase
import com.example.data.RegulationRuleset
import com.example.model.*
import com.example.utils.SpriteResolver
import kotlin.math.floor

enum class TeamRole(val labelFr: String) {
    SWEEPER("Sweeper"),
    WALLBREAKER("Wallbreaker"),
    PIVOT("Pivot"),
    SPEED_CONTROL("Speed Control"),
    HAZARD_CONTROL("Hazard Control"),
    WALL_SUPPORT("Wall / Support")
}

data class SpeedTierEntry(
    val id: String,
    val nameFr: String,
    val pokemonId: Int,
    val isUserTeam: Boolean,
    val baseSpeed: Int,
    val rawSpeed: Int,
    val effectiveSpeed: Int,
    val modifierTags: List<String>,
    val types: List<PokemonType>,
    val roles: List<TeamRole> = emptyList(),
    val subtitleFr: String = ""
)

data class SpeedReport(
    val entries: List<SpeedTierEntry>,
    val rolesByMemberUid: Map<String, List<TeamRole>>,
    val teamRolesCovered: Set<TeamRole>,
    val fastestTeamSpeed: Int,
    val slowestTeamSpeed: Int,
    val hasTailwind: Boolean,
    val hasTrickRoom: Boolean
)

object SpeedEngine {

    /**
     * Exact official Pokémon stat calculation for Speed (EV/IV or Pokémon Champions SP).
     */
    fun calculateRawSpeed(
        baseSpe: Int,
        iv: Int,
        ev: Int,
        level: Int,
        nature: Nature,
        useStatPoints: Boolean = false,
        sp: Int = 0
    ): Int = StatCalculationEngine.calculateOtherStat(
        base = baseSpe,
        iv = iv,
        ev = ev,
        level = level,
        nature = nature,
        statKey = StatKey.SPE,
        useStatPoints = useStatPoints,
        sp = sp
    )

    fun calculateEffectiveSpeed(
        member: TeamMember,
        context: BattleContext,
        isUserSide: Boolean = true
    ): Pair<Int, List<String>> {
        val calcStats = StatCalculationEngine.calculateMemberStats(
            member = member,
            level = context.level,
            useStatPoints = context.useStatPoints
        )
        val raw = calcStats.spe
        var mult = 1.0
        val tags = mutableListOf<String>()
        val itemSlug = SpriteResolver.normalizeItemSlug(member.item)
        val abilityKey = PokemonDatabase.normalizeKey(member.activeAbility)

        // Speed stat stage (-6..+6)
        val stage = if (isUserSide) context.userSpeedStage else context.opponentSpeedStage
        if (stage != 0) {
            mult *= StatCalculationEngine.stageMultiplier(stage)
            tags.add(if (stage > 0) "Vit +$stage" else "Vit $stage")
        }

        if (itemSlug == "choice-scarf") {
            mult *= 1.5
            tags.add("Mouchoir ×1.5")
        } else if (itemSlug == "iron-ball") {
            mult *= 0.5
            tags.add("Balle Fer ×0.5")
        }

        // Exact Protosynthesis / Quark Drive highest-stat Speed boost (official tie-break)
        val paradoxBoost = StatCalculationEngine.activeParadoxBoost(member, calcStats, context)
        if (paradoxBoost == StatKey.SPE) {
            mult *= 1.5
            tags.add("Paradoxe Vit ×1.5")
        }

        // Weather speed abilities
        when {
            context.weather == WeatherCondition.RAIN && abilityKey in setOf("swiftswim", "glissade") -> {
                mult *= 2.0; tags.add("Glissade ×2")
            }
            context.weather == WeatherCondition.SUN && abilityKey in setOf("chlorophyll", "chlorophylle") -> {
                mult *= 2.0; tags.add("Chlorophylle ×2")
            }
            context.weather == WeatherCondition.SAND && abilityKey in setOf("sandrush", "baignesable") -> {
                mult *= 2.0; tags.add("Baigne Sable ×2")
            }
            context.weather == WeatherCondition.SNOW && abilityKey in setOf("slushrush", "chasseneige") -> {
                mult *= 2.0; tags.add("Chasse-Neige ×2")
            }
        }

        // Unburden with terrain-matching seed
        if (abilityKey in setOf("unburden", "delestage")) {
            val seedTriggered = (itemSlug == "electric-seed" && context.terrain == TerrainCondition.ELECTRIC) ||
                (itemSlug == "psychic-seed" && context.terrain == TerrainCondition.PSYCHIC) ||
                (itemSlug == "grassy-seed" && context.terrain == TerrainCondition.GRASSY)
            if (seedTriggered) {
                mult *= 2.0
                tags.add("Délestage ×2")
            }
        }

        // Tailwind per side
        val sideTailwind = if (isUserSide) context.userTailwind else context.opponentTailwind
        if (sideTailwind) {
            mult *= 2.0
            tags.add("Vent Arrière ×2")
        }

        // Paralysis (halves speed in Gen 7+)
        val status = if (isUserSide) context.userStatus else context.opponentStatus
        if (status == StatusCondition.PARALYSIS && abilityKey != "quickfeet") {
            mult *= 0.5
            tags.add("Paralysie ×0.5")
        }

        return floor(raw * mult).toInt().coerceAtLeast(1) to tags
    }

    /**
     * Backward-compatible overload.
     */
    fun calculateEffectiveSpeed(
        member: TeamMember,
        formatLevel: Int,
        tailwindActive: Boolean,
        weather: WeatherCondition
    ): Pair<Int, List<String>> = calculateEffectiveSpeed(
        member = member,
        context = BattleContext(
            level = formatLevel,
            userTailwind = tailwindActive,
            weather = weather
        ),
        isUserSide = true
    )

    fun detectRoles(member: TeamMember): List<TeamRole> {
        val moves = member.moves.mapNotNull { PokemonDatabase.findMove(it) }
        val stats = member.activeBaseStats
        val roles = mutableListOf<TeamRole>()

        val hasPivot = moves.any { it.isPivot }
        val hasSpeedCtrl = moves.any { it.isSpeedControl }
        val hasHazardCtrl = moves.any { it.isHazardControl || it.isHazard }
        val hasSupportMoves = moves.count { it.category == MoveCategory.STATUS } >= 2
        val maxOffense = maxOf(stats.atk, stats.spa)
        val bulkScore = stats.hp + stats.def + stats.spd

        if (hasSpeedCtrl) roles.add(TeamRole.SPEED_CONTROL)
        if (hasPivot) roles.add(TeamRole.PIVOT)
        if (hasHazardCtrl) roles.add(TeamRole.HAZARD_CONTROL)

        if (stats.spe >= 100 && maxOffense >= 110) {
            roles.add(TeamRole.SWEEPER)
        } else if (maxOffense >= 120) {
            roles.add(TeamRole.WALLBREAKER)
        }

        if (hasSupportMoves || bulkScore >= 285 || PokemonDatabase.normalizeKey(member.activeAbility) in setOf("intimidate", "regenerator", "friendguard", "prankster")) {
            roles.add(TeamRole.WALL_SUPPORT)
        }

        if (roles.isEmpty()) {
            roles.add(if (maxOffense >= 100) TeamRole.WALLBREAKER else TeamRole.WALL_SUPPORT)
        }
        return roles.distinct().take(2)
    }

    fun analyzeSpeedTiers(
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        context: BattleContext
    ): SpeedReport {
        val rolesMap = mutableMapOf<String, List<TeamRole>>()
        val teamEntries = members.map { member ->
            val raw = StatCalculationEngine.calculateMemberStats(
                member = member,
                level = context.level,
                useStatPoints = context.useStatPoints
            ).spe
            val (eff, tags) = calculateEffectiveSpeed(member, context, isUserSide = true)
            val roles = detectRoles(member)
            rolesMap[member.uid] = roles
            val investLabel = if (context.useStatPoints) {
                "${member.effectiveSpSpread.spe} SP"
            } else {
                "${member.evs.spe} EVs"
            }
            SpeedTierEntry(
                id = "team_${member.uid}",
                nameFr = member.species.nameFr,
                pokemonId = member.activeSpriteId,
                isUserTeam = true,
                baseSpeed = member.activeBaseStats.spe,
                rawSpeed = raw,
                effectiveSpeed = eff,
                modifierTags = tags,
                types = member.activeTypes,
                roles = roles,
                subtitleFr = "$investLabel • ${member.nature.nameFr}"
            )
        }

        // Format-legal benchmark references (including Pokémon Champions M-D Megas & Sub-Legendaries)
        val benchmarkSlugs = listOf(
            Triple("calyrex-shadow", "Timide Max", Nature.TIMID),
            Triple("zacian-crowned", "Jovial Max", Nature.JOLLY),
            Triple("dragapult", "Jovial Max", Nature.JOLLY),
            Triple("miraidon", "Timide Max", Nature.TIMID),
            Triple("flutter-mane", "Timide Max", Nature.TIMID),
            Triple("chien-pao", "Jovial Max", Nature.JOLLY),
            Triple("sneasler", "Jovial Max", Nature.JOLLY),
            Triple("salamence-mega", "Jovial Max", Nature.JOLLY),
            Triple("whimsicott", "Timide Max", Nature.TIMID),
            Triple("tornadus", "Timide Max", Nature.TIMID),
            Triple("latias", "Timide Max", Nature.TIMID),
            Triple("latios", "Timide Max", Nature.TIMID),
            Triple("metagross-mega", "Jovial Max", Nature.JOLLY),
            Triple("ogerpon-wellspring", "Jovial Max", Nature.JOLLY),
            Triple("landorus", "Timide Max", Nature.TIMID),
            Triple("charizard-mega-y", "Timide Max", Nature.TIMID),
            Triple("urshifu-rapid-strike", "Jovial Max", Nature.JOLLY),
            Triple("kyogre", "Modeste Max", Nature.MODEST),
            Triple("heatran", "Modeste 0", Nature.MODEST),
            Triple("archaludon", "Modeste 100", Nature.MODEST),
            Triple("primarina", "Modeste 0", Nature.MODEST),
            Triple("incineroar", "Prudent 4", Nature.CAREFUL),
            Triple("calyrex-ice", "Brave 0 IV", Nature.BRAVE),
            Triple("amoonguss", "Relax 0 IV", Nature.RELAXED),
            Triple("torkoal", "Discret 0 IV", Nature.QUIET)
        )

        val benchmarkEntries = benchmarkSlugs.mapNotNull { (slug, label, nature) ->
            val sp = PokemonDatabase.findBySlug(slug) ?: return@mapNotNull null
            if (!RegulationEngine.isSpeciesPlayable(sp, regulation)) return@mapNotNull null
            val isMinSpeed = label.contains("0 IV")
            val ev = when {
                isMinSpeed || label.endsWith(" 0") -> 0
                label.contains("100") -> 100
                label.contains("4") -> 4
                else -> 252
            }
            val spPts = when {
                isMinSpeed || label.endsWith(" 0") -> 0
                label.contains("100") -> 13
                label.contains("4") -> 1
                else -> 32
            }
            val iv = if (isMinSpeed && !context.useStatPoints) 0 else 31
            val rawSpd = calculateRawSpeed(
                baseSpe = sp.baseStats.spe,
                iv = iv,
                ev = ev,
                level = context.level,
                nature = nature,
                useStatPoints = context.useStatPoints,
                sp = spPts
            )
            val effSpd = if (context.opponentTailwind) rawSpd * 2 else rawSpd
            val tags = buildList {
                add("Repère ${regulation.shortName}")
                if (context.opponentTailwind) add("Vent Arrière adv. ×2")
            }
            SpeedTierEntry(
                id = "bench_$slug",
                nameFr = sp.nameFr,
                pokemonId = sp.id,
                isUserTeam = false,
                baseSpeed = sp.baseStats.spe,
                rawSpeed = rawSpd,
                effectiveSpeed = effSpd,
                modifierTags = tags,
                types = sp.types,
                subtitleFr = if (context.useStatPoints) "$spPts SP • ${nature.nameFr}" else label
            )
        }

        val allEntries = (teamEntries + benchmarkEntries).let { combined ->
            if (context.trickRoomActive) combined.sortedBy { it.effectiveSpeed }
            else combined.sortedByDescending { it.effectiveSpeed }
        }

        val hasTailwind = members.any { m -> m.moves.any { PokemonDatabase.findMove(it)?.id == "tailwind" } }
        val hasTrickRoom = members.any { m -> m.moves.any { PokemonDatabase.findMove(it)?.id == "trick-room" } }

        return SpeedReport(
            entries = allEntries,
            rolesByMemberUid = rolesMap,
            teamRolesCovered = rolesMap.values.flatten().toSet(),
            fastestTeamSpeed = teamEntries.maxOfOrNull { it.effectiveSpeed } ?: 0,
            slowestTeamSpeed = teamEntries.minOfOrNull { it.effectiveSpeed } ?: 0,
            hasTailwind = hasTailwind,
            hasTrickRoom = hasTrickRoom
        )
    }

    /**
     * Fast team-only role & speed control summary used during replacement simulations
     * (skips building the 25 UI benchmark SpeedTierEntry cards).
     */
    fun analyzeTeamRolesReport(members: List<TeamMember>): SpeedReport {
        val rolesMap = HashMap<String, List<TeamRole>>(members.size)
        val covered = HashSet<TeamRole>(8)
        var hasTailwind = false
        var hasTrickRoom = false
        for (member in members) {
            val roles = detectRoles(member)
            rolesMap[member.uid] = roles
            covered.addAll(roles)
            if (!hasTailwind || !hasTrickRoom) {
                for (mv in member.moves) {
                    val id = PokemonDatabase.findMove(mv)?.id
                    if (id == "tailwind") hasTailwind = true
                    else if (id == "trick-room") hasTrickRoom = true
                }
            }
        }
        return SpeedReport(
            entries = emptyList(),
            rolesByMemberUid = rolesMap,
            teamRolesCovered = covered,
            fastestTeamSpeed = 0,
            slowestTeamSpeed = 0,
            hasTailwind = hasTailwind,
            hasTrickRoom = hasTrickRoom
        )
    }

    fun analyzeSpeedTiers(
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        tailwindActive: Boolean,
        trickRoomActive: Boolean,
        weather: WeatherCondition
    ): SpeedReport = analyzeSpeedTiers(
        members = members,
        regulation = regulation,
        context = BattleContext.fromRegulation(
            regulation = regulation,
            userTailwind = tailwindActive,
            trickRoomActive = trickRoomActive,
            weather = weather
        )
    )
}
