package com.example

import com.example.data.*
import com.example.engine.*
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    val reg = RegulationsCatalog.CHAMPIONS_SOLO
    fun member(s: String) = TeamMember(species = requireNotNull(PokemonDatabase.findByName(s)), moves=emptyList())
    val team = listOf("Latias","Zoroark","Oratoria","Cizayox","Drattak","Raichu").map(::member)
    val saved = SavedTeam(name="Équipe été", regulationId=reg.id, members=team.mapIndexed { i,m ->
        m.copy(nickname="Test $i", gender="F", shiny=true, item=if(i==0) "Leftovers" else "",
            moves=listOf("Protect"), points=StatSpread(2,0,0,32,0,32), ivs=StatSpread.PERFECT_IVS.copy(atk=0))
    })
    @Test fun allSpecies() {
        assertEquals(1025,Catalog.species.map { it.dexNumber }.distinct().size)
        assertEquals(1277,Catalog.species.size)
        assertEquals(951,PokemonDatabase.MOVES.size)
        Catalog.species.forEach { assertEquals(it.slug,PokemonDatabase.findBySlug(it.slug)?.slug) }
        assertEquals(3,listOf("iron-hands","iron-bundle","iron-valiant").map { member(it).species.baseSpeciesKey }.distinct().size)
    }
    @Test fun persist() {
        val initial=Session(listOf(saved),saved)
        assertEquals(initial,TeamCodec.readSession(TeamCodec.session(initial)))
        val s=team.first().species.copy(slug="local-latias",catalogKey="",isFromRemoteApi=true)
        val single=saved.copy(members=listOf(team.first().copy(species=s)))
        assertEquals(single,TeamCodec.decode(TeamCodec.encode(single)))
        assertTrue(TeamCodec.migrate("[]").isEmpty())
        val legacy=TeamCodec.encode(saved)
        legacy.remove("v")
        for (i in team.indices) legacy.getJSONArray("members").getJSONObject(i).remove("snapshot")
        assertEquals(saved, TeamCodec.migrate("[$legacy]").single())
        legacy.getJSONArray("members").getJSONObject(3).put("slug","unknown")
        assertTrue(runCatching { TeamCodec.migrate("[$legacy]") }.isFailure)
    }
    @Test fun showdown() {
        val raw=ShowdownParser.exportPokepaste(saved.members)
        val parsed=ShowdownParser.inspect(raw)
        assertEquals(emptyList<String>(),parsed.errors)
        assertEquals(saved.members.map { it.copy(points=StatSpread()) },parsed.members.mapIndexed { i,m -> m.copy(uid=saved.members[i].uid) })
        val cp=ShowdownParser.parsePokepaste(ShowdownParser.exportPokepaste(saved.members,true),50,true)
        assertEquals(saved.members.map { it.points },cp.map { it.points })
        assertEquals(2,ShowdownParser.inspect("Mystère\n- Attaque bidon").errors.size)
        assertTrue(ShowdownParser.parsePokepaste("Raichu\n- Protect\n\nInconnu").isEmpty())
    }
    @Test fun saveAs() {
        val original=Session(listOf(saved))
        val imported=saved.copy(id="",name="Import")
        val session=original.save(imported,false)
        assertEquals(saved,session.teams.last())
        assertNotEquals(saved.id,session.draft?.id)
        assertEquals(3,session.save(saved,true).teams.size)
        assertEquals(2,session.save(saved,false).teams.size)
    }
    @Test fun offensive() {
        val result=AffinityEngine.analyzeTeam(listOf(team.first().copy(moves=listOf("Ice Punch","Weather Ball")))).offensive
        assertEquals(1,result.physicalCount)
        assertEquals(1,result.specialCount)
    }
    @Test fun legality() {
        val m=member("Raichu").copy(moves=listOf("Protect"))
        assertTrue(Catalog.learnable(m.species,"Protect",reg)==true)
        assertFalse(Catalog.learnable(m.species,"Spore",reg)==true)
        assertFalse(RegulationEngine.validateTeam(listOf(m),reg).isCompliant)
        assertEquals(Compliance.INVALID,RegulationEngine.validateTeam(listOf(m,m.copy(uid="2")),reg).compliance)
        assertEquals(Compliance.INVALID,RegulationEngine.validateTeam(listOf(m.copy(ability="Levitate")),reg).compliance)
        assertEquals(Compliance.INVALID,RegulationEngine.validateTeam(listOf(m.copy(points=StatSpread(33))),reg).compliance)
        assertEquals(Compliance.UNKNOWN,RegulationEngine.validateTeam(emptyList(),reg).compliance)
    }
    @Test fun completeChart() {
        // Independent damageTaken codes from Pokemon Showdown bbd68c4.
        val rows=listOf("000000000000230020","022011000001202010","012020001000102000","001220003100002000","021020021202102020","022012001100001020","100001020222130112","000010022000220031","010120010302100010","000210100001200020","000000110020000320","020010220210020122","010001202101000020","300000000010010200","000000000000001023","000000200010010202","022201000000100021","020000120000001120")
        fun factor(i:Int,j:Int)=listOf(1.0,2.0,0.5,0.0)[rows[i][j].digitToInt()]
        for(x in PokemonType.entries)for(y in PokemonType.entries){
            val one=factor(x.ordinal,y.ordinal)
            assertEquals(x.name+" vs "+y.name,one,AffinityEngine.rawTypeEffectiveness(x,listOf(y)),0.0)
            for(z in PokemonType.entries)if(z.ordinal>y.ordinal)
                assertEquals(one*factor(x.ordinal,z.ordinal),AffinityEngine.rawTypeEffectiveness(x,listOf(y,z)),0.0)
        }
    }
    @Test fun damage() {
        val a=team.first().copy(nature=Nature.MODEST,evs=StatSpread(spa=252))
        val b=team.last().copy(nature=Nature.SERIOUS,evs=StatSpread())
        val c=BattleContext(RegulationsCatalog.VGC_REG_I)
        assertEquals(178,Stats.raw(a,c.rules).spa)
        assertEquals(135,Stats.raw(b,c.rules).hp)
        assertEquals(100,Stats.raw(b,c.rules).spd)
        val x=requireNotNull(PokemonDatabase.findMove("Psychic"))
        val d=requireNotNull(DamageEngine.range(a,b,x,c))
        val two=Damage(listOf(10,15),25,2)
        assertEquals(0.75,two.ohko,0.0)
        assertEquals(1.0,two.twoHits,0.0)
        val multi=requireNotNull(DamageEngine.range(a,b,requireNotNull(PokemonDatabase.findMove("Double Kick")),c))
        assertEquals(2,multi.hits)
        assertEquals(91,d.min);assertEquals(108,d.max)
        assertEquals(0.0,d.ohko,0.0);assertEquals(1.0,d.twoHits,0.0)
        assertTrue(requireNotNull(DamageEngine.range(a.copy(simulateTera=true,teraType=PokemonType.PSYCHIC),b,x,c)).max>d.max)
        assertTrue(requireNotNull(DamageEngine.range(a,b,x,c.copy(terrain=Terrain.PSYCHIC))).max==d.max)
        assertEquals(PokemonType.WATER,DamageEngine.type(a,requireNotNull(PokemonDatabase.findMove("Weather Ball")),c.copy(weather=WeatherCondition.RAIN)))
        assertNull(DamageEngine.range(a.copy(ability="Unknown"),b,x,c))
        assertEquals(0.0,AffinityEngine.defensiveMultiplierFor(a,PokemonType.GROUND).first,0.0)
        assertEquals(0.0,AffinityEngine.defensiveMultiplierFor(b.copy(item="Air Balloon"),PokemonType.GROUND).first,0.0)
    }
    @Test fun order() {
        val a=team.first()
        val b=team[3]
        val c=BattleContext(reg)
        assertEquals(143,Stats.raw(a,reg).spe)
        assertEquals(1,TurnOrder.compare(a,b,c))
        assertEquals(-1,TurnOrder.compare(a,b,c.copy(trick=true)))
        assertEquals(0,TurnOrder.compare(a,a,c.copy(trick=true)))
        assertEquals(-1,TurnOrder.compare(a,b,c,null,PokemonDatabase.findMove("Bullet Punch")))
        assertEquals(-1,TurnOrder.compare(a,b,c.copy(opponent=Side(wind=true))))
        assertEquals(214,TurnOrder.speed(a.copy(item="Choice Scarf"),c).first)
        assertEquals(71,TurnOrder.speed(a,c.copy(player=Side(paralysis=true))).first)
        assertEquals(286,TurnOrder.speed(a.copy(ability="Swift Swim"),c.copy(weather=WeatherCondition.RAIN)).first)
        val tie=a.copy(ability="Quark Drive",item="Booster Energy",nature=Nature.SERIOUS,points=StatSpread(spa=30,spe=30))
        assertEquals(StatKey.SPA,Stats.boostedStat(tie,c))
        assertEquals(StatKey.SPE,Stats.boostedStat(tie.copy(points=StatSpread(spe=32)),c))
        val mega=member("Charizard").copy(item="Charizardite X",simulateMega=true)
        assertEquals("charizard-mega-x",mega.activeSlug)
        assertEquals("charizard-mega-y",mega.copy(item="Charizardite Y").activeSlug)
    }
    @Test fun analysisAndUsage() {
        val r=RegulationsCatalog.VGC_REG_I
        val a=ThreatAndRecommenderEngine.runFullAnalysis(team.take(1),r,true,false,WeatherCondition.SUN)
        val b=ThreatAndRecommenderEngine.runFullAnalysis(team.take(1),r,true,true,WeatherCondition.SUN)
        assertTrue(a.threats.size>28)
        assertNotEquals(a.threats.sumOf { it.outspeedsCount },b.threats.sumOf { it.outspeedsCount })
        for((id,format) in UsageStore.formats){
            val data=requireNotNull(UsageStore.read(id))
            assertEquals(format,data.format)
            assertTrue(data.rows.isNotEmpty() && data.battles>0)
        }
        assertNull(UsageStore.read(reg.id))
        assertTrue(ThreatAndRecommenderEngine.runFullAnalysis(emptyList(),reg).threats.isEmpty())
    }
    @Test fun links() {
        val link=ShowdownParser.encodeShareLink(saved.name,saved.regulationId,saved.members)
        assertEquals(saved.members,ShowdownParser.decodeShareLink(link)?.members)
        val v1=LinkEncoding.encode("""{"n":"Ancienne","r":"vgc_reg_i","p":[{"s":"zoroark","i":"","a":"Illusion","l":50,"t":"dark","na":"Timid","e":[0,0,0,0,0,0],"iv":[31,31,31,31,31,31],"m":["Protect"]}]}""")
        assertEquals("zoroark",ShowdownParser.decodeShareLink("emeraldnav://team?code="+v1)?.members?.single()?.species?.slug)
        assertNull(ShowdownParser.decodeShareLink("bad link"))
    }
    @Test fun aiAndRecommendations() {
        val invalid="""{"members":[{"species":"inconnu"}]}"""
        assertTrue(runCatching { Generation.decode(invalid,reg,team,"") }.isFailure)
        assertFalse(Generation.eligible(saved.copy(members=team),reg))
        val body=org.json.JSONArray()
        for(m in team) {
            val options=PokemonDatabase.MOVES.filter { Catalog.learnable(m.species,it.nameEn,reg)==true }.take(4)
            assertEquals(4,options.size)
            body.put(org.json.JSONObject().apply {
                put("species",m.species.nameEn);put("ability",m.ability);put("nature","Timid");put("item","");put("tera","")
                put("spread",org.json.JSONArray(listOf(2,0,0,32,0,32)))
                put("ivs",org.json.JSONArray(List(6){31}))
                put("moves",org.json.JSONArray(options.map { it.nameEn }))
            })
        }
        val json=org.json.JSONObject().put("members",body)
        val candidate=Generation.decode(json.toString(),reg,emptyList(),"Autour de Zoroark")
        assertTrue(Generation.eligible(candidate,reg))
        body.getJSONObject(0).put("ability","Intimidate")
        assertTrue(runCatching { Generation.decode(json.toString(),reg,emptyList(),"") }.isFailure)
        val valid=team.map { it.copy(moves=listOf("Protect")) }
        val report=RegulationEngine.validateTeam(valid,reg)
        assertTrue(report.issues.toString(),report.isCompliant)
        val item=valid.map { it.copy(item="Leftovers") }
        assertEquals(Compliance.INVALID,RegulationEngine.validateTeam(item,reg).compliance)
        val analysis=ThreatAndRecommenderEngine.runFullAnalysis(valid,reg,true,true,WeatherCondition.SUN,true,Terrain.ELECTRIC)
        val changes=analysis.microAdjustments.filter { it.kind==AdjustmentKind.MOVE }
        assertTrue(changes.isNotEmpty())
        for(change in changes){
            assertEquals(analysis.context,change.conditions)
            val m=valid.first { it.uid==change.memberUid }
            assertTrue(Catalog.learnable(m.species,change.newValue,reg)==true)
        }
        assertTrue(ThreatAndRecommenderEngine.runFullAnalysis(valid.map { it.copy(locked=true) },reg).microAdjustments.isEmpty())
    }
}
