package com.example.data

import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Session(val teams: List<SavedTeam> = emptyList(), val draft: SavedTeam? = null) {
    fun save(team: SavedTeam, copy: Boolean): Session {
        val existing = teams.any { it.id == team.id && !it.id.startsWith("preset_") }
        val saved = team.copy(id = if (copy || !existing) UUID.randomUUID().toString() else team.id,
            modifiedAt = System.currentTimeMillis())
        return Session(listOf(saved) + teams.filterNot { it.id == saved.id }, saved)
    }
}

object TeamCodec {
    private fun JSONArray.strings() = List(length()) { getString(it) }
    private fun JSONObject.stats(key: String, max: Int): StatSpread {
        val a = getJSONArray(key)
        require(a.length() == 6)
        return List(6) { a.getInt(it).also { v -> require(v in 0..max) } }.spread()
    }
    private fun snapshot(s: PokemonSpecies) = JSONObject().apply {
        put("id", s.id); put("base", s.baseSpeciesKey); put("name", s.nameEn)
        put("fr", s.nameFr); put("showdown", s.showdownName)
        put("types", JSONArray(s.types.map { it.id }))
        put("abilities", JSONArray(s.abilities)); put("category", s.category.name)
        put("notable",JSONArray(s.notableMoves)); put("sv",s.inGen9Dex)
        put("requires",s.requiredItem); put("battleOnly",s.battleOnly)
        s.megaForm?.let { m -> put("mega",JSONObject().apply {
            put("slug",m.megaSlug); put("id",m.megaId); put("en",m.nameEn); put("fr",m.nameFr)
            put("stone",m.megaStone); put("types",JSONArray(m.types.map { it.id })); put("ability",m.ability)
            with(m.baseStats) { put("stats",JSONArray(listOf(hp,atk,def,spa,spd,spe))) }
        }) }
        put("dex", s.dexNumber); put("gen", s.generation)
        with(s.baseStats) { put("stats", JSONArray(listOf(hp, atk, def, spa, spd, spe))) }
    }
    private fun restore(slug: String, j: JSONObject): PokemonSpecies {
        val b = j.stats("stats", 255)
        require(b.values().all { it > 0 } && j.getInt("id") > 0)
        val types = j.getJSONArray("types").strings().map { requireNotNull(PokemonType.fromString(it)) }
        require(types.size in 1..2)
        return PokemonSpecies(j.getInt("id"), slug, j.getString("showdown"), j.getString("name"),
            j.getString("fr"), types, BaseStats(b.hp,b.atk,b.def,b.spa,b.spd,b.spe),
            j.getJSONArray("abilities").strings(), category = SpeciesCategory.valueOf(j.getString("category")),
            baseSpeciesKey = j.getString("base"), isFromRemoteApi = true,
            notableMoves=j.optJSONArray("notable")?.strings().orEmpty(), inGen9Dex=j.optBoolean("sv"),
            requiredItem=j.optString("requires"), battleOnly=j.optBoolean("battleOnly"),
            megaForm=j.optJSONObject("mega")?.let { m ->
                val v=m.stats("stats",255)
                require(v.values().all { it>0 })
                MegaFormInfo(m.getString("slug"),m.getInt("id"),m.getString("fr"),m.getString("en"),
                    m.getString("stone"),m.getJSONArray("types").strings().map { requireNotNull(PokemonType.fromString(it)) },
                    BaseStats(v.hp,v.atk,v.def,v.spa,v.spd,v.spe),m.getString("ability"))
            }, dexNumber = j.getInt("dex"), generation = j.getInt("gen"))
    }

    fun encode(t: SavedTeam) = JSONObject().apply {
        put("v", 2); put("id", t.id); put("name", t.name); put("regulationId", t.regulationId)
        put("archetypeTag", t.archetypeTag); put("modifiedAt", t.modifiedAt); put("custom", t.customRules)
        put("members", JSONArray(t.members.map { m -> JSONObject().apply {
            put("uid", m.uid); put("slug", m.species.slug); put("snapshot", snapshot(m.species))
            put("item", m.item); put("ability", m.ability); put("level", m.level)
            put("nature", m.nature.nameEn); put("teraType", m.teraType.id)
            put("evs", JSONArray(m.evs.values())); put("ivs", JSONArray(m.ivs.values()))
            put("points", JSONArray(m.points.values())); put("moves", JSONArray(m.moves))
            put("nickname", m.nickname); put("gender", m.gender); put("shiny", m.shiny)
            put("mega", m.simulateMega); put("tera", m.simulateTera)
            put("locked", m.locked); put("lockItem", m.lockItem); put("lockMoves", m.lockMoves)
        } }))
    }
    fun decode(j: JSONObject, lookup: (String) -> PokemonSpecies? = { null }): SavedTeam {
        require(j.optInt("v", 1) in 1..2)
        val a = j.getJSONArray("members")
        require(a.length() <= 6)
        val members = List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val slug = o.getString("slug")
            val s = PokemonDatabase.findBySlug(slug) ?: lookup(slug)
                ?: o.optJSONObject("snapshot")?.let { restore(slug, it) }
                ?: error("Fiche manquante : $slug")
            TeamMember(
                uid = o.optString("uid").ifBlank { UUID.randomUUID().toString() },
                species = s, item = o.getString("item"), ability = o.getString("ability"),
                level = o.getInt("level").also { require(it in 1..100) },
                nature = Nature.entries.first { it.nameEn == o.getString("nature") },
                teraType = requireNotNull(PokemonType.fromString(o.getString("teraType"))),
                evs = o.stats("evs",255), ivs = o.stats("ivs",31),
                points = if (o.has("points")) o.stats("points",32) else StatSpread(),
                moves = o.getJSONArray("moves").strings().also { require(it.size <= 4) },
                nickname = o.optString("nickname"), gender = o.optString("gender"), shiny = o.optBoolean("shiny"),
                simulateMega = o.optBoolean("mega"), simulateTera = o.optBoolean("tera"),
                locked = o.optBoolean("locked"), lockItem = o.optBoolean("lockItem"), lockMoves = o.optBoolean("lockMoves"))
        }
        require(members.distinctBy { it.uid }.size == members.size)
        return SavedTeam(j.optString("id").ifBlank { UUID.randomUUID().toString() }, j.getString("name"),
            j.getString("regulationId"), j.optString("archetypeTag","Custom"), members,
            j.optLong("modifiedAt",0), j.optString("custom").ifBlank { null })
    }
    fun migrate(raw: String, lookup: (String) -> PokemonSpecies? = { null }): List<SavedTeam> {
        val a = JSONArray(raw)
        return List(a.length()) { decode(a.getJSONObject(it), lookup) }
            .also { teams -> require(teams.distinctBy { it.id }.size == teams.size) }
    }
    fun session(value: Session) = JSONObject().apply {
        put("schema", 2); put("teams", JSONArray(value.teams.map(::encode)))
        value.draft?.let { put("draft", encode(it)) }
    }.toString()
    fun readSession(raw: String): Session {
        val j = JSONObject(raw)
        require(j.getInt("schema") == 2)
        return Session(migrate(j.getJSONArray("teams").toString()), j.optJSONObject("draft")?.let { decode(it) })
    }
}
