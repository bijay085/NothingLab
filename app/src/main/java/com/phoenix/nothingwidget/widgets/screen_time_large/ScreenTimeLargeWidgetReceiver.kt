package com.phoenix.nothingwidget.widgets.screen_time_large

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

/**
 * Resizable Screen Time Large AppWidgetProvider.
 * Shares [com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeRepository] with the small widget.
 * Short height → 2 apps; taller → up to 6.
 */
class ScreenTimeLargeWidgetReceiver : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        when (action) {
            ScreenTimeLargeConfig.ACTION_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, ScreenTimeLargeWidgetReceiver::class.java),
                )
                if (ids.isNotEmpty()) {
                    onUpdate(context, manager, ids)
                } else if (action == ScreenTimeLargeConfig.ACTION_REFRESH) {
                    cancelRefresh(context)
                }
            }

            ScreenTimeLargeConfig.ACTION_SET_PAGE -> {
                val id = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID,
                )
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val page = intent.getIntExtra(
                        ScreenTimeLargeConfig.EXTRA_PAGE,
                        ScreenTimeLargeConfig.PAGE_TODAY,
                    )
                    runWidgetWork(TAG) {
                        ScreenTimeLargePageStore.setPage(context, id, page)
                        ScreenTimeLargeRenderer.render(
                            context,
                            AppWidgetManager.getInstance(context),
                            intArrayOf(id),
                        )
                    }
                }
            }

            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        runWidgetWork(TAG) { ScreenTimeLargeRenderer.render(context, appWidgetManager, appWidgetIds) }
        scheduleRefresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        runWidgetWork(TAG) {
            ScreenTimeLargeRenderer.render(context, appWidgetManager, intArrayOf(appWidgetId))
        }
    }

    override fun onEnabled(context: Context) {
        scheduleRefresh(context)
    }

    override fun onDisabled(context: Context) {
        cancelRefresh(context)
    }

    private fun scheduleRefresh(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        // Non-wakeup: a widget can't be seen with the screen off, so never wake the phone for it.
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC,
            System.currentTimeMillis() + ScreenTimeLargeConfig.REFRESH_INTERVAL_MS,
            refreshPendingIntent(context),
        )
    }

    private fun cancelRefresh(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(refreshPendingIntent(context))
    }

    private fun refreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ScreenTimeLargeWidgetReceiver::class.java).apply {
            action = ScreenTimeLargeConfig.ACTION_REFRESH
        }
        return PendingIntent.getBroadcast(
            context,
            REFRESH_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val TAG = "ScreenTimeLarge"
        private const val REFRESH_REQUEST_CODE = 5300

        fun requestRefresh(context: Context) {
            val app = context.applicationContext
            app.sendBroadcast(
                Intent(app, ScreenTimeLargeWidgetReceiver::class.java)
                    .setAction(ScreenTimeLargeConfig.ACTION_REFRESH),
            )
        }
    }
}
