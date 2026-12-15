package com.example.data

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

private const val WORKER_TAG = "LiveMetaSyncWorker"
private const val UNIQUE_LIVE_META_WORK = "pokemeta_live_meta_24h_sync"

/**
 * Background 24-hour Live Meta refresher using Android WorkManager.
 * Runs only when connected, respects battery/cost bounds, and preserves valid cache on failure.
 */
class LiveMetaSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val repo = MetaRepository(applicationContext)
            val syncedCount = repo.syncCoreFormatsInBackground()
            Log.i(WORKER_TAG, "Live Meta 24h background sync completed ($syncedCount formats updated)")
            Result.success()
        } catch (e: Exception) {
            Log.w(WORKER_TAG, "Live Meta 24h background sync deferred: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        fun schedulePeriodicSync(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
                val request = PeriodicWorkRequestBuilder<LiveMetaSyncWorker>(
                    repeatInterval = 24,
                    repeatIntervalTimeUnit = TimeUnit.HOURS
                )
                    .setConstraints(constraints)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_LIVE_META_WORK,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
