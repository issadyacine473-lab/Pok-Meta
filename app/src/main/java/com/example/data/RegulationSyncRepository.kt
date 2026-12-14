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

    // Bumped to v2 to automatically clear any stale v1 cache that had isOfficialRosterVerified = false
    private val cacheFile: File
        get() = File(context.filesDir, "champions_regulation_manifest_v2.json")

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
     * Checks live Pokémon Showdown format definitions to detect any NEWER Champions regulation
     * strictly greater than M-D (e.g., M-E, M-F), without ever downgrading from M-D or
     * flipping isOfficialRosterVerified to false.
     */
    private fun fetchLatestChampionsRegulationInfo(): RegulationRuleset? {
        return try {
            val req = Request.Builder()
                .url("https://raw.githubusercontent.com/smogon/pokemon-showdown/master/config/formats.ts")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                resolveDetectedRegulation(body)
            }
        } catch (e: Exception) {
            Log.w(REG_SYNC_TAG, "Live Champions regulation check unavailable: ${e.message}")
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
