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
     * Exact official Pokémon stat calculation for Speed (Lv. 50 or Lv. 100).
     */
    fun calculateRawSpeed(
        baseSpe: Int,
        iv: Int,
        ev: Int,
        level: Int,
        nature: Nature
    ): Int {
        val core=(2*baseSpe+iv+ev/4)*level/100+5
        return core*(if(nature.plus==StatKey.SPE)110 else if(nature.minus==StatKey.SPE)90 else 100)/100
    }

    fun calculateEffectiveSpeed(member: TeamMember, formatLevel: Int, tailwindActive: Boolean,
        weather: WeatherCondition): Pair<Int,List<String>> = TurnOrder.speed(member,
        BattleContext(com.example.data.RegulationsCatalog.VGC_REG_I.copy(defaultLevel=formatLevel),weather,player=Side(wind=tailwindActive)))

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
        tailwindActive: Boolean,
        trickRoomActive: Boolean,
        weather: WeatherCondition,
        context:BattleContext=BattleContext(regulation,weather,trick=trickRoomActive,player=Side(wind=tailwindActive))
    ): SpeedReport {

        val rolesMap = mutableMapOf<String, List<TeamRole>>()
        val teamEntries = members.map { member ->
            val raw=Stats.raw(member,regulation).spe
            val (eff,tags)=TurnOrder.speed(member,context)
            val roles = detectRoles(member)
            rolesMap[member.uid] = roles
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
                subtitleFr = if(regulation.champions) "${member.points.spe} points · ${member.nature.nameFr}" else "${member.evs.spe} EVs • ${member.nature.nameFr}"
            )
        }

        // Format-legal benchmark references
        val benchmarkSlugs = listOf(
            Triple("calyrex-shadow", "Timide 252", Nature.TIMID),
            Triple("zacian-crowned", "Jovial 252", Nature.JOLLY),
            Triple("dragapult", "Jovial 252", Nature.JOLLY),
            Triple("miraidon", "Timide 252", Nature.TIMID),
            Triple("flutter-mane", "Timide 252", Nature.TIMID),
            Triple("chien-pao", "Jovial 252", Nature.JOLLY),
            Triple("sneasler", "Jovial 252", Nature.JOLLY),
            Triple("whimsicott", "Timide 252", Nature.TIMID),
            Triple("tornadus", "Timide 252", Nature.TIMID),
            Triple("ogerpon-wellspring", "Jovial 252", Nature.JOLLY),
            Triple("landorus", "Timide 252", Nature.TIMID),
            Triple("urshifu-rapid-strike", "Jovial 252", Nature.JOLLY),
            Triple("kyogre", "Modeste 252", Nature.MODEST),
            Triple("archaludon", "Modeste 100", Nature.MODEST),
            Triple("incineroar", "Prudent 4", Nature.CAREFUL),
            Triple("calyrex-ice", "Brave 0 IV", Nature.BRAVE),
            Triple("amoonguss", "Relax 0 IV", Nature.RELAXED),
            Triple("torkoal", "Discret 0 IV", Nature.QUIET)
        )

        val benchmarkEntries = benchmarkSlugs.mapNotNull { (slug, label, nature) ->
            val sp = PokemonDatabase.findBySlug(slug) ?: return@mapNotNull null
            if (!RegulationEngine.evaluateSpecies(sp, regulation).isPlayable) return@mapNotNull null
            val isMinSpeed = label.contains("0 IV")
            val ev = if (isMinSpeed) 0 else if (label.contains("100")) 100 else if (label.contains("4")) 4 else 252
            val iv = if (isMinSpeed) 0 else 31
            val ref=TeamMember(species=sp,nature=nature,ivs=StatSpread.PERFECT_IVS.copy(spe=iv),
                evs=StatSpread(spe=ev),points=StatSpread(spe=(ev+4)/8))
            val spd=Stats.raw(ref,regulation).spe
            SpeedTierEntry(
                id = "bench_$slug",
                nameFr = sp.nameFr,
                pokemonId = sp.id,
                isUserTeam = false,
                baseSpeed = sp.baseStats.spe,
                rawSpeed = spd,
                effectiveSpeed = TurnOrder.speed(ref,context.reversed()).first,
                modifierTags = listOf("Repère ${regulation.shortName}"),
                types = sp.types,
                subtitleFr = if(regulation.champions) nature.nameFr+" · "+ref.points.spe+" points" else label
            )
        }

        val allEntries = (teamEntries + benchmarkEntries).let { combined ->
            if (trickRoomActive) combined.sortedBy { it.effectiveSpeed }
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
}
