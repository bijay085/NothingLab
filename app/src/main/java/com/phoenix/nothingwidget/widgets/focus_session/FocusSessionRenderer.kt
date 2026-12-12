package com.phoenix.nothingwidget.widgets.focus_session

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.setSolidBackground
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import java.util.Locale

object FocusSessionRenderer {
    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val views = build(context)
        manager.updateAppWidget(ids, views)
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, FocusSessionWidgetReceiver::class.java),
        )
        render(context, manager, ids)
    }

    fun build(
        context: Context,
        config: WidgetCustomizationConfig = WidgetCustomizationRepository.config(
            context,
            FocusSessionCustomization,
        ),
        preview: Boolean = false,
    ): RemoteViews {
        val durationMs = FocusSessionCustomization.durationMs(config)
        val state = if (preview) null else FocusSessionStateStore.read(
            context,
            AppWidgetManager.INVALID_APPWIDGET_ID,
            durationMs,
        )
        val now = SystemClock.elapsedRealtime()
        val running = state != null && state.running && state.endAtMs > now
        val views = RemoteViews(context.packageName, R.layout.widget_focus_session)
        views.setSolidBackground(
            viewId = R.id.widget_focus_session_root,
            color = config.backgroundColor,
            tintableBaseRes = R.drawable.focus_session_background,
        )
        views.setTextColor(R.id.focus_timer, config.element(FocusSessionCustomization.ELEMENT_TIMER).textColor)
        views.setChronometerCountDown(R.id.focus_timer, true)
        if (running && state != null) {
            views.setChronometer(R.id.focus_timer, state.endAtMs, "%s", true)
        } else {
            views.setChronometer(R.id.focus_timer, now, "%s", false)
            val remaining = when {
                state == null -> durationMs
                state.running -> 0L
                else -> state.remainingMs
            }
            views.setTextViewText(R.id.focus_timer, formatRemaining(remaining))
        }
        views.setTextViewText(R.id.focus_toggle, if (running) "⏸" else "▶")
        views.setContentDescription(R.id.focus_toggle, if (running) "Pause timer" else "Start or resume timer")
        views.setContentDescription(R.id.focus_reset, "Reset timer")
        views.setContentDescription(R.id.focus_open, "Open Nothing Lab")
        if (!preview) {
            views.setOnClickPendingIntent(R.id.focus_toggle, pendingIntent(context, FocusSessionConfig.ACTION_TOGGLE))
            views.setOnClickPendingIntent(R.id.focus_reset, pendingIntent(context, FocusSessionConfig.ACTION_RESET))
            views.setOnClickPendingIntent(R.id.focus_open, pendingIntent(context, FocusSessionConfig.ACTION_OPEN))
        }
        return views
    }

    private fun pendingIntent(context: Context, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context.applicationContext,
            FocusSessionConfig.PENDING_INTENT_BASE + action.hashCode(),
            Intent(context, FocusSessionWidgetReceiver::class.java).apply {
                this.action = action
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun formatRemaining(remainingMs: Long): String {
        val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        return String.format(
            Locale.US,
            "%d:%02d",
            totalSeconds / 60,
            totalSeconds % 60,
        )
    }
}
