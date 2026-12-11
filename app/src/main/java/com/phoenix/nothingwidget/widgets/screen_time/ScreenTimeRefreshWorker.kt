package com.phoenix.nothingwidget.widgets.screen_time

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Fallback refresh (every 15 min) for Screen Time widgets when the per-minute non-wakeup alarm
 * is deferred by Doze / OEM battery savers.
 *
 * Battery: there used to also be a self-rescheduling 60 s one-shot chain on top of the alarm,
 * waking the phone twice a minute. It was removed; [ensureScheduled] cancels any chain still
 * queued from an older install.
 */
class ScreenTimeRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : Worker(appContext, params) {

    override fun doWork(): Result {
        return try {
            if (!hasPinnedWidgets(applicationContext)) {
                cancel(applicationContext)
                return Result.success()
            }
            ScreenTimeWidgetRenderer.renderAll(applicationContext)
            Result.success()
        } catch (error: Exception) {
            Log.e(TAG, "Screen Time worker failed", error)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "ScreenTimeWorker"
        private const val UNIQUE_PERIODIC = "screen_time_widget_periodic_refresh"
        private const val UNIQUE_CHAIN = "screen_time_widget_refresh_chain"

        fun enqueuePeriodic(context: Context) {
            if (!hasPinnedWidgets(context)) return
            val request = PeriodicWorkRequestBuilder<ScreenTimeRefreshWorker>(
                15,
                TimeUnit.MINUTES,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun ensureScheduled(context: Context) {
            enqueuePeriodic(context)
            // Legacy 60 s chain from older versions; cancelling an absent chain is a no-op.
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_CHAIN)
        }

        fun cancel(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.cancelUniqueWork(UNIQUE_PERIODIC)
            wm.cancelUniqueWork(UNIQUE_CHAIN)
        }

        private fun hasPinnedWidgets(context: Context): Boolean {
            val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, ScreenTimeWidgetReceiver::class.java),
            )
            return ids.isNotEmpty()
        }
    }
}
