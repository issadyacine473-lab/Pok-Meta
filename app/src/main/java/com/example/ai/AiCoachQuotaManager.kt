package com.example.ai

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.aiQuotaDataStore by preferencesDataStore(name = "pokemeta_ai_quota_v1")

data class AiQuotaStatus(
    val usedToday: Int,
    val dailyLimit: Int,
    val isProQuota: Boolean
) {
    val remaining: Int get() = (dailyLimit - usedToday).coerceAtLeast(0)
    val canRequest: Boolean get() = usedToday < dailyLimit
}

/**
 * Configurable daily quota manager for AI Coach Free & Pro.
 * Preserves generous Free access while unlocking higher Pro quotas.
 */
class AiCoachQuotaManager(private val context: Context) {

    private val KEY_DATE = stringPreferencesKey("quota_date")
    private val KEY_COUNT = intPreferencesKey("quota_count")

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun getStatus(isPro: Boolean): AiQuotaStatus {
        val limit = if (isPro) PRO_DAILY_LIMIT else FREE_DAILY_LIMIT
        val prefs = context.aiQuotaDataStore.data.first()
        val storedDate = prefs[KEY_DATE]
        val used = if (storedDate == todayKey()) (prefs[KEY_COUNT] ?: 0) else 0
        return AiQuotaStatus(usedToday = used, dailyLimit = limit, isProQuota = isPro)
    }

    suspend fun recordUsage(isPro: Boolean): AiQuotaStatus {
        val today = todayKey()
        var nextCount = 1
        context.aiQuotaDataStore.edit { prefs ->
            val current = if (prefs[KEY_DATE] == today) (prefs[KEY_COUNT] ?: 0) else 0
            nextCount = current + 1
            prefs[KEY_DATE] = today
            prefs[KEY_COUNT] = nextCount
        }
        val limit = if (isPro) PRO_DAILY_LIMIT else FREE_DAILY_LIMIT
        return AiQuotaStatus(usedToday = nextCount, dailyLimit = limit, isProQuota = isPro)
    }

    companion object {
        const val FREE_DAILY_LIMIT = 8
        const val PRO_DAILY_LIMIT = 50
    }
}
