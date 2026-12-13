package com.example.engine

import com.example.data.*
import com.example.model.*
import org.json.JSONObject

object Generation {
    private val fields=setOf("species","ability","item","nature","moves","spread","ivs","tera")
    fun decode(text:String,reg:RegulationRuleset,previous:List<TeamMember>,request:String):SavedTeam {
        require(text.length<=32000)
        val root=JSONObject(text)
        require(root.keys().asSequence().toSet()==setOf("members"))
        val arr=root.getJSONArray("members")
        require(arr.length()==6)
        val members=List(6) { i ->
            val j=arr.getJSONObject(i)
            require(j.keys().asSequence().toSet()==fields)
            fun string(k:String)= (j.get(k) as String).trim()
            val sp=requireNotNull(Catalog.resolve(string("species"))) { "Espèce inconnue" }
            val item=string("item").let { if(it.isEmpty()) "" else requireNotNull(Catalog.item(it)).en }
            val ab=requireNotNull(Catalog.ability(string("ability"))).en
            require(ab in sp.abilities)
            val nature=Nature.entries.first { it.nameEn==string("nature") }
            fun spread(k:String,max:Int):StatSpread {
                val a=j.getJSONArray(k)
                require(a.length()==6)
                return List(6) { (a.get(it) as Int).also { v -> require(v in 0..max) } }.spread()
            }
            val values=spread("spread",if(reg.champions)32 else 252)
            val iv=spread("ivs",31)
            if(reg.champions) require(iv==StatSpread.PERFECT_IVS)
            val moves=j.getJSONArray("moves")
            require(moves.length()==4)
            val m=TeamMember(species=sp,item=item,ability=ab,nature=nature,level=reg.defaultLevel,
                moves=List(4) { requireNotNull(PokemonDatabase.findMove(moves.get(it) as String)).nameEn },
                teraType=if(reg.allowTera) requireNotNull(PokemonType.fromString(string("tera")))
                    else sp.types.first().also { require(string("tera").isEmpty()) },
                evs=if(reg.champions) StatSpread() else values,points=if(reg.champions)values else StatSpread(),ivs=iv)
            val old=previous.firstOrNull { it.species.slug==sp.slug }
            if(old?.locked==true) old else if(old!=null) m.copy(
                item=if(old.lockItem)old.item else m.item, moves=if(old.lockMoves)old.moves else m.moves,
                locked=old.locked,lockMoves=old.lockMoves,lockItem=old.lockItem,uid=old.uid,shiny=old.shiny,nickname=old.nickname,gender=old.gender)
            else m
        }
        require(previous.filter { it.locked || it.lockItem || it.lockMoves }.all { old -> members.any { it.uid==old.uid } })
        val prompt=Catalog.key(request)
        if("distorsion" in prompt) require(members.any { "Trick Room" in it.moves })
        if("autourde" in prompt || "sansremplacer" in prompt || "avecmega" in prompt) {
            val target=Catalog.species.sortedByDescending { it.nameFr.length }.firstOrNull {
                Catalog.key(it.nameFr) in prompt || Catalog.key(it.nameEn) in prompt
            }
            if(target!=null)require(members.any { it.species.slug==target.slug || it.selectedMega?.megaSlug==target.slug })
        }
        val check=RegulationEngine.validateTeam(members,reg)
        require(check.compliance!=Compliance.INVALID) { check.issues.joinToString { it.messageFr } }
        return SavedTeam(id="",name="Proposition · "+reg.shortName,regulationId=reg.id,members=members)
    }
    fun eligible(team:SavedTeam,reg:RegulationRuleset)=team.regulationId==reg.id && team.members.size==6 &&
        RegulationEngine.validateTeam(team.members,reg).isCompliant
    fun instructions(reg:RegulationRuleset):String {
        val species=Catalog.forms.values.filter { f -> !f.species.battleOnly && f.species.category!=SpeciesCategory.MEGA &&
            (if(reg.champions)f.champions else !reg.requireGen9Dex || f.species.inGen9Dex) }
        return buildString {
            appendLine("Génère six membres distincts, noms anglais Showdown. Objets distincts. 4 attaques par membre. Formes initiales avec gemme pour les Méga. Nature en anglais. Ordre PV, Atk, Def, SpA, SpD, Spe.")
            appendLine(reg.toString())
            appendLine(if(reg.champions)"spread = 66 points, 32 maximum par stat. ivs tous à 31. tera vide." else "spread en EV ≤ 252 par stat et 510 en tout. ivs de 0 à 31. tera en anglais si autorisé.")
            appendLine("Espèces et talents disponibles :")
            for(f in species)appendLine(f.species.nameEn+"="+f.species.abilities.joinToString("/"))
            appendLine("Objets : "+Catalog.items.filter { if(reg.champions)it.champions else it.sv }.joinToString { it.en })
        }
    }
}
