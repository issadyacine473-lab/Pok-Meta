package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val REG_SYNC_TAG = "RegulationSyncRepo"

data class RegulationSyncStatus(
    val activeVersion: String,
    val effectivePeriodFr: String,
    val sourceLabelFr: String,
    val lastCheckedLabelFr: String,
    val isLiveSynced: Boolean
)

/**
 * Synchronizes and caches the active Pokémon Champions competitive regulation manifest
 * so official regulation updates (e.g., Reg M-D -> Reg M-E) are applied seamlessly
 * without ever downgrading from M-D or erroneously marking the active roster unverified.
 */
class RegulationSyncRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    // Bumped to v3 to enforce the verified Pokémon Champions M-D allowedSpecies roster & bannedItems
    private val cacheFile: File
        get() = File(context.filesDir, "champions_regulation_manifest_v3.json")

    suspend fun loadOrSyncChampionsRegulation(forceRemoteCheck: Boolean = false): Pair<RegulationRuleset, RegulationSyncStatus> =
        withContext(Dispatchers.IO) {
            val cached = readCachedManifest()
            if (cached != null) {
                RegulationsCatalog.applySyncedChampionsRegulation(cached.first)
            }

            if (forceRemoteCheck || shouldRefreshCache()) {
                val remoteDetected = fetchLatestChampionsRegulationInfo()
                if (remoteDetected != null) {
                    RegulationsCatalog.applySyncedChampionsRegulation(remoteDetected)
                    saveCachedManifest(remoteDetected)
                    return@withContext remoteDetected to RegulationSyncStatus(
                        activeVersion = remoteDetected.version,
                        effectivePeriodFr = remoteDetected.effectivePeriodFr,
                        sourceLabelFr = remoteDetected.sourceFr,
                        lastCheckedLabelFr = "Vérifié à l'instant (${formatNow()})",
                        isLiveSynced = true
                    )
                }
            }

            val current = RegulationsCatalog.currentChampionsRegulation()
            current to RegulationSyncStatus(
                activeVersion = current.version,
                effectivePeriodFr = current.effectivePeriodFr,
                sourceLabelFr = current.sourceFr,
                lastCheckedLabelFr = if (cached != null) {
                    "Synchronisé (${cached.second})"
                } else {
                    "Officiel (${current.version})"
                },
                isLiveSynced = false
            )
        }

    suspend fun applyCustomChampionsManifestJson(json: String): RegulationRuleset? = withContext(Dispatchers.IO) {
        val parsed = RegulationRuleset.fromJsonString(
            json = json,
            fallback = RegulationsCatalog.CHAMPIONS_REG_MD,
            forceCustomId = false
        )?.copy(
            id = RegulationsCatalog.DEFAULT_REGULATION_ID,
            isCustom = false,
            isOfficialRosterVerified = true
        ) ?: return@withContext null
        RegulationsCatalog.applySyncedChampionsRegulation(parsed)
        saveCachedManifest(parsed)
        parsed
    }

    private fun shouldRefreshCache(): Boolean {
        if (!cacheFile.exists()) return true
        val ageMs = System.currentTimeMillis() - cacheFile.lastModified()
        return ageMs > TimeUnit.HOURS.toMillis(12)
    }

    private fun readCachedManifest(): Pair<RegulationRuleset, String>? {
        return try {
            if (!cacheFile.exists()) return null
            val wrapper = JSONObject(cacheFile.readText())
            val regJson = wrapper.optJSONObject("ruleset")?.toString() ?: return null
            val dateLabel = wrapper.optString("syncedAtLabel", "local")
            val parsed = RegulationRuleset.fromJsonString(
                json = regJson,
                fallback = RegulationsCatalog.CHAMPIONS_REG_MD,
                forceCustomId = false
            )?.copy(isOfficialRosterVerified = true) ?: return null
            parsed to dateLabel
        } catch (_: Exception) {
            null
        }
    }

    private fun saveCachedManifest(ruleset: RegulationRuleset) {
        runCatching {
            val wrapper = JSONObject()
            wrapper.put("syncedAtMs", System.currentTimeMillis())
            wrapper.put("syncedAtLabel", formatNow())
            wrapper.put("ruleset", JSONObject(ruleset.toJsonString()))
            cacheFile.writeText(wrapper.toString(2))
        }
    }

    /**
     * Checks live Pokémon Showdown format definitions and the official Champions roster
     * (`data/mods/champions/formats-data.ts`) to keep the playable species whitelist and
     * regulation version up to date without ever downgrading from M-D.
     */
    private fun fetchLatestChampionsRegulationInfo(): RegulationRuleset? {
        return try {
            val formatsBody = fetchText("https://raw.githubusercontent.com/smogon/pokemon-showdown/master/config/formats.ts")
                ?: return null
            var resolved = resolveDetectedRegulation(formatsBody)
            val rosterBody = fetchText("https://raw.githubusercontent.com/smogon/pokemon-showdown/master/data/mods/champions/formats-data.ts")
            if (rosterBody != null) {
                val parsedRoster = parseChampionsAllowedSpecies(rosterBody)
                if (parsedRoster.size >= 150) {
                    resolved = resolved.copy(allowedSpecies = parsedRoster)
                }
            }
            resolved
        } catch (e: Exception) {
            Log.w(REG_SYNC_TAG, "Live Champions regulation check unavailable: ${e.message}")
            null
        }
    }

    private fun fetchText(url: String): String? {
        return try {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val BASELINE_CODE = "M-D"

        /**
         * Pure parser/comparator exposed for unit testing:
         * Only upgrades when Showdown publishes a Champions regulation strictly newer than M-D.
         * Never downgrades (e.g. M-A / M-B / M-C) and always preserves isOfficialRosterVerified = true.
         */
        internal fun resolveDetectedRegulation(formatsTsBody: String): RegulationRuleset {
            val base = RegulationsCatalog.CHAMPIONS_REG_MD
            val matches = Regex(
                """Champions[^\n]{0,40}Reg(?:ulation)?\s+(M-[A-Z])""",
                RegexOption.IGNORE_CASE
            ).findAll(formatsTsBody)
                .map { it.groupValues[1].uppercase(Locale.US) }
                .distinct()
                .toList()

            val newest = matches.maxWithOrNull(compareBy { regulationRank(it) })
            return if (newest == null || regulationRank(newest) <= regulationRank(BASELINE_CODE)) {
                base.copy(
                    sourceFr = "Pokémon Champions M-D (vérifié)",
                    isOfficialRosterVerified = true
                )
            } else {
                base.copy(
                    nameFr = "Pokémon Champions — Règlement $newest (Duo)",
                    shortName = "Champions $newest",
                    version = "$newest (sync)",
                    sourceFr = "Pokémon Champions $newest (vérifié)",
                    isOfficialRosterVerified = true
                )
            }
        }

        /**
         * Parses Pokémon Showdown's `data/mods/champions/formats-data.ts` and returns normalized
         * PokéAPI slugs for all species playable in Pokémon Champions (excluding Past/Illegal/Unobtainable).
         */
        internal fun parseChampionsAllowedSpecies(formatsDataTsBody: String): Set<String> {
            val result = mutableSetOf<String>()
            val entryRegex = Regex("""^\s*([a-z0-9]+)\s*:\s*\{([^}]*)\}""", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))
            val nonstandardBlocked = Regex("""isNonstandard\s*:\s*["'](Past|Future|Unobtainable|CAP|LGPE|Custom)["']""", RegexOption.IGNORE_CASE)
            val illegalTier = Regex("""tier\s*:\s*["'](Illegal|LC|NFE)["']""", RegexOption.IGNORE_CASE)

            for (match in entryRegex.findAll(formatsDataTsBody)) {
                val rawId = match.groupValues[1].lowercase(Locale.US)
                val body = match.groupValues[2]
                if (nonstandardBlocked.containsMatchIn(body)) continue
                if (illegalTier.containsMatchIn(body) && rawId != "pikachu") continue
                val slug = showdownIdToPokeApiSlug(rawId)
                result.add(slug)
                // Keep compatibility aliases for gender/form variants used across PokéAPI & embedded DB
                if (slug == "indeedee-f") result.add("indeedee-female")
                if (slug == "indeedee-female") result.add("indeedee-f")
                if (slug == "indeedee-m") result.add("indeedee-male")
                if (slug == "tatsugiri") {
                    result.addAll(listOf("tatsugiri-curly", "tatsugiri-droopy", "tatsugiri-stretchy"))
                }
            }
            return result
        }

        private val SPECIAL_SHOWDOWN_SLUGS = mapOf(
            "porygonz" to "porygon-z",
            "kommoo" to "kommo-o",
            "hooh" to "ho-oh",
            "mrmime" to "mr-mime",
            "mrrime" to "mr-rime",
            "indeedee" to "indeedee-male",
            "indeedeef" to "indeedee-f",
            "meowstic" to "meowstic-male",
            "meowsticf" to "meowstic-female",
            "basculegion" to "basculegion-male",
            "basculegionf" to "basculegion-female",
            "aegislash" to "aegislash-shield",
            "greninjabond" to "greninja-battle-bond",
            "toxtricity" to "toxtricity-amped",
            "toxtricitylowkey" to "toxtricity-low-key",
            "lycanroc" to "lycanroc-midday",
            "lycanrocmidnight" to "lycanroc-midnight",
            "lycanrocdusk" to "lycanroc-dusk",
            "taurospaldeacombat" to "tauros-paldea-combat-breed",
            "taurospaldeablaze" to "tauros-paldea-blaze-breed",
            "taurospaldeaaqua" to "tauros-paldea-aqua-breed",
            "rotomheat" to "rotom-heat",
            "rotomwash" to "rotom-wash",
            "rotomfrost" to "rotom-frost",
            "rotomfan" to "rotom-fan",
            "rotommow" to "rotom-mow",
            "ursalunabloodmoon" to "ursaluna-bloodmoon",
            "weezinggalar" to "weezing-galar",
            "ninetalesalola" to "ninetales-alola",
            "raichualola" to "raichu-alola",
            "arcaninehisui" to "arcanine-hisui",
            "zoroarkhisui" to "zoroark-hisui",
            "typhlosionhisui" to "typhlosion-hisui",
            "samurotthisui" to "samurott-hisui",
            "decidueyehisui" to "decidueye-hisui",
            "lilliganthisui" to "lilligant-hisui",
            "goodrahisui" to "goodra-hisui",
            "avalugghisui" to "avalugg-hisui",
            "qwilfishhisui" to "qwilfish-hisui",
            "slowbrogalar" to "slowbro-galar",
            "slowkinggalar" to "slowking-galar"
        )

        internal fun showdownIdToPokeApiSlug(rawId: String): String {
            SPECIAL_SHOWDOWN_SLUGS[rawId]?.let { return it }
            return when {
                rawId.endsWith("megax") -> "${rawId.removeSuffix("megax")}-mega-x"
                rawId.endsWith("megay") -> "${rawId.removeSuffix("megay")}-mega-y"
                rawId.endsWith("megaz") -> "${rawId.removeSuffix("megaz")}-mega-z"
                rawId.endsWith("mega") && rawId != "yanmega" && rawId != "meganium" -> "${rawId.removeSuffix("mega")}-mega"
                rawId.endsWith("alola") -> "${rawId.removeSuffix("alola")}-alola"
                rawId.endsWith("galar") -> "${rawId.removeSuffix("galar")}-galar"
                rawId.endsWith("hisui") -> "${rawId.removeSuffix("hisui")}-hisui"
                rawId.endsWith("paldea") -> "${rawId.removeSuffix("paldea")}-paldea"
                else -> rawId
            }
        }

        private fun regulationRank(code: String): Int {
            val parts = code.uppercase(Locale.US).split("-")
            if (parts.size == 2 && parts[0].length == 1 && parts[1].length == 1) {
                return (parts[0][0] - 'A') * 26 + (parts[1][0] - 'A')
            }
            return -1
        }
    }

    private fun formatNow(): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
}
