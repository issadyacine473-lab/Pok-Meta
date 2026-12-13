package com.example.engine

import com.example.data.*
import com.example.model.*

enum class Terrain(val fr:String) { NONE("Aucun"), ELECTRIC("Électrifié"), GRASSY("Herbu"), PSYCHIC("Psychique"), MISTY("Brumeux") }
data class Side(val wind:Boolean=false, val stages:StatSpread=StatSpread(), val paralysis:Boolean=false,
    val burned:Boolean=false, val itemLost:Boolean=false, val turns:Int=0, val reflect:Boolean=false,
    val lightScreen:Boolean=false, val hp:Int?=null)
data class BattleContext(val rules:RegulationRuleset, val weather:WeatherCondition=WeatherCondition.NONE,
    val terrain:Terrain=Terrain.NONE, val trick:Boolean=false, val player:Side=Side(), val opponent:Side=Side(),
    val critical:Boolean=false, val spreadTargets:Boolean=rules.isDoubles) {
    fun reversed()=copy(player=opponent,opponent=player)
}

object Stats {
    fun raw(m:TeamMember, r:RegulationRuleset): StatSpread {
        val b=m.activeBaseStats
        val base=listOf(b.hp,b.atk,b.def,b.spa,b.spd,b.spe)
        val level=r.defaultLevel
        val iv=m.ivs.values(); val ev=m.evs.values(); val points=m.points.values()
        return StatKey.entries.mapIndexed { i,k ->
            val hp=i==0
            val core=if(r.champions) base[i]+points[i]+(if(hp) 75 else 20)
                else (2*base[i]+iv[i]+ev[i]/4)*level/100+(if(hp) level+10 else 5)
            when {
                hp && m.species.baseSpeciesKey=="shedinja" -> 1
                m.nature.plus==k -> core*110/100
                m.nature.minus==k -> core*90/100
                else -> core
            }
        }.spread()
    }
    fun stage(v:Int, boost:Int):Int {
        val n=boost.coerceIn(-6,6)
        return if(n>=0) v*(2+n)/2 else v*2/(2-n)
    }
    fun boostedStat(m:TeamMember,c:BattleContext):StatKey? {
        val a=Catalog.key(m.activeAbility)
        val energy=!c.player.itemLost && Catalog.key(m.item)=="boosterenergy"
        if (!(a=="protosynthesis" && (energy || c.weather==WeatherCondition.SUN) ||
            a=="quarkdrive" && (energy || c.terrain==Terrain.ELECTRIC))) return null
        val stats=raw(m,c.rules).values()
        val boosts=c.player.stages.values()
        return StatKey.entries.drop(1).maxByOrNull { stage(stats[it.ordinal],boosts[it.ordinal]) }
    }
}

private fun rounded(n:Int, modifier:Int) = ((n.toLong()*modifier+2047)/4096).toInt()
object TurnOrder {
    fun speed(m:TeamMember,c:BattleContext): Pair<Int,List<String>> {
        val side=c.player
        val a=Catalog.key(m.activeAbility)
        val item=if(side.itemLost) "" else Catalog.key(m.item)
        val v=Stats.stage(Stats.raw(m,c.rules).spe,side.stages.spe+if(a=="speedboost") side.turns else 0)
        val tags=mutableListOf<String>()
        var mod=4096
        fun apply(x:Int,tag:String){ mod=(mod*x+2048)/4096; tags.add(tag) }
        if(side.wind) apply(8192,"Vent arrière")
        when {
            a=="unburden" && side.itemLost || a=="chlorophyll" && c.weather==WeatherCondition.SUN ||
                a=="swiftswim" && c.weather==WeatherCondition.RAIN || a=="slushrush" && c.weather==WeatherCondition.SNOW ||
                a=="sandrush" && c.weather==WeatherCondition.SAND || a=="surgesurfer" && c.terrain==Terrain.ELECTRIC -> apply(8192,"Talent ×2")
            a=="quickfeet" && (side.paralysis || side.burned) -> apply(6144,"Pied Véloce")
            Stats.boostedStat(m,c)==StatKey.SPE -> apply(6144,"Talent ×1,5")
        }
        if(item=="choicescarf") apply(6144,"Mouchoir Choix")
        if(item=="ironball") apply(2048,"Balle Fer")
        var value=rounded(v,mod.coerceIn(410,131172))
        if(side.paralysis && a!="quickfeet"){value/=2;tags.add("Paralysie")}
        return value.coerceIn(0,10000) to tags
    }
    fun priority(m:TeamMember,move:MoveData?,c:BattleContext):Int {
        if(move==null) return 0
        val a=Catalog.key(m.activeAbility)
        return move.priority+when {
            a=="prankster" && move.category==MoveCategory.STATUS -> 1
            a=="triage" && move.isRecovery -> 3
            a=="galewings" && move.type==PokemonType.FLYING && (c.player.hp ?: Stats.raw(m,c.rules).hp)==Stats.raw(m,c.rules).hp -> 1
            move.id=="grassy-glide" && c.terrain==Terrain.GRASSY && grounded(m) -> 1
            else -> 0
        }
    }
    fun grounded(m:TeamMember)=PokemonType.FLYING !in m.activeTypes && Catalog.key(m.activeAbility)!="levitate" && Catalog.key(m.item)!="airballoon"
    /** Positive means left first. Zero is a tie, never a guaranteed first move. */
    fun compare(a:TeamMember,b:TeamMember,c:BattleContext,x:MoveData?=null,y:MoveData?=null):Int {
        val other=c.reversed()
        val diff=priority(a,x,c).compareTo(priority(b,y,other))
        if(diff!=0)return diff
        fun last(m:TeamMember,s:Side) = Catalog.key(m.activeAbility) in setOf("stall","myceliummight") && (Catalog.key(m.activeAbility)=="stall" ||
            (if(m===a)x else y)?.category==MoveCategory.STATUS) || !s.itemLost && Catalog.key(m.item) in setOf("laggingtail","fullincense")
        val delayed=last(b,c.opponent).compareTo(last(a,c.player))
        if(delayed!=0)return delayed
        val cmp=speed(a,c).first.compareTo(speed(b,other).first)
        return if(c.trick) -cmp else cmp
    }
}

class Damage(val rolls:List<Int>,val hp:Int,val hits:Int=1) {
    val min=rolls.min()*hits
    val max=rolls.max()*hits
    private val distribution by lazy {
        var totals=mapOf(0 to 1.0)
        repeat(hits) {
            val next=mutableMapOf<Int,Double>()
            for((sum,p) in totals) for(v in rolls) next[sum+v]=(next[sum+v] ?: 0.0)+p/rolls.size
            totals=next
        }
        totals
    }
    val ohko by lazy { distribution.filterKeys { it>=hp }.values.sum() }
    val twoHits by lazy { distribution.entries.sumOf { (x,p) -> p*distribution.filterKeys { y -> x+y>=hp }.values.sum() } }
    fun label()="$min–$max PV ("+(1000*min/hp)/10.0+"–"+(1000*max/hp)/10.0+" %%), K.O. 1 tour %.1f %%, ≤2 tours %.1f %%".format(100*ohko,100*twoHits)
}

/** Conditional on connecting, fixed field and no residual damage or recovery. Null means unsupported. */
object DamageEngine {
    private val passive=setOf("","levitate","lightningrod","voltabsorb","waterabsorb","flashfire","stormdrain","sapsipper","motordrive",
        "eartheater","illusion","innerfocus","intimidate","regenerator","prankster","toughclaws","technician","hugepower","purepower",
        "swiftswim","chlorophyll","sandrush","slushrush","speedboost","static","pressure","frisk","clearbody","overcoat","sandstream",
        "drizzle","drought","snowwarning","naturalcure","synchronize","poisonpoint","flamebody","infiltrator","owntempo","unburden",
        "protosynthesis","quarkdrive","torrent","blaze","overgrow","swarm","guts","ironfist","armorTail".lowercase())
    private val items=setOf("","choicescarf","choiceband","choicespecs","assaultvest","lifeorb","airballoon","boosterenergy","leftovers",
        "covertcloak","safetygoggles","clearamulet","rockyhelmet","lightclay","laggingtail","fullincense","heavydutyboots")
    fun type(m:TeamMember,x:MoveData,c:BattleContext)=when {
        x.id=="weather-ball" -> when(c.weather) {
            WeatherCondition.SUN -> PokemonType.FIRE
            WeatherCondition.RAIN -> PokemonType.WATER
            WeatherCondition.SAND -> PokemonType.ROCK
            WeatherCondition.SNOW -> PokemonType.ICE
            else -> PokemonType.NORMAL
        }
        x.id=="tera-blast" && m.simulateTera -> m.teraType
        else -> x.type
    }
    fun range(a:TeamMember,b:TeamMember,move:MoveData,c:BattleContext):Damage? {
        val x=Catalog.move(move.nameEn,c.rules) ?: return null
        val ab=Catalog.key(a.activeAbility); val db=Catalog.key(b.activeAbility)
        val ai=if(c.player.itemLost) "" else Catalog.key(a.item)
        val di=if(c.opponent.itemLost) "" else Catalog.key(b.item)
        if (ab !in passive || db !in passive || ai !in items && a.selectedMega==null || di !in items && b.selectedMega==null) return null
        if (x.category==MoveCategory.STATUS || x.power<=0) return null
        val hits=if(x.hits.isEmpty()) 1 else x.hits.toIntOrNull() ?: return null
        if(x.id in setOf("surging-strikes","population-bomb") || x.id=="dragon-darts" && c.rules.isDoubles)return null
        if (x.variablePower && x.id !in setOf("weather-ball","water-spout","eruption","tera-blast")) return null
        if (x.id in setOf("freeze-dry","flying-press","foul-play","electro-drift","collision-course","psyblade","wicked-blow","flower-trick","thousand-arrows","acrobatics","facade","brine","hex","knock-off","solar-beam","sucker-punch","fake-out","thunderclap")) return null
        val stats=Stats.raw(a,c.rules); val def=Stats.raw(b,c.rules)
        val t=type(a,x,c)
        val mult=AffinityEngine.defensiveMultiplierFor(b,t).first
        if (mult==0.0 || TurnOrder.priority(a,x,c)>0 && (db=="armortail" || c.terrain==Terrain.PSYCHIC && TurnOrder.grounded(b))) return Damage(List(16){0},def.hp)
        val physical=if (x.id=="tera-blast" && a.simulateTera) Stats.stage(stats.atk,c.player.stages.atk)>Stats.stage(stats.spa,c.player.stages.spa)
            else x.category==MoveCategory.PHYSICAL
        val useDef=physical || x.id in setOf("psyshock","psystrike","secret-sword")
        val body=x.id=="body-press"
        val atkKey=if(body) StatKey.DEF else if(physical) StatKey.ATK else StatKey.SPA
        val defKey=if(useDef) StatKey.DEF else StatKey.SPD
        var atk=Stats.stage(stats.values()[atkKey.ordinal],c.player.stages.values()[atkKey.ordinal].coerceAtLeast(if(c.critical)0 else -6))
        var shield=Stats.stage(def.values()[defKey.ordinal],c.opponent.stages.values()[defKey.ordinal].coerceAtMost(if(c.critical)0 else 6))
        if(physical && ab in setOf("hugepower","purepower")) atk*=2
        if(physical && ab=="guts" && (c.player.burned || c.player.paralysis)) atk=rounded(atk,6144)
        if(physical && ai=="choiceband" || !physical && ai=="choicespecs") atk=rounded(atk,6144)
        if(!useDef && di=="assaultvest") shield=rounded(shield,6144)
        if(Stats.boostedStat(a,c)==atkKey) atk=rounded(atk,5325)
        if(Stats.boostedStat(b,c.reversed())==defKey) shield=rounded(shield,5325)
        if(useDef && c.weather==WeatherCondition.SNOW && PokemonType.ICE in b.activeTypes ||
            !useDef && c.weather==WeatherCondition.SAND && PokemonType.ROCK in b.activeTypes) shield=rounded(shield,6144)
        val current=(c.player.hp ?: stats.hp).coerceIn(1,stats.hp)
        var bp=when(x.id) {
            "weather-ball" -> if(c.weather==WeatherCondition.NONE) 50 else 100
            "water-spout","eruption" -> (150*current/stats.hp).coerceAtLeast(1)
            else -> x.power
        }
        if(ab=="ironfist")return null
        if(ab=="technician" && bp<=60) bp=rounded(bp,6144)
        if(ab=="toughclaws" && x.contact) bp=rounded(bp,5325)
        if(current*3<=stats.hp && ab==mapOf("fire" to "blaze","water" to "torrent","grass" to "overgrow","bug" to "swarm")[t.id]) atk=rounded(atk,6144)
        if(TurnOrder.grounded(a) && c.terrain!=Terrain.NONE && (c.terrain==Terrain.GRASSY && t==PokemonType.GRASS ||
            c.terrain==Terrain.PSYCHIC && t==PokemonType.PSYCHIC || c.terrain==Terrain.ELECTRIC && t==PokemonType.ELECTRIC)) bp=rounded(bp,5325)
        if(TurnOrder.grounded(b) && (c.terrain==Terrain.MISTY && t==PokemonType.DRAGON ||
            c.terrain==Terrain.GRASSY && x.id in setOf("earthquake","bulldoze","magnitude"))) bp=rounded(bp,2048)
        if(a.simulateTera && t==a.teraType && bp<60 && x.priority<=0) bp=60
        var base=(2*c.rules.defaultLevel/5+2)*bp*atk/shield.coerceAtLeast(1)/50+2
        if(c.spreadTargets && x.target in setOf("allAdjacent","allAdjacentFoes")) base=rounded(base,3072)
        if(c.weather==WeatherCondition.RAIN || c.weather==WeatherCondition.SUN) {
            if(t==PokemonType.FIRE || t==PokemonType.WATER) base=rounded(base,
                if((c.weather==WeatherCondition.RAIN)==(t==PokemonType.WATER))6144 else 2048)
        }
        if(c.critical)base=base*3/2
        val stab=when {
            a.simulateTera && t==a.teraType && t in a.species.types -> 8192
            t in a.activeTypes || a.simulateTera && t in a.species.types -> 6144
            else -> 4096
        }
        val screen=!c.critical && ab!="infiltrator" && (if(physical)c.opponent.reflect else c.opponent.lightScreen)
        var finalMod=if(screen) (if(c.rules.isDoubles)2732 else 2048) else 4096
        if(ai=="lifeorb")finalMod=(finalMod*5324+2048)/4096
        return Damage((85..100).map { roll ->
            var v=(rounded(base*roll/100,stab)*mult).toInt()
            if(physical && c.player.burned && ab!="guts") v/=2
            rounded(v,finalMod).coerceAtLeast(1)
        },def.hp,hits)
    }
}
