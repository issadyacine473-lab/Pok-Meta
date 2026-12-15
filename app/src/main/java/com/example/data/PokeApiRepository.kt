package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
        get() = File(context.filesDir, "pokeapi_full_index_v2.json")

    private val detailsCacheDir: File
        get() = File(context.filesDir, "pokeapi_species_cache_v2").apply { if (!exists()) mkdirs() }

    private val moveCacheDir: File
        get() = File(context.filesDir, "pokeapi_move_cache_v1").apply { if (!exists()) mkdirs() }

    /**
     * Fetches and registers real PokéAPI move metadata (type, power, accuracy, category, priority, FR name)
     * into [MoveCatalog] for any move not already present, returning true if at least one move was newly added.
     */
    suspend fun ensureMovesRegistered(moveNames: Collection<String>): Boolean = withContext(Dispatchers.IO) {
        var addedAny = false
        for (raw in moveNames) {
            if (raw.isBlank() || MoveCatalog.findMove(raw) != null) continue
            val slug = normalizeSlugQuery(raw)
            if (slug.isBlank()) continue
            val diskFile = File(moveCacheDir, "${slug.replace(Regex("[^a-z0-9_-]"), "_")}.json")
            var parsed: MoveData? = null
            if (diskFile.exists() && diskFile.length() > 30) {
                val cachedRaw = runCatching { diskFile.readText() }.getOrNull()
                if (cachedRaw != null) {
                    parsed = parseMoveDetailJson(cachedRaw, slug)
                }
                if (parsed == null) {
                    runCatching { diskFile.delete() }
                }
            }
            if (parsed == null) {
                val fetched = fetchWithRetry("https://pokeapi.co/api/v2/move/$slug", maxAttempts = 1)
                if (fetched != null) {
                    parsed = parseMoveDetailJson(fetched, slug)
                    if (parsed != null) {
                        runCatching { diskFile.writeText(fetched) }
                    }
                }
            }
            parsed?.let { moveData ->
                MoveCatalog.registerDynamicMove(moveData)
                addedAny = true
            }
        }
        addedAny
    }

    private fun parseMoveDetailJson(raw: String, slug: String): MoveData? = try {
        val obj = JSONObject(raw)
        val typeName = obj.optJSONObject("type")?.optString("name").orEmpty()
        val type = PokemonType.fromString(typeName) ?: PokemonType.NORMAL
        val damageClass = obj.optJSONObject("damage_class")?.optString("name").orEmpty().lowercase()
        val category = when (damageClass) {
            "physical" -> MoveCategory.PHYSICAL
            "special" -> MoveCategory.SPECIAL
            else -> MoveCategory.STATUS
        }
        val power = if (obj.isNull("power")) 0 else obj.optInt("power", 0).coerceAtLeast(0)
        val accuracy = if (obj.isNull("accuracy")) 100 else obj.optInt("accuracy", 100).coerceIn(1, 100)
        val pp = if (obj.isNull("pp")) 15 else obj.optInt("pp", 15).coerceAtLeast(1)
        val priority = obj.optInt("priority", 0)
        val namesArr = obj.optJSONArray("names")
        var nameEn = formatSlugToDisplayName(slug)
        var nameFr = nameEn
        if (namesArr != null) {
            for (i in 0 until namesArr.length()) {
                val n = namesArr.optJSONObject(i) ?: continue
                val lang = n.optJSONObject("language")?.optString("name")
                val value = n.optString("name").takeIf { it.isNotBlank() } ?: continue
                if (lang == "en") nameEn = value
                if (lang == "fr") nameFr = value
            }
        }
        val targetName = obj.optJSONObject("target")?.optString("name").orEmpty()
        val isSpread = targetName == "all-opponents" || targetName == "all-other-pokemon"
        MoveData(
            id = slug,
            nameEn = nameEn,
            nameFr = nameFr,
            type = type,
            category = category,
            power = power,
            accuracy = accuracy,
            pp = pp,
            priority = priority,
            isSpread = isSpread
        )
    } catch (_: Exception) {
        null
    }

    /**
     * Loads the full Pokédex index (~1,300+ Pokémon & forms) combining the instant embedded
     * FR/EN competitive catalog with the dynamically fetched & cached PokéAPI index.
     */
    suspend fun loadFullPokedexIndex(): List<PokedexIndexEntry> = withContext(Dispatchers.IO) {
        cachedIndex?.let { return@withContext it }

        val embedded = PokemonDatabase.embeddedIndexEntries()
        val embeddedBySlug = embedded.associateBy { it.slug }

        var remoteJson = readCachedIndexJson()
        if (remoteJson != null && runCatching { JSONObject(remoteJson).optJSONArray("results")?.length() ?: 0 }.getOrDefault(0) <= 0) {
            runCatching { indexCacheFile.delete() }
            remoteJson = null
        }
        if (remoteJson == null) {
            remoteJson = fetchRemoteIndexJson()?.also { saveIndexJson(it) }
        }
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
                        abilities = emptyList(),
                        category = inferredCategory,
                        inGen9Dex = inGen9,
                        generation = CanonicalSpeciesKey.inferGeneration(id, slug),
                        isEmbedded = false
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing PokéAPI index JSON", e)
            runCatching { indexCacheFile.delete() }
        }

        cachedIndex = merged
        merged
    }

    /**
     * Resolves full species stats, types, abilities, full learnset, and French name —
     * from embedded DB, memory/disk cache, or PokéAPI on demand.
     * NEVER substitutes fake stats (75) or fake fallback moves (Protect/Rest).
     */
    suspend fun getSpeciesDetails(slugOrName: String): PokemonSpecies? = withContext(Dispatchers.IO) {
        PokemonDatabase.findBySlugOrName(slugOrName)?.let { return@withContext it }

        val cleanSlug = normalizeSlugQuery(slugOrName)
        if (cleanSlug.isBlank()) return@withContext null
        speciesCache[cleanSlug]?.let { return@withContext it }

        val diskFile = File(detailsCacheDir, "${cleanSlug.replace(Regex("[^a-z0-9_-]"), "_")}.json")
        if (diskFile.exists() && diskFile.length() > 50) {
            val cachedRaw = runCatching { diskFile.readText() }.getOrNull()
            val cachedParsed = cachedRaw?.let { parseSpeciesDetailJson(it, cleanSlug) }
            if (cachedParsed != null) {
                speciesCache[cleanSlug] = cachedParsed
                return@withContext cachedParsed
            }
            runCatching { diskFile.delete() }
        }

        val fetched = fetchSpeciesDetailJsonWithRetry(cleanSlug) ?: return@withContext null
        val enriched = enrichWithFrenchNameIfOnline(fetched, cleanSlug)
        val parsed = parseSpeciesDetailJson(enriched, cleanSlug) ?: return@withContext null
        runCatching { diskFile.writeText(enriched) }
        speciesCache[cleanSlug] = parsed
        parsed
    }

    /**
     * Synchronous lookup against embedded DB + memory/disk cache (used by Showdown parser offline).
     */
    fun findCachedSpeciesSync(slugOrName: String): PokemonSpecies? {
        PokemonDatabase.findBySlugOrName(slugOrName)?.let { return it }
        val cleanSlug = normalizeSlugQuery(slugOrName)
        if (cleanSlug.isBlank()) return null
        speciesCache[cleanSlug]?.let { return it }
        val diskFile = File(detailsCacheDir, "${cleanSlug.replace(Regex("[^a-z0-9_-]"), "_")}.json")
        if (diskFile.exists() && diskFile.length() > 50) {
            val raw = runCatching { diskFile.readText() }.getOrNull() ?: return null
            return parseSpeciesDetailJson(raw, cleanSlug)?.also { speciesCache[cleanSlug] = it }
        }
        return null
    }

    private fun normalizeSlugQuery(raw: String): String = raw.trim().lowercase()
        .replace("é", "e").replace("è", "e").replace("ê", "e")
        .replace("à", "a").replace("â", "a").replace("î", "i")
        .replace("ô", "o").replace("û", "u").replace("ç", "c")
        .replace(".", "").replace("'", "")
        .replace(Regex("\\s+"), "-")

    private fun readCachedIndexJson(): String? = try {
        if (indexCacheFile.exists() && indexCacheFile.length() > 1000) indexCacheFile.readText() else null
    } catch (_: Exception) {
        null
    }

    private fun saveIndexJson(json: String) {
        runCatching { indexCacheFile.writeText(json) }
    }

    private suspend fun fetchRemoteIndexJson(): String? = fetchWithRetry("https://pokeapi.co/api/v2/pokemon?limit=1400")

    private suspend fun fetchSpeciesDetailJsonWithRetry(slug: String): String? =
        fetchWithRetry("https://pokeapi.co/api/v2/pokemon/$slug")

    private suspend fun fetchWithRetry(url: String, maxAttempts: Int = 2): String? {
        var attempt = 0
        while (attempt < maxAttempts) {
            attempt++
            try {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        return resp.body?.string()
                    }
                    if (resp.code == 404) return null
                }
            } catch (e: Exception) {
                Log.w(TAG, "Fetch attempt $attempt failed for $url: ${e.message}")
            }
            if (attempt < maxAttempts) delay(350L * attempt)
        }
        return null
    }

    private suspend fun enrichWithFrenchNameIfOnline(pokemonJson: String, slug: String): String {
        return try {
            val obj = JSONObject(pokemonJson)
            val speciesUrl = obj.optJSONObject("species")?.optString("url").orEmpty()
            if (speciesUrl.isBlank()) return pokemonJson
            val speciesRaw = fetchWithRetry(speciesUrl, maxAttempts = 1) ?: return pokemonJson
            val speciesObj = JSONObject(speciesRaw)
            val namesArr = speciesObj.optJSONArray("names") ?: return pokemonJson
            var frName: String? = null
            for (i in 0 until namesArr.length()) {
                val entry = namesArr.optJSONObject(i) ?: continue
                if (entry.optJSONObject("language")?.optString("name") == "fr") {
                    frName = entry.optString("name").takeIf { it.isNotBlank() }
                    break
                }
            }
            if (!frName.isNullOrBlank()) {
                val suffix = extractFormSuffixFr(slug)
                obj.put("_pokemeta_name_fr", if (suffix.isNotBlank()) "$frName $suffix" else frName)
            }
            obj.toString()
        } catch (_: Exception) {
            pokemonJson
        }
    }

    private fun extractFormSuffixFr(slug: String): String = when {
        slug.contains("-mega-x") -> "(Méga-X)"
        slug.contains("-mega-y") -> "(Méga-Y)"
        slug.contains("-mega") -> "(Méga)"
        slug.contains("-alola") -> "(Alola)"
        slug.contains("-galar") -> "(Galar)"
        slug.contains("-hisui") -> "(Hisui)"
        slug.contains("-paldea") -> "(Paldea)"
        slug.contains("-therian") -> "(Totémique)"
        slug.contains("-origin") -> "(Origine)"
        else -> ""
    }

    internal fun parseSpeciesDetailJson(raw: String, slug: String): PokemonSpecies? {
        return try {
            val json = JSONObject(raw)
            val id = json.optInt("id", -1)
            if (id <= 0) return null

            val typesArr = json.optJSONArray("types") ?: JSONArray()
            val types = (0 until typesArr.length()).mapNotNull { i ->
                val typeName = typesArr.optJSONObject(i)
                    ?.optJSONObject("type")
                    ?.optString("name")
                typeName?.let { PokemonType.fromString(it) }
            }

            val statsMap = mutableMapOf<String, Int>()
            val statsArr = json.optJSONArray("stats") ?: JSONArray()
            for (i in 0 until statsArr.length()) {
                val st = statsArr.optJSONObject(i) ?: continue
                val name = st.optJSONObject("stat")?.optString("name") ?: continue
                val value = st.optInt("base_stat", -1)
                if (value > 0) statsMap[name] = value
            }

            val hasAllStats = listOf("hp", "attack", "defense", "special-attack", "special-defense", "speed")
                .all { statsMap.containsKey(it) }
            val hasTypes = types.isNotEmpty()
            val isDataComplete = hasAllStats && hasTypes

            // Never invent fake 75 stats if missing — mark incomplete explicitly with 0
            val baseStats = BaseStats(
                hp = statsMap["hp"] ?: 0,
                atk = statsMap["attack"] ?: 0,
                def = statsMap["defense"] ?: 0,
                spa = statsMap["special-attack"] ?: 0,
                spd = statsMap["special-defense"] ?: 0,
                spe = statsMap["speed"] ?: 0
            )

            val abilitiesArr = json.optJSONArray("abilities") ?: JSONArray()
            val abilities = (0 until abilitiesArr.length()).mapNotNull { i ->
                abilitiesArr.optJSONObject(i)
                    ?.optJSONObject("ability")
                    ?.optString("name")
                    ?.let(::formatSlugToDisplayName)
            }.distinct()

            val movesArr = json.optJSONArray("moves") ?: JSONArray()
            val fullLearnset = mutableSetOf<String>()
            val notableKnown = mutableListOf<String>()
            for (i in 0 until movesArr.length()) {
                val mvSlug = movesArr.optJSONObject(i)
                    ?.optJSONObject("move")
                    ?.optString("name") ?: continue
                val displayMove = PokemonDatabase.findMove(mvSlug)?.nameEn ?: formatSlugToDisplayName(mvSlug)
                fullLearnset.add(mvSlug)
                fullLearnset.add(displayMove)
                if (PokemonDatabase.findMove(mvSlug) != null && notableKnown.size < 12) {
                    notableKnown.add(displayMove)
                }
            }
            // NEVER pad with fabricated moves like "Protect/Tera Blast/Rest" if absent!
            val finalNotable = if (notableKnown.isNotEmpty()) {
                notableKnown.distinct().take(8)
            } else {
                fullLearnset.filter { it.any(Char::isUpperCase) }.distinct().take(4)
            }

            val displayName = formatSlugToDisplayName(slug)
            val frenchName = json.optString("_pokemeta_name_fr").takeIf { it.isNotBlank() } ?: displayName
            val category = inferCategoryFromSlug(slug, id)
            val explicitSpeciesName = json.optJSONObject("species")?.optString("name")
            val baseKey = CanonicalSpeciesKey.derive(slug, explicitSpeciesName)
            val weightKg = (json.optInt("weight", 600) / 10.0).coerceAtLeast(0.1)

            PokemonSpecies(
                id = id,
                slug = slug,
                showdownName = displayName,
                nameEn = displayName,
                nameFr = frenchName,
                types = types.ifEmpty { listOf(PokemonType.NORMAL) },
                baseStats = baseStats,
                abilities = abilities,
                notableMoves = finalNotable,
                category = category,
                baseSpeciesKey = baseKey,
                inGen9Dex = !slug.contains("-mega") && !slug.contains("-primal"),
                isFromRemoteApi = true,
                learnset = fullLearnset,
                isLearnsetComplete = fullLearnset.isNotEmpty(),
                isDataComplete = isDataComplete && abilities.isNotEmpty(),
                generation = CanonicalSpeciesKey.inferGeneration(id, slug),
                weightKg = weightKg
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
            "reshiram", "zekrom", "kyurem", "kyurem-white", "kyurem-black", "xerneas", "yveltal", "zygarde",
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
