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

private const val META_REPO_TAG = "MetaRepository"

data class MetaSyncMetadata(
    val formatId: String,
    val sourceLabelFr: String,
    val lastUpdatedLabelFr: String,
    val isLiveSynced: Boolean,
    val liveUsageOverrides: Map<String, Double> = emptyMap()
)

/**
 * Fetches, caches, and transparently labels per-format competitive usage stats
 * (Smogon Chaos JSON endpoints when available for the format, with clear local reference fallback).
 */
class MetaRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val cacheDir: File
        get() = File(context.filesDir, "meta_stats_cache_v1").apply { if (!exists()) mkdirs() }

    suspend fun loadMetaForRegulation(
        regulation: RegulationRuleset,
        forceRefresh: Boolean = false
    ): MetaSyncMetadata = withContext(Dispatchers.IO) {
        val smogonFormatKey = mapRegulationToSmogonKey(regulation.id)
        if (smogonFormatKey == null) {
            return@withContext MetaSyncMetadata(
                formatId = regulation.id,
                sourceLabelFr = "Dataset de référence embarqué (${regulation.shortName})",
                lastUpdatedLabelFr = "Version ${regulation.version}",
                isLiveSynced = false
            )
        }

        val cacheFile = File(cacheDir, "$smogonFormatKey.json")
        if (!forceRefresh && cacheFile.exists() && !isStale(cacheFile)) {
            parseCachedOverrides(cacheFile, regulation.id)?.let { return@withContext it }
        }

        // Attempt live Smogon Chaos stats fetch
        val fetched = fetchSmogonUsageMap(smogonFormatKey)
        if (fetched != null && fetched.isNotEmpty()) {
            val timestamp = formatNow()
            saveCachedOverrides(cacheFile, smogonFormatKey, timestamp, fetched)
            return@withContext MetaSyncMetadata(
                formatId = regulation.id,
                sourceLabelFr = "Smogon Stats en direct ($smogonFormatKey)",
                lastUpdatedLabelFr = "Mis à jour le $timestamp",
                isLiveSynced = true,
                liveUsageOverrides = fetched
            )
        }

        // Fall back to stale disk cache if available
        if (cacheFile.exists()) {
            parseCachedOverrides(cacheFile, regulation.id)?.let { cached ->
                return@withContext cached.copy(
                    sourceLabelFr = "Cache local Smogon ($smogonFormatKey — hors ligne)",
                    isLiveSynced = false
                )
            }
        }

        MetaSyncMetadata(
            formatId = regulation.id,
            sourceLabelFr = "Dataset de référence embarqué (non synchronisé)",
            lastUpdatedLabelFr = "Version ${regulation.version}",
            isLiveSynced = false
        )
    }

    private fun mapRegulationToSmogonKey(regId: String): String? = when (regId) {
        "smogon_ou" -> "gen9ou"
        "smogon_uu" -> "gen9uu"
        "smogon_ubers" -> "gen9ubers"
        "smogon_natdex" -> "gen9nationaldex"
        "vgc_reg_i" -> "gen9vgc2025regi"
        "vgc_reg_g" -> "gen9vgc2025regg"
        "vgc_reg_h" -> "gen9vgc2024regh"
        "bss_solo" -> "gen9bssregi"
        "champions_reg_md", "champions_reg_md_solo" -> null // Official Champions M-D curated dataset
        else -> null
    }

    private fun fetchSmogonUsageMap(smogonFormatKey: String): Map<String, Double>? {
        return try {
            val latestMonth = fetchLatestSmogonMonth() ?: return null
            val candidateRatings = listOf("1630", "1500", "0")
            for (rating in candidateRatings) {
                val url = "https://www.smogon.com/stats/$latestMonth/chaos/$smogonFormatKey-$rating.json"
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val body = resp.body?.string() ?: return@use
                    val root = JSONObject(body)
                    val data = root.optJSONObject("data") ?: return@use
                    val map = mutableMapOf<String, Double>()
                    val keys = data.keys()
                    while (keys.hasNext()) {
                        val monName = keys.next()
                        val monObj = data.optJSONObject(monName) ?: continue
                        val usage = monObj.optDouble("usage", -1.0)
                        if (usage > 0.0) {
                            val slug = monName.lowercase()
                                .replace(" ", "-")
                                .replace(".", "")
                                .replace("'", "")
                            val pct = if (usage <= 1.0) usage * 100.0 else usage
                            map[slug] = (pct * 10.0).toInt() / 10.0
                        }
                    }
                    if (map.isNotEmpty()) return map
                }
            }
            null
        } catch (e: Exception) {
            Log.w(META_REPO_TAG, "Smogon stats fetch unavailable for $smogonFormatKey: ${e.message}")
            null
        }
    }

    private fun fetchLatestSmogonMonth(): String? {
        return try {
            val req = Request.Builder().url("https://www.smogon.com/stats/").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val html = resp.body?.string() ?: return null
                Regex("""href="(20\d{2}-\d{2})/"""")
                    .findAll(html)
                    .map { it.groupValues[1] }
                    .distinct()
                    .sorted()
                    .lastOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveCachedOverrides(file: File, key: String, timestamp: String, map: Map<String, Double>) {
        runCatching {
            val obj = JSONObject()
            obj.put("key", key)
            obj.put("updatedAt", timestamp)
            val dataObj = JSONObject()
            map.forEach { (k, v) -> dataObj.put(k, v) }
            obj.put("usage", dataObj)
            file.writeText(obj.toString())
        }
    }

    private fun parseCachedOverrides(file: File, regId: String): MetaSyncMetadata? {
        return try {
            val obj = JSONObject(file.readText())
            val key = obj.optString("key", regId)
            val ts = obj.optString("updatedAt", "cache")
            val dataObj = obj.optJSONObject("usage") ?: return null
            val map = mutableMapOf<String, Double>()
            val keys = dataObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = dataObj.optDouble(k, 0.0)
            }
            MetaSyncMetadata(
                formatId = regId,
                sourceLabelFr = "Smogon Stats ($key)",
                lastUpdatedLabelFr = "Mis à jour le $ts",
                isLiveSynced = true,
                liveUsageOverrides = map
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun isStale(file: File): Boolean =
        System.currentTimeMillis() - file.lastModified() > TimeUnit.HOURS.toMillis(24)

    private fun formatNow(): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
}
