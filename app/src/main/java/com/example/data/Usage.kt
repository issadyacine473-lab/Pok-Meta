package com.example.data

import com.example.model.*
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class Usage(val name:String,val rate:Double,val items:List<String>,val abilities:List<String>,
    val moves:List<String>,val spreads:List<String>,val partners:List<String>,val counters:List<String>) {
    // Marginals are independent. This is a scenario, never a claim about a joint distribution.
    fun scenario():MetaThreatEntry? {
        val sp=Catalog.resolve(name) ?: return null
        val spread=spreads.firstOrNull() ?: return null
        val nature=Nature.entries.firstOrNull { it.nameEn==spread.substringBefore(':') } ?: return null
        val values=spread.substringAfter(':').split('/').mapNotNull { it.toIntOrNull() }
        if(values.size!=6 || values.any { it !in 0..252 } || values.sum()>510)return null
        val set=moves.filter { PokemonDatabase.findMove(it)!=null }.take(4)
        if (set.isEmpty())return null
        return MetaThreatEntry(sp.slug,rate*100,MetaArchetype.UNCLASSIFIED,items.firstOrNull()?.takeUnless { it=="Nothing" }.orEmpty(),
            abilities.firstOrNull() ?: return null,sp.types.first(),nature,values.spread(),set)
    }
}

data class UsageSnapshot(val format:String,val battles:Int,val rows:List<Usage>,val synced:Long=0,
    val collected:String?=null,val source:String="Smogon via pkmn/smogon") {
    fun summary():String {
        val date=if(synced==0L)"archive 52f1667" else "synchronisé le "+java.text.DateFormat.getDateInstance().format(java.util.Date(synced))
        return "$source · $format · $battles combats · $date. Période de collecte "+(collected ?: "inconnue, données potentiellement anciennes.")+
            " Scénarios dérivés des fréquences individuelles."
    }
}

object UsageStore {
    val formats=mapOf("smogon_ou" to "gen9ou","smogon_uu" to "gen9uu","smogon_ubers" to "gen9ubers","smogon_natdex" to "gen9nationaldex")
    private val snapshots=ConcurrentHashMap<String,UsageSnapshot>()
    @Volatile var threshold=0.005
    fun read(id:String):UsageSnapshot? {
        val format=formats[id] ?: return null
        snapshots[id]?.let { return it }
        val lines=javaClass.getResourceAsStream("/pokemeta/$id.tsv")?.bufferedReader()?.use { it.readLines() } ?: return null
        val header=lines.first().split('\t')
        require(header[0]==format)
        val rows=lines.drop(1).filter { it.isNotBlank() }.map {
            val r=it.split('\t')
            fun parts(i:Int)=r[i].split('|').filter(String::isNotBlank)
            Usage(r[0],r[1].toDouble(),parts(2),parts(3),parts(4),parts(5),parts(6),parts(7))
        }
        val snap=UsageSnapshot(format,header[1].toInt(),rows)
        return snapshots.putIfAbsent(id,snap) ?: snap
    }
    fun parse(id:String,json:String,time:Long):UsageSnapshot {
        val j=JSONObject(json)
        val mons=j.getJSONObject("pokemon")
        val rows=mons.keys().asSequence().mapNotNull { name ->
            val obj=mons.getJSONObject(name)
            val rate=obj.getJSONObject("usage").getDouble("weighted")
            require(rate in 0.0..1.0)
            if(rate<0.005)return@mapNotNull null
            fun top(field:String,n:Int=3):List<String> {
                val o=obj.optJSONObject(field) ?: return emptyList()
                return o.keys().asSequence().sortedByDescending { o.optDouble(it,0.0) }.take(n).toList()
            }
            Usage(name,rate,top("items"),top("abilities"),top("moves",8),top("spreads"),top("teammates"),top("counters"))
        }.toList()
        require(rows.isNotEmpty() && j.getInt("battles")>0)
        return UsageSnapshot(formats.getValue(id),j.getInt("battles"),rows,time)
    }
    fun publish(id:String,snapshot:UsageSnapshot) {
        require(formats[id]==snapshot.format)
        snapshots[id]=snapshot
    }
}
