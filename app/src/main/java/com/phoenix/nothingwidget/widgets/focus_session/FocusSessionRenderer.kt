package com.phoenix.nothingwidget.widgets.focus_session

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import java.util.Locale
import kotlin.math.max

object FocusSessionRenderer {
    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val views = build(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    fun renderOne(context: Context, id: Int) {
        AppWidgetManager.getInstance(context).updateAppWidget(id, build(context))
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
        val state = FocusSessionStateStore.read(
            context,
            AppWidgetManager.INVALID_APPWIDGET_ID,
            durationMs,
        )
        val views = RemoteViews(context.packageName, R.layout.widget_focus_session)
        val timer = if (state.running) {
            views.setChronometer(
                R.id.focus_timer,
                max(state.endAtMs, SystemClock.elapsedRealtime()),
                "%s",
                true,
            )
            views.setChronometerCountDown(R.id.focus_timer, true)
            "Ⅱ"
        } else {
            // Explicitly stop a previously running RemoteViews Chronometer before replacing its text.
            views.setChronometer(
                R.id.focus_timer,
                SystemClock.elapsedRealtime(),
                "%s",
                false,
            )
            val displayedRemaining = if (preview) durationMs else state.remainingMs
            views.setTextViewText(R.id.focus_timer, formatRemaining(displayedRemaining))
            "▶"
        }
        views.setTextViewText(R.id.focus_toggle, timer)
        views.setOnClickPendingIntent(
            R.id.focus_toggle,
            pendingIntent(context, FocusSessionConfig.ACTION_TOGGLE),
        )
        views.setOnClickPendingIntent(
            R.id.focus_reset,
            pendingIntent(context, FocusSessionConfig.ACTION_RESET),
        )
        views.setOnClickPendingIntent(
            R.id.focus_open,
            pendingIntent(context, FocusSessionConfig.ACTION_OPEN),
        )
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
        val totalSeconds = (remainingMs.coerceAtLeast(0L) / 1000L).toInt()
        return String.format(
            Locale.US,
            "%d:%02d",
            totalSeconds / 60,
            totalSeconds % 60,
        )
    }
}
