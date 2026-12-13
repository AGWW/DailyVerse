package com.protonvibes.dailyverse

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Wakes up about once an hour. Only does real work once per day, after the chosen hour. */
class VerseWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!Updater.isDue(applicationContext)) return@withContext Result.success()
        try {
            Updater.run(applicationContext)
            Result.success()
        } catch (e: IOException) {
            Log.w("DailyVerse", "Network problem, will retry", e)
            if (runAttemptCount < 5) Result.retry() else Result.failure()
        } catch (e: Exception) {
            Log.e("DailyVerse", "Update failed", e)
            Prefs(applicationContext).lastStatus = "Last attempt failed: ${e.message}"
            Result.failure()
        }
    }

    companion object {
        private const val NAME = "daily-verse-wallpaper"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<VerseWorker>(1, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
