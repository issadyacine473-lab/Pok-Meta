package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "PokeApiRepository"

class PokeApiRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val speciesCache = ConcurrentHashMap<String, PokemonSpecies>()
    private var cachedIndex: List<PokedexIndexEntry>? = null

    private val indexCacheFile: File
        get() = File(context.filesDir, "pokeapi_full_index_v1.json")

    private val detailsCacheDir: File
        get() = File(context.filesDir, "pokeapi_species_cache").apply { if (!exists()) mkdirs() }

    /**
     * Loads the full Pokédex index (~1,300+ Pokémon & forms) combining the instant embedded
     * FR/EN competitive catalog with the dynamically fetched & cached PokéAPI index.
     */
    suspend fun loadFullPokedexIndex(): List<PokedexIndexEntry> = withContext(Dispatchers.IO) {
        cachedIndex?.let { return@withContext it }

        val embedded = PokemonDatabase.embeddedIndexEntries()
        val embeddedBySlug = embedded.associateBy { it.slug }

        val previous = readCachedIndexJson()
        val remoteJson = if (previous!=null && System.currentTimeMillis()-indexCacheFile.lastModified()<604800000L) previous
            else fetchRemoteIndexJson()?.takeIf { validIndex(it) }?.also { saveIndexJson(it) } ?: previous
        offline = remoteJson==null || (remoteJson===previous && System.currentTimeMillis()-indexCacheFile.lastModified()>=604800000L)
        if (remoteJson == null) {
            cachedIndex = embedded
            return@withContext embedded
        }

        val merged = mutableListOf<PokedexIndexEntry>()
        merged.addAll(embedded)

        try {
            val root = JSONObject(remoteJson)
            val results = root.optJSONArray("results") ?: JSONArray()
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val slug = item.optString("name").lowercase()
                val url = item.optString("url")
                if (slug.isBlank() || slug in embeddedBySlug) continue
                // Skip non-playable totem/cosmetic pikachu cap duplicates while keeping all Megas & regional forms
                if (slug.contains("-totem") || slug.contains("-gmax")) continue
                val id = extractIdFromUrl(url) ?: continue
                val prettyEn = formatSlugToDisplayName(slug)
                val inferredCategory = inferCategoryFromSlug(slug, id)
                val inGen9 = !slug.contains("-mega") && !slug.contains("-primal")
                merged.add(
                    PokedexIndexEntry(
                        id = id,
                        slug = slug,
                        nameEn = prettyEn,
                        nameFr = prettyEn,
                        types = emptyList(),
                        category = inferredCategory,
                        inGen9Dex = inGen9,
                        isEmbedded = false
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing PokéAPI index JSON", e)
        }

        cachedIndex = merged
        merged
    }

    /**
     * Resolves full species stats, types, abilities, and notable moves — instantly from embedded DB
     * or memory/disk cache, or fetched dynamically from PokéAPI on demand.
     */
    suspend fun getSpeciesDetails(slugOrName: String): PokemonSpecies? = withContext(Dispatchers.IO) {
        PokemonDatabase.findBySlug(slugOrName)?.let { return@withContext it }
        PokemonDatabase.findByName(slugOrName)?.let { return@withContext it }

        val cleanSlug = slugOrName.trim().lowercase().replace(" ", "-")
        speciesCache[cleanSlug]?.let { return@withContext it }

        val diskFile = File(detailsCacheDir, "${cleanSlug.replace(Regex("[^a-z0-9_-]"), "_")}.json")
        val resolved = cachedSpecies(cleanSlug) ?: run {
            val raw = fetchSpeciesDetailJson(cleanSlug) ?: return@withContext null
            val parsed = parseSpeciesDetailJson(raw,cleanSlug) ?: return@withContext null
            runCatching { val tmp = File.createTempFile("pkm",".tmp",detailsCacheDir); tmp.writeText(raw); tmp.renameTo(diskFile) }
            parsed
        }
        Catalog.register(resolved)
        speciesCache[cleanSlug] = resolved
        resolved
    }

    fun cachedSpecies(slug: String): PokemonSpecies? {
        if (!slug.matches(Regex("[a-z0-9_-]+"))) return null
        return runCatching { parseSpeciesDetailJson(File(detailsCacheDir,"$slug.json").readText(),slug) }.getOrNull()
    }

    @Volatile var offline = false
        private set
    fun retry() { cachedIndex = null }
    private fun validIndex(raw: String) = runCatching {
        val root = JSONObject(raw)
        root.getJSONArray("results").length() == root.getInt("count") && root.getInt("count") > 1000
    }.getOrDefault(false)
    private fun readCachedIndexJson(): String? {
        return try {
            if (indexCacheFile.exists() && indexCacheFile.length() > 1000) {
                indexCacheFile.readText().takeIf { validIndex(it) }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun saveIndexJson(json: String) {
        runCatching { indexCacheFile.writeText(json) }
    }

    private fun fetchRemoteIndexJson(): String? {
        return try {
            val req = Request.Builder()
                .url("https://pokeapi.co/api/v2/pokemon?limit=10000")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "PokéAPI index fetch unavailable (offline fallback active): ${e.message}")
            null
        }
    }

    private fun fetchSpeciesDetailJson(slug: String): String? {
        return try {
            val req = Request.Builder()
                .url("https://pokeapi.co/api/v2/pokemon/$slug")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "PokéAPI detail fetch failed for $slug: ${e.message}")
            null
        }
    }

    private fun parseSpeciesDetailJson(raw: String, slug: String): PokemonSpecies? {
        return try {
            val json = JSONObject(raw)
            val id = json.getInt("id")
            require(id>0 && json.getString("name")==slug)
            val typesArr = json.optJSONArray("types") ?: JSONArray()
            val types = (0 until typesArr.length()).mapNotNull { i ->
                val typeName = typesArr.optJSONObject(i)
                    ?.optJSONObject("type")
                    ?.optString("name")
                typeName?.let { PokemonType.fromString(it) }
            }.also { require(it.size in 1..2) }

            val statsMap = mutableMapOf<String, Int>()
            val statsArr = json.optJSONArray("stats") ?: JSONArray()
            for (i in 0 until statsArr.length()) {
                val st = statsArr.optJSONObject(i) ?: continue
                val name = st.optJSONObject("stat")?.optString("name") ?: continue
                statsMap[name] = st.getInt("base_stat").also { require(it in 1..255) }
            }
            val baseStats = BaseStats(
                hp = statsMap["hp"] ?: return null,
                atk = statsMap["attack"] ?: return null,
                def = statsMap["defense"] ?: return null,
                spa = statsMap["special-attack"] ?: return null,
                spd = statsMap["special-defense"] ?: return null,
                spe = statsMap["speed"] ?: return null
            )

            val abilitiesArr = json.optJSONArray("abilities") ?: JSONArray()
            val abilities = (0 until abilitiesArr.length()).mapNotNull { i ->
                abilitiesArr.optJSONObject(i)
                    ?.optJSONObject("ability")
                    ?.optString("name")
                    ?.let(::formatSlugToDisplayName)
            }.distinct().also { require(it.isNotEmpty()) }

            val movesArr = json.optJSONArray("moves") ?: JSONArray()
            val knownMoves = mutableListOf<String>()
            for (i in 0 until movesArr.length()) {
                val mvSlug = movesArr.optJSONObject(i)
                    ?.optJSONObject("move")
                    ?.optString("name") ?: continue
                PokemonDatabase.findMove(mvSlug)?.let { knownMoves.add(it.nameEn) }

            }
            val displayName = formatSlugToDisplayName(slug)
            val category = inferCategoryFromSlug(slug, id)
            val baseKey = json.getJSONObject("species").getString("name")

            PokemonSpecies(
                id = id,
                slug = slug,
                showdownName = displayName,
                nameEn = displayName,
                nameFr = displayName,
                types = types,
                baseStats = baseStats,
                abilities = abilities,
                notableMoves = knownMoves.distinct(),
                category = category,
                baseSpeciesKey = baseKey,
                inGen9Dex = !slug.contains("-mega") && !slug.contains("-primal"),
                isFromRemoteApi = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse species detail for $slug", e)
            null
        }
    }

    private fun extractIdFromUrl(url: String): Int? =
        url.trimEnd('/').substringAfterLast('/').toIntOrNull()

    private fun formatSlugToDisplayName(slug: String): String =
        slug.split("-").joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }

    private fun inferCategoryFromSlug(slug: String, id: Int): SpeciesCategory = when {
        slug.contains("-mega") -> SpeciesCategory.MEGA
        slug in RESTRICTED_SLUGS -> SpeciesCategory.RESTRICTED
        slug in MYTHICAL_SLUGS -> SpeciesCategory.MYTHICAL
        slug.startsWith("iron-") || slug in PARADOX_SLUGS -> SpeciesCategory.PARADOX
        id in SUB_LEGENDARY_IDS -> SpeciesCategory.SUB_LEGENDARY
        else -> SpeciesCategory.NORMAL
    }

    companion object {
        private val RESTRICTED_SLUGS = setOf(
            "mewtwo", "lugia", "ho-oh", "kyogre", "groudon", "rayquaza",
            "dialga", "dialga-origin", "palkia", "palkia-origin", "giratina-altered", "giratina-origin",
            "reshiram", "zekrom", "kyurem-white", "kyurem-black", "xerneas", "yveltal", "zygarde",
            "cosmog", "cosmoem", "solgaleo", "lunala", "necrozma", "necrozma-dusk", "necrozma-dawn",
            "zacian", "zacian-crowned", "zamazenta", "zamazenta-crowned", "eternatus",
            "calyrex", "calyrex-ice", "calyrex-shadow", "koraidon", "miraidon", "terapagos"
        )
        private val MYTHICAL_SLUGS = setOf(
            "mew", "celebi", "jirachi", "deoxys-normal", "deoxys-attack", "deoxys-defense", "deoxys-speed",
            "phione", "manaphy", "darkrai", "shaymin-land", "shaymin-sky", "arceus", "victini",
            "keldeo-ordinary", "meloetta-aria", "genesect", "diancie", "hoopa", "volcanion",
            "magearna", "marshadow", "zeraora", "meltan", "melmetal", "zarude", "pecharunt"
        )
        private val PARADOX_SLUGS = setOf(
            "great-tusk", "scream-tail", "brute-bonnet", "flutter-mane", "slither-wing", "sandy-shocks",
            "roaring-moon", "walking-wake", "gouging-fire", "raging-bolt"
        )
        private val SUB_LEGENDARY_IDS = setOf(
            144, 145, 146, 243, 244, 245, 377, 378, 379, 380, 381,
            480, 481, 482, 485, 486, 488, 638, 639, 640, 641, 642, 645, 646,
            785, 786, 787, 788, 891, 892, 894, 895, 896, 897, 905,
            1001, 1002, 1003, 1004, 1014, 1015, 1016, 1017
        )
    }
}
