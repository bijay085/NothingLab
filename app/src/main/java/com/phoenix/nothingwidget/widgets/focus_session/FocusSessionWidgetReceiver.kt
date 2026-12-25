package com.phoenix.nothingwidget.widgets.focus_session

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.media.RingtoneManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

class FocusSessionWidgetReceiver : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            FocusSessionConfig.ACTION_TOGGLE -> runWidgetWork(TAG) { toggle(context) }
            FocusSessionConfig.ACTION_RESET -> runWidgetWork(TAG) { reset(context) }
            FocusSessionConfig.ACTION_OPEN -> openApp(context)
            FocusSessionConfig.ACTION_COMPLETE -> runWidgetWork(TAG) { complete(context) }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runWidgetWork(TAG) { FocusSessionRenderer.render(context, manager, ids) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        runWidgetWork(TAG) { ids.forEach { FocusSessionStateStore.remove(context, it) } }
    }

    override fun onDisabled(context: Context) {
        runWidgetWork(TAG) {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, FocusSessionWidgetReceiver::class.java)
            if (manager.getAppWidgetIds(provider).isEmpty()) {
                cancelCompletionAlarm(context)
                FocusSessionStateStore.remove(context, AppWidgetManager.INVALID_APPWIDGET_ID)
            }
        }
    }

    private fun toggle(context: Context) {
        val id = AppWidgetManager.INVALID_APPWIDGET_ID
        val durationMs = configuredDurationMs(context)
        val state = FocusSessionStateStore.read(context, id, durationMs)
        if (state.running) {
            val remaining = state.endAtMs - SystemClock.elapsedRealtime()
            if (remaining <= 0L) {
                complete(context)
                return
            }
            cancelCompletionAlarm(context)
            FocusSessionStateStore.save(
                context,
                id,
                FocusSessionStateStore.State(remaining, 0L, false),
            )
        } else {
            val remaining = if (state.remainingMs <= 0L) {
                durationMs
            } else {
                state.remainingMs
            }
            val endAtMs = SystemClock.elapsedRealtime() + remaining
            FocusSessionStateStore.save(
                context,
                id,
                FocusSessionStateStore.State(remaining, endAtMs, true),
            )
            scheduleCompletionAlarm(context, endAtMs)
            requestExactAlarmPermissionIfNeeded(context)
        }
        FocusSessionRenderer.renderAll(context)
    }

    /** Opens the exact-alarm permission screen if the completion alarm had to fall back to inexact. */
    private fun requestExactAlarmPermissionIfNeeded(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        if (alarms.canScheduleExactAlarms()) return
        // Ask once; declining leaves the inexact alarm in place.
        val prefs = context.getSharedPreferences("focus_session_alarm", Context.MODE_PRIVATE)
        if (prefs.getBoolean("asked", false)) return
        prefs.edit().putBoolean("asked", true).apply()
        Handler(Looper.getMainLooper()).post {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.fromParts("package", context.packageName, null),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    private fun reset(context: Context) {
        cancelCompletionAlarm(context)
        FocusSessionStateStore.remove(context, AppWidgetManager.INVALID_APPWIDGET_ID)
        FocusSessionRenderer.renderAll(context)
    }

    private fun complete(context: Context) {
        val id = AppWidgetManager.INVALID_APPWIDGET_ID
        val state = FocusSessionStateStore.read(context, id, configuredDurationMs(context))
        val remaining = state.endAtMs - SystemClock.elapsedRealtime()
        if (!state.running) return
        if (remaining > 0L) {
            scheduleCompletionAlarm(context, state.endAtMs)
            return
        }
        FocusSessionStateStore.save(context, id, FocusSessionStateStore.State(0L, 0L, false))
        RingtoneManager.getRingtone(
            context.applicationContext,
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
        )?.play()
        FocusSessionRenderer.renderAll(context)
    }

    private fun scheduleCompletionAlarm(context: Context, endAtMs: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val trigger = completionPendingIntent(context)
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAtMs, trigger)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endAtMs, trigger)
        }
    }

    private fun cancelCompletionAlarm(context: Context) {
        context.getSystemService(AlarmManager::class.java)
            .cancel(completionPendingIntent(context))
    }

    private fun completionPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context.applicationContext,
            FocusSessionConfig.PENDING_INTENT_BASE + 1,
            Intent(context, FocusSessionWidgetReceiver::class.java).apply {
                action = FocusSessionConfig.ACTION_COMPLETE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun configuredDurationMs(context: Context): Long =
        FocusSessionCustomization.durationMs(
            WidgetCustomizationRepository.config(context, FocusSessionCustomization),
        )

    private fun openApp(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
    }

    private companion object {
        const val TAG = "FocusSessionWidget"
    }
}
