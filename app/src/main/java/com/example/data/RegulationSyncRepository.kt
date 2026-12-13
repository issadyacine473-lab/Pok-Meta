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
 * so every official regulation update (e.g., Reg M-D -> Reg M-E) can be applied seamlessly
 * at startup or on manual refresh, while guaranteeing reliable offline operation.
 */
class RegulationSyncRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val cacheFile: File
        get() = File(context.filesDir, "champions_regulation_manifest_v1.json")

    suspend fun loadOrSyncChampionsRegulation(forceRemoteCheck: Boolean = false): Pair<RegulationRuleset, RegulationSyncStatus> =
        withContext(Dispatchers.IO) {
            // 1. Load any locally cached synced manifest first
            val cached = readCachedManifest()
            if (cached != null) {
                RegulationsCatalog.applySyncedChampionsRegulation(cached.first)
            }

            // 2. Check official Pokémon Showdown / VGC Champions format metadata if online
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
                    "Cache local (${cached.second})"
                } else {
                    "Catalogue embarqué (${current.version})"
                },
                isLiveSynced = false
            )
        }

    /**
     * Allows importing an updated Pokémon Champions JSON manifest directly when a new set launches.
     */
    suspend fun applyCustomChampionsManifestJson(json: String): RegulationRuleset? = withContext(Dispatchers.IO) {
        val parsed = RegulationRuleset.fromJsonString(
            json = json,
            fallback = RegulationsCatalog.CHAMPIONS_REG_MD,
            forceCustomId = false
        )?.copy(id = RegulationsCatalog.DEFAULT_REGULATION_ID, isCustom = false) ?: return@withContext null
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
            ) ?: return null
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
     * Checks live Pokémon Showdown format definitions on GitHub to detect any newly published
     * Pokémon Champions regulation letter (e.g., Reg M-D, Reg M-E, Reg M-F) and updates the label
     * automatically while preserving exact verified Champions SP & Mega mechanics.
     */
    private fun fetchLatestChampionsRegulationInfo(): RegulationRuleset? {
        return try {
            val req = Request.Builder()
                .url("https://raw.githubusercontent.com/smogon/pokemon-showdown/master/config/formats.ts")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val championsMatches = Regex(
                    """Champions.*Reg(?:ulation)?\s+([A-Z](?:-[A-Z])?)""",
                    RegexOption.IGNORE_CASE
                ).findAll(body).map { it.groupValues[1].uppercase() }.distinct().toList()

                val base = RegulationsCatalog.CHAMPIONS_REG_MD
                val latestCode = championsMatches.lastOrNull() ?: return base.copy(
                    sourceFr = "Pokémon Champions M-D (vérifié en direct)"
                )

                if (latestCode == "M-D") {
                    base.copy(sourceFr = "Pokémon Champions M-D (vérifié en direct)")
                } else {
                    base.copy(
                        nameFr = "Pokémon Champions — Règlement $latestCode (Duo)",
                        shortName = "Champions $latestCode",
                        version = "$latestCode (sync)",
                        sourceFr = "Synchronisé en direct (Pokémon Showdown / Champions $latestCode)",
                        isOfficialRosterVerified = false // New regulation roster requires explicit verification
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(REG_SYNC_TAG, "Live Champions regulation check unavailable: ${e.message}")
            null
        }
    }

    private fun formatNow(): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
}
