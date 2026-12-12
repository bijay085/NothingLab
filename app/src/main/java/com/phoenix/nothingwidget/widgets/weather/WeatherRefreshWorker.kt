package com.phoenix.nothingwidget.widgets.weather

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WeatherRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val weather = WeatherRepository.fetchWeather(applicationContext)
            WeatherWidgetRenderer.renderAll(
                context = applicationContext,
                weatherOverride = weather,
            )
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (error: IOException) {
            Log.w(TAG, "Weather fetch failed, will retry", error)
            Result.retry()
        } catch (error: Exception) {
            Log.e(TAG, "Weather worker failed", error)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "WeatherWorker"
        private const val UNIQUE_PERIODIC = "weather_widget_periodic_refresh"
        private const val UNIQUE_ONCE = "weather_widget_one_shot_refresh"

        /** Automatic refreshes are skipped while the cached weather is younger than this. */
        private const val MIN_AUTO_REFRESH_AGE_MS = 15L * 60L * 1000L

        /**
         * Battery: only run with a network connection (no wasted wake-ups and retries while
         * offline), and back off exponentially on failures.
         */
        private val networkConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(
                WeatherConfig.REFRESH_INTERVAL_MINUTES,
                TimeUnit.MINUTES,
            )
                .setConstraints(networkConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1L, TimeUnit.MINUTES)
                .build()
            // UPDATE (not KEEP) so installs that already queued the old, unconstrained request
            // pick up the network constraint, without resetting the schedule.
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        /** Fetch now, regardless of how fresh the cache is (explicit user actions). */
        fun enqueueNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<WeatherRefreshWorker>()
                .setConstraints(networkConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1L, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_ONCE,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        /**
         * Fetch only if the cached weather is older than 15 minutes. Use for automatic triggers
         * (widget updates, opening the app) so they don't each cost a network + location fix.
         */
        fun enqueueNowIfStale(context: Context) {
            if (WeatherCache.isFresh(context, MIN_AUTO_REFRESH_AGE_MS)) return
            enqueueNow(context)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC)
        }
    }
}
