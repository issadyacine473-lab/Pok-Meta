package com.example.engine

import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import com.example.data.PokemonDatabase
import com.example.data.RegulationsCatalog
import com.example.data.TeamStorageRepository
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.StringReader

/** External shares are untrusted, unlike the library written by TeamStorageRepository. */
internal object TeamShareReader {
    private const val MAX_INPUT = 128 * 1024
    private val prefixes = listOf("pokemeta://team?code=", "emeraldnav://team?code=")
    private val urlCode = Regex("[A-Za-z0-9_-]+={0,2}")
    private val slugPattern = Regex("[a-z0-9][a-z0-9-]{0,79}")

    private fun code(input: String, allowBare: Boolean): String? {
        if (input.length !in 1..MAX_INPUT) return null
        val prefix = prefixes.firstOrNull { input.startsWith(it, ignoreCase = true) }
        val value = when {
            prefix != null -> input.drop(prefix.length)
            allowBare -> input
            else -> return null
        }
        return value.takeIf { urlCode.matches(it) }
    }

    fun isLink(input: String) = code(input, allowBare = false) != null

    fun decode(input: String): Triple<String, String, List<TeamMember>>? {
        if (input.length > MAX_INPUT) return null
        val encoded = code(input.trim(), allowBare = true) ?: return null
        return try {
            val text = Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP)
                .decodeToString(throwOnInvalidSequence = true)
            val root = JsonReader(StringReader(text)).use { reader ->
                val result = reader.readValue(0) as JSONObject
                require(reader.peek() == JsonToken.END_DOCUMENT)
                result
            }
            require(root.int("v", 1) in 1..2)
            val name = root.text("n", "Équipe partagée")
            val regulation = root.text("r", RegulationsCatalog.DEFAULT_REGULATION_ID)
            require(RegulationsCatalog.ALL_PRESETS.any { it.id == regulation })
            val roster = root.getJSONArray("p")
            require(roster.length() in 1..6)
            Triple(name, regulation, List(roster.length()) { member(roster.getJSONObject(it)) })
        } catch (_: Exception) {
            // Neither log the payload nor return a partially parsed team.
            null
        }
    }

    // Bound nesting before allocating the tree, including for fields we don't use.
    private fun JsonReader.readValue(depth: Int): Any {
        require(depth <= 8)
        return when (peek()) {
            JsonToken.BEGIN_OBJECT -> {
                beginObject()
                val obj = JSONObject()
                while (hasNext()) {
                    val key = nextName()
                    require(key.length in 1..40 && obj.length() < 48 && !obj.has(key))
                    obj.put(key, readValue(depth + 1))
                }
                endObject()
                obj
            }
            JsonToken.BEGIN_ARRAY -> {
                beginArray()
                val array = JSONArray()
                while (hasNext()) {
                    require(array.length() < 1024)
                    array.put(readValue(depth + 1))
                }
                endArray()
                array
            }
            JsonToken.STRING -> nextString().also { value ->
                require(value.length <= 160 && value.none { it.isISOControl() || it in '\u2028'..'\u202e' || it in '\u2066'..'\u2069' })
            }
            JsonToken.BOOLEAN -> nextBoolean()
            JsonToken.NUMBER -> {
                val value = nextString()
                require(value.length <= 24)
                value.toIntOrNull() ?: value.toDouble().also { require(it.isFinite()) }
            }
            else -> error("Invalid share field")
        }
    }

    private fun JSONObject.text(key: String, fallback: String = "") = if (has(key)) get(key) as String else fallback
    private fun JSONObject.int(key: String, fallback: Int) = if (has(key)) get(key) as Int else fallback
    private fun JSONObject.flag(key: String) = has(key) && get(key) as Boolean

    private fun JSONObject.strings(key: String, max: Int): List<String>? {
        if (!has(key)) return null
        val array = getJSONArray(key)
        require(array.length() <= max)
        return List(array.length()) { array.get(it) as String }
    }

    private fun JSONObject.spread(key: String, range: IntRange): StatSpread? {
        if (!has(key)) return null
        val array = getJSONArray(key)
        require(array.length() == 6)
        fun stat(i: Int) = (array.get(i) as Int).also { require(it in range) }
        return StatSpread(stat(0), stat(1), stat(2), stat(3), stat(4), stat(5))
    }

    private fun member(o: JSONObject): TeamMember {
        val slug = o.text("s")
        require(slugPattern.matches(slug))
        val species = PokemonDatabase.findBySlug(slug) ?: snapshot(slug, o.getJSONObject("snap"))
        val gender = o.text("g")
        val level = o.int("l", 50)
        val index = o.int("mi", 0)
        require(gender in listOf("", "M", "F", "N") && level in 1..100)
        require(index == 0 || index in species.megaForms.indices)
        return TeamMember(
            species = species, nickname = o.text("nk"), gender = gender, isShiny = o.flag("sh"),
            item = o.text("i"), ability = o.text("a", species.abilities.firstOrNull().orEmpty()),
            level = level, teraType = PokemonType.fromString(o.text("t")) ?: species.types.first(),
            nature = Nature.fromString(o.text("na")),
            evs = o.spread("e", 0..252) ?: StatSpread.ZERO_EVS,
            spSpread = o.spread("sp", 0..32),
            ivs = o.spread("iv", 0..31) ?: StatSpread.PERFECT_IVS,
            moves = o.strings("m", 4)?.filter(String::isNotBlank) ?: species.notableMoves.take(4),
            simulateTera = o.flag("st"), simulateMega = o.flag("sm"), selectedMegaIndex = index
        )
    }

    private fun validateForm(form: JSONObject, idKey: String) {
        require(form.int(idKey, 0) in 1..99999)
        val types = requireNotNull(form.strings("types", 2))
        require(types.isNotEmpty() && types.all { PokemonType.fromString(it) != null })
        requireNotNull(form.spread("baseStats", 1..255))
        form.text("nameEn")
        form.text("nameFr")
    }

    private fun snapshot(slug: String, data: JSONObject): PokemonSpecies {
        require(data.text("slug") == slug)
        validateForm(data, "id")
        data.text("showdownName")
        data.text("baseSpeciesKey")
        data.strings("abilities", 8)
        data.strings("notableMoves", 1024)
        data.strings("learnset", 1024)
        if (data.has("megaForms")) {
            val forms = data.getJSONArray("megaForms")
            require(forms.length() <= 4)
            repeat(forms.length()) {
                val form = forms.getJSONObject(it)
                require(slugPattern.matches(form.text("megaSlug")))
                validateForm(form, "megaId")
                form.text("megaStone")
                form.text("ability")
            }
        }
        val result = requireNotNull(TeamStorageRepository.deserializeSpeciesSnapshot(data))
        require(result.weightKg in 0.0..10000.0 && result.generation in 0..10)
        // Offline snapshots can be displayed but cannot certify their own data.
        return result.copy(isFromRemoteApi = true, isDataComplete = false, isLearnsetComplete = false)
    }
}
