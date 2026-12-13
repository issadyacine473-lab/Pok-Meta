package com.example.engine

import com.example.data.*
import com.example.model.*
import com.example.utils.SpriteResolver
import org.json.JSONArray
import org.json.JSONObject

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
    val justificationFr: String
)

data class ArchetypeMatchup(
    val archetype: MetaArchetype,
    val score: Int, // 0..100 favorability
    val verdictFr: String,
    val detailFr: String
)

data class TeamScores(
    val defense: Int,
    val offense: Int,
    val synergy: Int,
    val metaIndex: Int,
    val antiMetaIndex: Int,
    val overall: Int
)

data class MicroAdjustment(
    val memberUid: String,
    val memberNameFr: String,
    val kind: AdjustmentKind,
    val titleFr: String,
    val rationaleFr: String,
    val newValue: String,
    val replaceMoveIndex: Int = 3, val conditions:BattleContext?=null
)

enum class AdjustmentKind(val labelFr: String) {
    TERA_TYPE("Téra-Type"),
    MOVE("Coverage"),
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
    val criticalThreatsAfter: Int
)

data class FullCompetitiveAnalysis(
    val context: BattleContext,
    val regulation: RegulationRuleset,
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
    fun explain(members:List<TeamMember>):String = buildString {
        if(members.isEmpty())return@buildString
        fun list(title:String, f:(MoveData)->Boolean) {
            val names=members.filter { m -> m.moves.any { x -> Catalog.move(x,regulation)?.let(f)==true } }.map { it.species.nameFr }
            appendLine(title+" · "+names.joinToString().ifEmpty { "aucun" })
        }
        appendLine("Défense : "+affinity.rows.count { it.resistCount+it.immuneCount>0 }+"/18 types résistés ou immunisés. Couverture : "+(18-affinity.offensive.uncoveredSingleTypes.size)+"/18.")
        appendLine("Types à mieux couvrir : "+affinity.offensive.uncoveredSingleTypes.joinToString { it.nameFr }.ifEmpty { "aucun" })
        appendLine("Rôles : "+speed.teamRolesCovered.size+"/6. Jeu physique / spécial : "+affinity.offensive.physicalCount+" / "+affinity.offensive.specialCount)
        list("Priorité offensive"){it.priority>0 && it.category!=MoveCategory.STATUS}
        list("Soins"){it.isRecovery}; list("Placement"){it.isSetup};list("Contrôle de vitesse"){it.isSpeedControl}
        if(regulation.isDoubles){
            list("Redirection"){it.id in setOf("follow-me","rage-powder")}
            list("Bluff"){it.id=="fake-out"}; list("Protection"){it.isProtect};list("Zone"){it.target.startsWith("allAdjacent")}
            for(a in members) for(b in members) if(a.uid!=b.uid) {
                for(x in a.moves.mapNotNull { Catalog.move(it,regulation) }.filter { it.target=="allAdjacent" && it.category!=MoveCategory.STATUS }) {
                    val result=AffinityEngine.defensiveMultiplierFor(b,DamageEngine.type(a,x,context)).first
                    appendLine(a.species.nameFr+" + "+b.species.nameFr+" · "+x.nameFr+if(result>0)" touche aussi l’allié" else " sans toucher l’allié")
                }
            }
        } else {
            list("Pièges"){it.isHazard};list("Retrait des pièges"){it.isHazardControl};list("Pivot"){it.isPivot}
        }
        if(threats.isEmpty())appendLine("Indices de méta non évalués (axes à zéro).")
        appendLine(validation.summaryFr)
    }
    fun toDeterministicJsonReport(members: List<TeamMember>): String {
        val root = JSONObject()
        root.put("conditions",context.toString())
        root.put("synthese",explain(members))
        root.put("catalogue",Catalog.VERSION)
        root.put("source",UsageStore.read(regulation.id)?.summary() ?: "Aucune statistique d’usage. Exemples uniquement.")
        root.put("regulation", JSONObject().apply {
            put("name", regulation.nameFr)
            put("isDoubles", regulation.isDoubles)
            put("level", regulation.defaultLevel)
            put("maxRestricted", regulation.maxRestricted)
            put("itemClause", regulation.itemClause)
            put("allowMega", regulation.allowMega)
            put("allowTera", regulation.allowTera)
            put("isCompliant", validation.isCompliant)
            put("complianceIssues", JSONArray(validation.issues.map { it.messageFr }))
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
            JSONObject().apply {
                put("name", "${m.species.nameFr} (${m.species.nameEn})")
                put("types", JSONArray(m.activeTypes.map { it.nameFr }))
                put("stats",JSONArray(Stats.raw(m,regulation).values()))
                put("EV",JSONArray(m.evs.values())); put("IV",JSONArray(m.ivs.values()))
                put("points",JSONArray(m.points.values()))
                put("locked",m.locked); put("lockMoves",m.lockMoves); put("lockItem",m.lockItem)
                put("movesAvailable",JSONArray(PokemonDatabase.MOVES.filter { Catalog.learnable(m.species,it.nameEn,regulation)==true }.map { it.nameEn }))
                put("item", m.item)
                put("ability", m.activeAbility)
                put("teraType", m.teraType.nameFr)
                put("nature", m.nature.nameFr)
                put("moves", JSONArray(m.moves))
                put("roles", JSONArray((speed.rolesByMemberUid[m.uid] ?: emptyList()).map { it.labelFr }))
            }
        }))
        root.put("criticalWeaknesses", JSONArray(affinity.criticalWeaknesses.map {
            "${it.attackingType.nameFr} (${it.weakCount} faibles, ${it.resistCount + it.immuneCount} résistances)"
        }))
        root.put("uncoveredOffensiveTypes", JSONArray(affinity.offensive.uncoveredSingleTypes.map { it.nameFr }))
        root.put("physicalSpecialSplit", "${affinity.offensive.physicalCount} PHY / ${affinity.offensive.specialCount} SPÉ / ${affinity.offensive.statusCount} STA")
        root.put("topCriticalThreats", JSONArray(threats.take(5).map { t ->
            JSONObject().apply {
                put("pokemon", t.species.nameFr)
                put("severity", t.severity.labelFr)

                put("archetype", t.entry.archetype.labelFr)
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

    fun runFullAnalysis(
        members: List<TeamMember>,
        regulation: RegulationRuleset,
        tailwindActive: Boolean = false,
        trickRoomActive: Boolean = false,
        weather: WeatherCondition = WeatherCondition.NONE,
        opponentWind:Boolean=false, terrain:Terrain=Terrain.NONE, recommendations:Boolean=true,
        reserve:List<TeamMember> = emptyList()
    ): FullCompetitiveAnalysis {
        val context=BattleContext(regulation,weather,terrain,trickRoomActive,Side(wind=tailwindActive),Side(wind=opponentWind))
        val validation = RegulationEngine.validateTeam(members, regulation)
        val affinity = AffinityEngine.analyzeTeam(members,context)
        val speed = SpeedEngine.analyzeSpeedTiers(members, regulation, tailwindActive, trickRoomActive, weather,context)

        val legalMeta = if(members.isEmpty()) emptyList() else MetaDataset.legalThreatsFor(regulation)
        val threats = evaluateThreats(members,legalMeta,context)
        val archetypeMatchups = computeArchetypeMatchups(threats, speed, affinity)
        val scores = computeScores(members, validation, affinity, speed, threats, legalMeta)

        // Weakest link + actionable recommendations
        val (weakUid, weakName, weakReason) = identifyWeakestLink(members, affinity, threats, validation)
        val microAdjustments = if (recommendations) verifiedChanges(members,context,scores,affinity,threats) else emptyList()
        val replaceable=members.filterNot { it.locked || it.lockItem || it.lockMoves }
        val target=replaceable.firstOrNull { it.uid==weakUid } ?: replaceable.firstOrNull()
        val (metaReps, antiMetaReps) = if (recommendations && target!=null) {
            computeReplacements(
                members = members,
                replaceUid = target.uid, context=context, reserve=reserve,
                regulation = regulation,
                legalMeta = legalMeta,
                currentScores = scores,
                currentCriticalCount = threats.count { it.severity == ThreatSeverity.CRITICAL }
            )
        } else {
            emptyList<ReplacementCandidate>() to emptyList()
        }

        return FullCompetitiveAnalysis(context=context,
            regulation = regulation,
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

    private fun evaluateThreats(
        members: List<TeamMember>,
        legalMeta: List<MetaThreatEntry>,
        context: BattleContext
    ): List<ThreatAssessment> {
        if (members.isEmpty()) return emptyList()
        val regulation=context.rules
        return legalMeta.mapNotNull { entry ->
            val sp=PokemonDatabase.findBySlug(entry.slug) ?: return@mapNotNull null
            val enemy=entry.member(regulation) ?: return@mapNotNull null
            val threatMoves=entry.moves.mapNotNull { Catalog.move(it,regulation) }.filter { it.category!=MoveCategory.STATUS }
            val threatSpd=TurnOrder.speed(enemy,context.reversed()).first
            val switchIns=mutableListOf<String>()
            val revengeKillers=mutableListOf<String>()
            var outspeeds=0
            var seHitsOnTeam=0
            var missing=0
            val benchmarks=mutableListOf<String>()
            members.forEach { m ->
                if(TurnOrder.compare(enemy,m,context.reversed())>0) outspeeds++
                if(threatMoves.any { AffinityEngine.defensiveMultiplierFor(m,DamageEngine.type(enemy,it,context.reversed())).first>=2 }) seHitsOnTeam++
                val incoming=threatMoves.mapNotNull { x ->
                    DamageEngine.range(enemy,m,x,context.reversed())?.let { x to it }
                }
                if(incoming.size<threatMoves.size || threatMoves.isEmpty()) missing++
                else if(incoming.all { it.second.max*2<it.second.hp }) switchIns.add(m.species.nameFr)
                incoming.maxByOrNull { it.second.max }?.let { (move,d) ->
                    benchmarks.add(move.nameFr+" → "+m.species.nameFr+" "+d.label())
                }
                val answer=m.moves.mapNotNull { Catalog.move(it,regulation) }.any { x ->
                    val damage=DamageEngine.range(m,enemy,x,context)
                    damage!=null && damage.min>=damage.hp && threatMoves.isNotEmpty() &&
                        threatMoves.all { TurnOrder.compare(m,enemy,context,x,it)>0 }
                }
                if(answer) revengeKillers.add(m.species.nameFr)
            }
            val rawDanger=100*(outspeeds+seHitsOnTeam+members.size-switchIns.size+members.size-revengeKillers.size)/(4*members.size)
            val severity = when {
                missing==members.size -> ThreatSeverity.WATCH
                rawDanger >= 64 || (seHitsOnTeam >= 3 && switchIns.isEmpty()) -> ThreatSeverity.CRITICAL
                rawDanger >= 42 || switchIns.isEmpty() -> ThreatSeverity.WATCH
                else -> ThreatSeverity.HANDLED
            }

            val justification = buildString {
                if(missing>0) append("Dégâts incomplets sur $missing cible(s). ")
                benchmarks.firstOrNull()?.let { append(it+". ") }
                if (seHitsOnTeam >= 2) {
                    append("Frappe $seHitsOnTeam/${members.size} Pokémon en super efficace. ")
                } else if (seHitsOnTeam == 1) {
                    append("Pression super efficace ciblée sur 1 slot. ")
                } else {
                    append("Aucune faiblesse directe exploitée. ")
                }
                if (outspeeds >= (members.size + 1) / 2) {
                    append("Dépasse $outspeeds/${members.size} membres (Vit. $threatSpd). ")
                }
                if (switchIns.isEmpty()) {
                    append("Aucune entrée sûre démontrée.")
                } else {
                    append("Survit à deux coups sans soins : ${switchIns.take(2).joinToString(", ")}.")
                }
            }

            ThreatAssessment(
                entry = entry,
                species = sp,
                severity = severity,
                threatScore = rawDanger,
                threatSpeed = threatSpd,
                outspeedsCount = outspeeds,
                superEffectiveHitsOnTeam = seHitsOnTeam,
                reliableSwitchIns = switchIns,
                revengeKillers = revengeKillers,
                justificationFr = justification
            )
        }.sortedWith(compareByDescending<ThreatAssessment> { it.threatScore })
    }

    private fun computeArchetypeMatchups(
        threats: List<ThreatAssessment>,
        speed: SpeedReport,
        affinity: AffinityReport
    ): List<ArchetypeMatchup> {
        return MetaArchetype.entries.mapNotNull { arch ->
            val group = threats.filter { it.entry.archetype == arch }
            if(group.isEmpty())return@mapNotNull null
            val avgDanger = group.map { it.threatScore }.average()
            var favorability = (100 - avgDanger).toInt()

            // Role-based tactical adjustments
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
        legalMeta: List<MetaThreatEntry>
    ): TeamScores {
        if (members.isEmpty()) return TeamScores(0, 0, 0, 0, 0, 0)

        val defScore = affinity.defenseScore
        val offScore = affinity.offensive.coverageScore

        // Synergy: role diversity + pivot/speed control + compliance + low critical threats
        val roleVariety = (speed.teamRolesCovered.size * 13).coerceAtMost(65)
        val controlBonus = (if (speed.hasTailwind || speed.hasTrickRoom) 12 else 0) +
            (if (TeamRole.PIVOT in speed.teamRolesCovered) 8 else 0) +
            (if (TeamRole.WALL_SUPPORT in speed.teamRolesCovered) 8 else 0)
        val complianceMod = when(validation.compliance){ Compliance.VALID->7; Compliance.INVALID->-15; else ->0 }
        val synergyScore = (roleVariety + controlBonus + complianceMod).coerceIn(10, 100)

        val metaIndex=100*members.count { m -> legalMeta.any { Catalog.resolve(it.slug)?.slug==m.species.slug } }/members.size
        val antiMetaIndex=if(threats.isEmpty()) 0 else 100*threats.count { it.reliableSwitchIns.isNotEmpty() || it.revengeKillers.isNotEmpty() }/threats.size
        val overall=listOfNotNull(defScore,offScore,synergyScore,antiMetaIndex.takeIf { threats.isNotEmpty() }).average().toInt()

        return TeamScores(
            defense = defScore,
            offense = offScore,
            synergy = synergyScore,
            metaIndex = metaIndex,
            antiMetaIndex = antiMetaIndex,
            overall = overall
        )
    }

    private fun identifyWeakestLink(
        members: List<TeamMember>,
        affinity: AffinityReport,
        threats: List<ThreatAssessment>,
        validation: TeamValidationReport
    ): Triple<String?, String?, String?> {
        if (members.isEmpty()) return Triple(null, null, null)

        val criticalTypes = affinity.criticalWeaknesses.map { it.attackingType }.toSet()
        var worstMember: TeamMember? = null
        var worstContribution = Int.MAX_VALUE
        var worstReason = ""

        members.forEach { m ->
            var score = 50
            val reasons = mutableListOf<String>()

            // Illegal slot is automatically weakest link
            val legality = validation.slotStatuses[m.uid]
            if (legality != null && !legality.isPlayable) {
                score -= 60
                reasons.add("illégal dans le format actif")
            }

            // Contributes to critical weaknesses?
            val critWeakHits = criticalTypes.count { ct ->
                AffinityEngine.defensiveMultiplierFor(m, ct).first >= 2.0
            }
            if (critWeakHits > 0) {
                score -= critWeakHits * 14
                reasons.add("aggrave $critWeakHits faiblesse(s) critique(s)")
            }

            // Switch-in / revenge-kill contribution against Top 15 threats
            val allThreats = threats
            val checksProvided = allThreats.count {
                m.species.nameFr in it.reliableSwitchIns || m.species.nameFr in it.revengeKillers
            }
            score += checksProvided * 6
            if (checksProvided <= 1) reasons.add("peu de réponses directes face aux exemples")

            // BST / offensive or support value
            if (m.activeBaseStats.bst < 490) score -= 8

            if (score < worstContribution) {
                worstContribution = score
                worstMember = m
                worstReason = if (reasons.isEmpty()) {
                    "Contribution défensive et anti-menaces la plus faible de l'équipe ($checksProvided réponses aux exemples)."
                } else {
                    reasons.joinToString(", ").replaceFirstChar { it.uppercase() } + "."
                }
            }
        }

        return Triple(worstMember?.uid, worstMember?.species?.nameFr, worstReason)
    }

    private fun verifiedChanges(members:List<TeamMember>,c:BattleContext,scores:TeamScores,affinity:AffinityReport,threats:List<ThreatAssessment>):List<MicroAdjustment> {
        if(members.size<c.rules.minTeam) return emptyList()
        val tips=mutableListOf<MicroAdjustment>()
        for(m in members.filterNot { it.locked }) {
            fun trial(new:TeamMember,kind:AdjustmentKind,value:String,label:String,slot:Int=0) {
                val team=members.map { if(it.uid==m.uid)new else it }
                if(!RegulationEngine.validateTeam(team,c.rules).isCompliant)return
                val after=runFullAnalysis(team,c.rules,c.player.wind,c.trick,c.weather,c.opponent.wind,c.terrain,false)
                if(after.scores.overall<=scores.overall)return
                val lost=after.affinity.criticalWeaknesses.map { it.attackingType.nameFr }-affinity.criticalWeaknesses.map { it.attackingType.nameFr }.toSet()
                val delta=threats.count { it.severity==ThreatSeverity.CRITICAL }-after.threats.count { it.severity==ThreatSeverity.CRITICAL }
                tips.add(MicroAdjustment(m.uid,m.species.nameFr,kind,label+" · "+m.species.nameFr,
                    "Score "+scores.overall+" → "+after.scores.overall+". Menaces critiques évitées : "+delta+
                    ". Nouvelles faiblesses critiques : "+lost.joinToString().ifEmpty { "aucune" },value,slot,after.context))
            }
            if(!m.lockMoves){
                val options=PokemonDatabase.MOVES.filter { x -> x.nameEn !in m.moves && x.power in 70..110 &&
                    affinity.offensive.uncoveredSingleTypes.any { AffinityEngine.rawTypeEffectiveness(x.type,listOf(it))>1.0 } &&
                    Catalog.learnable(m.species,x.nameEn,c.rules)==true }.sortedByDescending { it.power }.take(3)
                for(x in options){
                    val i=m.moves.size.coerceAtMost(3)
                    trial(m.copy(moves=m.moves.take(i)+x.nameEn),AdjustmentKind.MOVE,x.nameEn,
                        (m.moves.getOrNull(i) ?: "Emplacement libre")+" → "+x.nameFr,i)
                }
            }
            if(!m.lockItem && AffinityEngine.defensiveMultiplierFor(m,PokemonType.GROUND).first>=2)
                trial(m.copy(item="Air Balloon"),AdjustmentKind.ITEM,"Air Balloon","Équiper Ballon")
            if(c.rules.allowTera && m.simulateTera) for(t in listOf(PokemonType.STEEL,PokemonType.WATER,PokemonType.FAIRY))
                trial(m.copy(teraType=t),AdjustmentKind.TERA_TYPE,t.id,"Téra "+t.nameFr)
        }
        return tips.take(3)
    }

    private fun computeReplacements(
        members: List<TeamMember>,
        replaceUid: String, context:BattleContext, reserve:List<TeamMember>,
        regulation: RegulationRuleset,
        legalMeta: List<MetaThreatEntry>,
        currentScores: TeamScores,
        currentCriticalCount: Int
    ): Pair<List<ReplacementCandidate>, List<ReplacementCandidate>> {
        val replaceIdx = members.indexOfFirst { it.uid == replaceUid }
        if (replaceIdx == -1) return emptyList<ReplacementCandidate>() to emptyList()
        val replacedMember = members[replaceIdx]

        val otherMembers = members.filterIndexed { i, _ -> i != replaceIdx }
        val otherSpeciesKeys = otherMembers.map { it.species.baseSpeciesKey }.toSet()
        val otherItems = otherMembers.map { SpriteResolver.normalizeItemSlug(it.item) }.toSet()
        val otherRestrictedCount = otherMembers.count {
            RegulationEngine.evaluateSpecies(it.species, regulation).status == LegalityStatus.RESTRICTED
        }

        val fallbackItems = listOf("Sitrus Berry", "Life Orb", "Focus Sash", "Covert Cloak", "Safety Goggles", "Leftovers", "Assault Vest", "Rocky Helmet")

        fun buildLegalCandidate(entry: MetaThreatEntry,saved:TeamMember?=null): ReplacementCandidate? {
            val sp = PokemonDatabase.findBySlug(entry.slug) ?: return null
            val legality = RegulationEngine.evaluateSpecies(sp, regulation)
            if (!legality.isPlayable) return null
            if (regulation.speciesClause && sp.baseSpeciesKey in otherSpeciesKeys) return null
            if (legality.status == LegalityStatus.RESTRICTED && otherRestrictedCount + 1 > regulation.maxRestricted) return null

            // Resolve legal item respecting Item Clause
            var item = entry.item
            if (regulation.itemClause && SpriteResolver.normalizeItemSlug(item) in otherItems) {
                item = fallbackItems.firstOrNull { SpriteResolver.normalizeItemSlug(it) !in otherItems } ?: ""
            }

            val candidateMember = saved?.copy(uid=replacedMember.uid) ?: TeamMember(
                species = sp,
                item = item,
                ability = entry.ability,
                level = regulation.defaultLevel,
                teraType = entry.teraType,
                nature = entry.nature,
                evs = entry.evs,
                moves = entry.moves
            )

            val trialTeam = members.toMutableList().apply { set(replaceIdx, candidateMember) }
            val trialVal = RegulationEngine.validateTeam(trialTeam, regulation)
            if (!trialVal.isCompliant) {
                return null
            }

            val trialAff = AffinityEngine.analyzeTeam(trialTeam,context)
            val trialSpd = SpeedEngine.analyzeSpeedTiers(trialTeam, regulation, context.player.wind, context.trick, context.weather,context)
            val trialThreats = evaluateThreats(trialTeam,legalMeta,context)
            val trialScores = computeScores(trialTeam, trialVal, trialAff, trialSpd, trialThreats, legalMeta)
            if (trialScores.overall<=currentScores.overall) return null
            val critAfter = trialThreats.count { it.severity == ThreatSeverity.CRITICAL }

            val deltaDef = trialScores.defense - currentScores.defense
            val deltaOff = trialScores.offense - currentScores.offense
            val deltaCrit = currentCriticalCount - critAfter
            val rationale = buildString {
                if (deltaCrit > 0) append("Neutralise $deltaCrit menace(s) critique(s). ")
                if (deltaDef > 0) append("Défense +$deltaDef. ")
                if (deltaOff > 0) append("Offense +$deltaOff. ")
                if (deltaDef<0)append("Défense $deltaDef. ")
                if (deltaOff<0)append("Offense $deltaOff. ")
                if (deltaCrit<0)append("Menaces critiques supplémentaires : "+(-deltaCrit)+". ")
                val prior=AffinityEngine.analyzeTeam(members,context).criticalWeaknesses.map { it.attackingType }.toSet()
                val added=trialAff.criticalWeaknesses.map { it.attackingType }.toSet()-prior
                if(added.isNotEmpty())append("Nouvelles faiblesses : "+added.joinToString { it.nameFr }+". ")
                if (isEmpty()) append("Apporte le rôle ${SpeedEngine.detectRoles(candidateMember).joinToString("/") { it.labelFr }} en ${regulation.shortName}.")
            }

            return ReplacementCandidate(
                isAntiMeta = entry.isAntiMetaPick || entry.usagePercent < 15.0,
                replaceMemberUid = replacedMember.uid,
                replaceMemberNameFr = replacedMember.species.nameFr,
                candidateMember = candidateMember,
                usagePercent = entry.usagePercent,
                rationaleFr = rationale.trim(),
                beforeScores = currentScores,
                afterScores = trialScores,
                criticalThreatsBefore = currentCriticalCount,
                criticalThreatsAfter = critAfter
            )
        }

        val bench=reserve.asSequence().filter { it.species.slug != replacedMember.species.slug }
            .mapNotNull { m -> buildLegalCandidate(MetaThreatEntry(m.species.slug,0.0,MetaArchetype.UNCLASSIFIED,
                m.item,m.ability,m.teraType,m.nature,m.evs,m.moves),m)?.copy(isAntiMeta=false) }
            .sortedByDescending { it.afterScores.overall }.distinctBy { it.candidateMember.species.slug }.take(3).toList()
        if(regulation.champions)return bench to emptyList()
        val metaPool = legalMeta.filter { !it.isAntiMetaPick && it.usagePercent >= 16.0 }
            .mapNotNull(::buildLegalCandidate)
            .sortedByDescending { (it.afterScores.overall - it.beforeScores.overall) + (it.criticalThreatsBefore - it.criticalThreatsAfter) * 5 }
            .take(3)

        val antiMetaPool = legalMeta.filter { it.isAntiMetaPick || it.usagePercent < 16.0 }
            .mapNotNull(::buildLegalCandidate)
            .sortedByDescending { (it.afterScores.antiMetaIndex - it.beforeScores.antiMetaIndex) + (it.afterScores.overall - it.beforeScores.overall) + (it.criticalThreatsBefore - it.criticalThreatsAfter) * 6 }
            .take(3)

        return (bench+metaPool).distinctBy { it.candidateMember.species.slug }.take(3) to antiMetaPool
    }
}
