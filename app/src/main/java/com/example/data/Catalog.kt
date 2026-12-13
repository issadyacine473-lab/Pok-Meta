package com.example.data

import com.example.model.*
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

/** Versioned snapshots live in the APK as Java resources. No network on lookup. */
object Catalog {
    const val VERSION = "PS-bbd68c4 / PokéAPI-8ad6465"
    private val punctuation = Regex("[^a-z0-9]")
    fun key(s: String): String = punctuation.replace(Normalizer.normalize(
        s.lowercase().replace("œ","oe").replace("♀","f").replace("♂","m"), Normalizer.Form.NFD), "")
    private fun rows(name: String) = requireNotNull(javaClass.getResourceAsStream("/pokemeta/$name.tsv"))
        .bufferedReader().useLines { lines -> lines.filter { it.isNotBlank() }.map { it.split('\t') }.toList() }
    data class Entry(val id: String, val en: String, val fr: String, val sv: Boolean, val champions: Boolean, val effect: String)
    private fun entry(r: List<String>) = Entry(r[0],r[1],r[2],r[3]=="1",r[4]=="1",r[5])
    private fun aliases(values: Collection<Entry>) = values.flatMap { listOf(key(it.fr) to it, it.id to it) }.toMap() +
        values.associateBy { key(it.en) }
    val items by lazy { rows("items").map(::entry) }
    val abilities by lazy { rows("abilities").map(::entry) }
    private val itemMap by lazy { aliases(items) }
    private val abilityMap by lazy { aliases(abilities) }
    fun item(raw: String) = itemMap[key(raw)]
    fun ability(raw: String) = abilityMap[key(raw)]
    fun knownItem(raw: String) = item(raw) != null

    private val moveRows by lazy { rows("moves").associateBy { it[0] } }
    fun moves(legacy: List<MoveData>, champions: Boolean): List<MoveData> {
        val tags = legacy.associateBy { key(it.nameEn) }
        return moveRows.values.map { r ->
            val old = tags[r[0]]
            val t = requireNotNull(PokemonType.fromString(r[7]))
            val cat = MoveCategory.valueOf(r[8].uppercase())
            fun override(base: Int, special: Int) = if (champions) r[special].ifBlank { r[base] } else r[base]
            (old ?: MoveData(r[6], r[1], r[2], t, cat)).copy(id = r[6], nameEn = r[1], nameFr = r[2],
                type = t, category = cat, power = override(9,17).toInt(), priority = r[10].toInt(),
                pp = override(11,19).toInt().coerceAtMost(if (champions) 20 else 99),
                accuracy = override(12,18).toIntOrNull(), target = r[13], contact = r[14]=="1",
                hits = r[15], variablePower = r[16]=="1", effect = r[5], generation = r.getOrNull(20)?.toIntOrNull() ?: 0)
        }
    }
    private val championMoves by lazy { moves(PokemonDatabase.MOVES,true).associateBy { key(it.nameEn) } }
    fun move(raw: String, reg: RegulationRuleset): MoveData? {
        val m = PokemonDatabase.findMove(raw) ?: return null
        return if (reg.champions) championMoves[key(m.nameEn)] else m
    }
    data class Form(val species: PokemonSpecies, val tier: String, val champions: Boolean,
        val svMoves: Set<String>, val champMoves: Set<String>, val requiredMove: String)
    private fun parse(r: List<String>): Form {
        val b = r[8].split(',').map { it.toInt() }
        val s = PokemonSpecies(r[1].toInt(), r[2], r[5], r[5], r[6],
            r[7].split(',').map { requireNotNull(PokemonType.fromString(it)) },
            BaseStats(b[0],b[1],b[2],b[3],b[4],b[5]), r[9].split(','),
            category = SpeciesCategory.valueOf(r[10]), baseSpeciesKey = r[4], inGen9Dex = r[15]=="1",
            dexNumber = r[3].toInt(), generation = r[11].toInt(), catalogKey = r[0],
            requiredItem = r[12], battleOnly = r[13]=="1")
        return Form(s,r[14],r[16]=="1",r[17].split(',').toSet()-"",r[18].split(',').toSet()-"",r[19])
    }
    val forms by lazy { rows("species").map(::parse).associateBy { it.species.catalogKey } }
    private val megas by lazy { forms.values.map { it.species }.filter { it.category == SpeciesCategory.MEGA }.groupBy { it.baseSpeciesKey } }
    fun mega(s: PokemonSpecies, item: String): MegaFormInfo? {
        val m = megas[s.baseSpeciesKey]?.firstOrNull { key(it.requiredItem) == key(item) } ?: return null
        return MegaFormInfo(m.slug,m.id,m.nameFr,m.nameEn,m.requiredItem,m.types,m.baseStats,m.abilities.first())
    }
    val species by lazy { forms.values.map { it.species }.map { s ->
        val first = megas[s.baseSpeciesKey]?.firstOrNull()
        if (first == null || s.slug != s.baseSpeciesKey) s else s.copy(megaForm = mega(s,first.requiredItem))
    } }
    private val byName by lazy { species.flatMap { s -> listOf(s.nameFr,s.slug,s.nameEn).map { key(it) to s } }.toMap() +
        species.associateBy { it.catalogKey } }
    private val dynamic = ConcurrentHashMap<String,PokemonSpecies>()
    fun register(s: PokemonSpecies) { dynamic[key(s.slug)] = s }
    fun resolve(name: String): PokemonSpecies? = byName[key(name)] ?: dynamic[key(name)]
    fun learnable(s: PokemonSpecies, raw: String, reg: RegulationRuleset): Boolean? {
        val f = forms[s.catalogKey] ?: return null
        val m = move(raw,reg) ?: return null
        val id = key(m.nameEn)
        if (reg.bannedMoves.any { key(it) == id || PokemonDatabase.findMove(it)?.id == m.id }) return false
        val list = if (reg.champions) f.champMoves else f.svMoves
        if (list.isEmpty()) return null
        if(!reg.champions && !reg.requireGen9Dex && !s.inGen9Dex)return null
        if (reg.champions && !f.champions || !reg.champions && !s.inGen9Dex) return false
        if (moveRows[id]?.get(if (reg.champions) 4 else 3) != "1") return false
        return if (id in list) true else if (reg.champions) false else null
    }
    private val search by lazy { species.associate { s -> s.slug to (
        listOf(s.nameFr,s.nameEn,s.slug,"gen"+s.generation,"génération"+s.generation) +
            s.types.flatMap { listOf(it.nameFr,it.nameEn) } +
            s.abilities.flatMap { listOf(it,ability(it)?.fr.orEmpty()) }
        ).joinToString("|") { key(it) } } }
    fun matches(entry: PokedexIndexEntry, q: String): Boolean {
        if (q.isEmpty()) return true
        val s = resolve(entry.slug)
        return if (q.toIntOrNull()!=null) q.toInt()==(s?.dexNumber ?: entry.id)
        else search[entry.slug]?.contains(q) ?: key(entry.nameEn).contains(q)
    }
}
