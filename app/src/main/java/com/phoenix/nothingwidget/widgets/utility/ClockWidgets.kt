package com.phoenix.nothingwidget.widgets.utility

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import java.util.TimeZone

// ---------------------------------------------------------------- Battery

object BatteryWidget : SimpleWidget {
    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        // Sticky broadcast: registering with a null receiver just returns the latest state.
        val state = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = state?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = state?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val percent = if (level < 0) 0 else (level * 100 / scale).coerceIn(0, 100)
        val status = state?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING
        val full = status == BatteryManager.BATTERY_STATUS_FULL
        val low = !charging && !full && percent <= 15
        return RemoteViews(context.packageName, R.layout.widget_battery).apply {
            setTextViewText(R.id.battery_percent, "$percent%")
            setTextViewText(
                R.id.battery_bar,
                dotBar((percent + 9) / 10, 10, onColor = if (low) COLOR_ACCENT else COLOR_ON),
            )
            setTextViewText(
                R.id.battery_status,
                when {
                    charging -> "CHARGING"
                    full -> "FULL"
                    low -> "LOW"
                    else -> "ON BATTERY"
                },
            )
            (TapApp.pendingIntent(context, appWidgetId) ?: SimpleWidgetReceiver.openAppIntent(context))?.let {
                setOnClickPendingIntent(R.id.widget_battery_root, it)
            }
        }
    }
}

class BatteryReceiver : SimpleWidgetReceiver() {
    override val widget = BatteryWidget
    override val refreshIntervalMs = 5L * 60_000L // plug/unplug also refreshes instantly
}

// ------------------------------------------------------------- World clock

object WorldClockWidget : SimpleWidget {
    /** Label to time zone id. Edit this list to change the cities. */
    private val zones = listOf(
        "LOCAL" to TimeZone.getDefault().id,
        "LONDON" to "Europe/London",
        "NEW YORK" to "America/New_York",
    )
    private val cityIds = intArrayOf(R.id.wc_city_1, R.id.wc_city_2, R.id.wc_city_3)
    private val timeIds = intArrayOf(R.id.wc_time_1, R.id.wc_time_2, R.id.wc_time_3)

    override fun build(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_world_clock).apply {
            zones.forEachIndexed { index, (label, zone) ->
                setTextViewText(cityIds[index], label)
                // TextClock ticks by itself, so this widget never needs a refresh alarm.
                setString(timeIds[index], "setTimeZone", zone)
            }
        }
}

class WorldClockReceiver : SimpleWidgetReceiver() {
    override val widget = WorldClockWidget
}

// --------------------------------------------------------------- Stopwatch

object StopwatchWidget : SimpleWidget {
    const val ACTION_TOGGLE = "com.phoenix.nothingwidget.widgets.utility.STOPWATCH_TOGGLE"
    const val ACTION_RESET = "com.phoenix.nothingwidget.widgets.utility.STOPWATCH_RESET"

    private fun running(context: Context, id: Int) = SimpleWidgetReceiver.state(context).getBoolean("sw_run_$id", false)
    private fun base(context: Context, id: Int) = SimpleWidgetReceiver.state(context).getLong("sw_base_$id", 0L)
    private fun elapsedBeforeStop(context: Context, id: Int) = SimpleWidgetReceiver.state(context).getLong("sw_acc_$id", 0L)

    fun toggle(context: Context, id: Int) {
        val now = SystemClock.elapsedRealtime()
        SimpleWidgetReceiver.state(context).edit {
            if (running(context, id)) {
                putLong("sw_acc_$id", now - base(context, id))
                putBoolean("sw_run_$id", false)
            } else {
                putLong("sw_base_$id", now - elapsedBeforeStop(context, id))
                putBoolean("sw_run_$id", true)
            }
        }
    }

    fun reset(context: Context, id: Int) {
        SimpleWidgetReceiver.state(context).edit {
            putLong("sw_acc_$id", 0L)
            putLong("sw_base_$id", SystemClock.elapsedRealtime())
            putBoolean("sw_run_$id", false)
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val now = SystemClock.elapsedRealtime()
        var isRunning = running(context, appWidgetId)
        // elapsedRealtime restarts at boot, so a "running" base in the future is stale.
        if (isRunning && base(context, appWidgetId) > now) {
            reset(context, appWidgetId)
            isRunning = false
        }
        val shownBase = if (isRunning) base(context, appWidgetId) else now - elapsedBeforeStop(context, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_stopwatch).apply {
            // The Chronometer counts on its own while running; paused it shows the saved time.
            setChronometer(R.id.sw_chrono, shownBase, null, isRunning)
            setTextViewText(R.id.sw_toggle, if (isRunning) "PAUSE" else "START")
            setOnClickPendingIntent(
                R.id.sw_toggle,
                SimpleWidgetReceiver.actionIntent(context, StopwatchReceiver::class.java, ACTION_TOGGLE, appWidgetId),
            )
            setOnClickPendingIntent(
                R.id.sw_reset,
                SimpleWidgetReceiver.actionIntent(context, StopwatchReceiver::class.java, ACTION_RESET, appWidgetId),
            )
        }
    }
}

class StopwatchReceiver : SimpleWidgetReceiver() {
    override val widget = StopwatchWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        when (intent.action) {
            StopwatchWidget.ACTION_TOGGLE -> StopwatchWidget.toggle(context, appWidgetId)
            StopwatchWidget.ACTION_RESET -> StopwatchWidget.reset(context, appWidgetId)
            else -> return false
        }
        updateOne(context, appWidgetId)
        return true
    }
}
