package com.phoenix.nothingwidget.widgets.utility

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import java.time.LocalDate
import java.util.Calendar

private fun today(): Long = LocalDate.now().toEpochDay()

// ------------------------------------------------------------ Day progress

object DayProgressWidget : SimpleWidget {
    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val minutes = hour * 60 + now.get(Calendar.MINUTE)
        val left = 1440 - minutes
        // 24 hourly dots: finished hours light, the current hour red, the rest dim.
        val dots = List(24) { index ->
            when {
                index < hour -> COLOR_ON
                index == hour -> COLOR_ACCENT
                else -> COLOR_OFF
            }
        }
        return RemoteViews(context.packageName, R.layout.widget_day_progress).apply {
            setTextViewText(R.id.dp_percent, "${minutes * 100 / 1440}%")
            setTextViewText(R.id.dp_left, "${left / 60}H ${left % 60}M LEFT")
            setTextViewText(R.id.dp_dots, dotsColored(dots, perRow = 12))
            TapApp.pendingIntent(context, appWidgetId)?.let { setOnClickPendingIntent(R.id.widget_day_progress_root, it) }
        }
    }
}

class DayProgressReceiver : SimpleWidgetReceiver() {
    override val widget = DayProgressWidget
    override val refreshIntervalMs = 15L * 60_000L
}

// ------------------------------------------------------------ Water tracker

object WaterWidget : SimpleWidget {
    const val ACTION_ADD = "com.phoenix.nothingwidget.widgets.utility.WATER_ADD"
    const val ACTION_RESET = "com.phoenix.nothingwidget.widgets.utility.WATER_RESET"
    private const val GOAL = 8

    /** Today's glasses; a stored count from an earlier day reads as 0, so it resets by itself. */
    private fun glasses(context: Context, id: Int): Int {
        val state = SimpleWidgetReceiver.state(context)
        return if (state.getLong("water_day_$id", -1L) == today()) state.getInt("water_$id", 0) else 0
    }

    fun change(context: Context, id: Int, reset: Boolean) {
        val next = if (reset) 0 else glasses(context, id) + 1
        SimpleWidgetReceiver.state(context).edit {
            putLong("water_day_$id", today())
            putInt("water_$id", next)
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val count = glasses(context, appWidgetId)
        val dots = List(GOAL) { if (it < count) COLOR_ON else COLOR_OFF }
        return RemoteViews(context.packageName, R.layout.widget_water).apply {
            setTextViewText(R.id.water_value, "$count / $GOAL")
            setTextViewText(R.id.water_dots, dotsColored(dots))
            fun tap(action: String) =
                SimpleWidgetReceiver.actionIntent(context, WaterReceiver::class.java, action, appWidgetId)
            setOnClickPendingIntent(R.id.water_value, tap(ACTION_ADD))
            setOnClickPendingIntent(R.id.water_reset, tap(ACTION_RESET))
        }
    }
}

class WaterReceiver : SimpleWidgetReceiver() {
    override val widget = WaterWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        when (intent.action) {
            WaterWidget.ACTION_ADD -> WaterWidget.change(context, appWidgetId, reset = false)
            WaterWidget.ACTION_RESET -> WaterWidget.change(context, appWidgetId, reset = true)
            else -> return false
        }
        updateOne(context, appWidgetId)
        return true
    }
}

// ------------------------------------------------------------- Habit streak

object HabitWidget : SimpleWidget {
    const val ACTION_TOGGLE = "com.phoenix.nothingwidget.widgets.utility.HABIT_TOGGLE"

    private fun doneDays(context: Context, id: Int): Set<Long> =
        SimpleWidgetReceiver.state(context).getString("habit_$id", "").orEmpty()
            .split(',').mapNotNull { it.toLongOrNull() }.toSet()

    fun toggle(context: Context, id: Int) {
        val days = doneDays(context, id).toMutableSet()
        if (!days.remove(today())) days.add(today())
        // Only the most recent 90 days are ever needed (streak + last-7 view).
        SimpleWidgetReceiver.state(context).edit {
            putString("habit_$id", days.sortedDescending().take(90).joinToString(","))
        }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val days = doneDays(context, appWidgetId)
        val t = today()
        val doneToday = t in days
        var streak = 0
        var day = if (doneToday) t else t - 1 // an unchecked today doesn't break yesterday's streak
        while (day in days) {
            streak++
            day--
        }
        // Last 7 days, oldest first; today is red until it is checked in.
        val dots = (6 downTo 0).map { back ->
            val d = t - back
            when {
                d in days -> COLOR_ON
                d == t -> COLOR_ACCENT
                else -> COLOR_OFF
            }
        }
        return RemoteViews(context.packageName, R.layout.widget_habit).apply {
            setTextViewText(R.id.habit_streak, streak.toString())
            setTextViewText(R.id.habit_caption, if (doneToday) "DAY STREAK · DONE TODAY" else "DAY STREAK · TAP TO CHECK IN")
            setTextViewText(R.id.habit_dots, dotsColored(dots))
            setOnClickPendingIntent(
                R.id.widget_habit_root,
                SimpleWidgetReceiver.actionIntent(context, HabitReceiver::class.java, ACTION_TOGGLE, appWidgetId),
            )
        }
    }
}

class HabitReceiver : SimpleWidgetReceiver() {
    override val widget = HabitWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        if (intent.action != HabitWidget.ACTION_TOGGLE) return false
        HabitWidget.toggle(context, appWidgetId)
        updateOne(context, appWidgetId)
        return true
    }
}

// ------------------------------------------------------------- Magic 8-ball

object EightBallWidget : SimpleWidget {
    const val ACTION_ASK = "com.phoenix.nothingwidget.widgets.utility.BALL_ASK"
    private val answers = listOf(
        "YES", "NO", "MAYBE", "DEFINITELY", "UNLIKELY", "ASK LATER", "NOT NOW", "GO FOR IT",
    )

    fun randomAnswer(): String = answers.random()

    fun save(context: Context, id: Int, answer: String) {
        SimpleWidgetReceiver.state(context).edit { putString("ball_$id", answer) }
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews =
        build(context, appWidgetId, SimpleWidgetReceiver.state(context).getString("ball_$appWidgetId", "?").orEmpty())

    fun build(context: Context, appWidgetId: Int, answer: String): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_ball).apply {
            setTextViewText(R.id.ball_answer, answer)
            setOnClickPendingIntent(
                R.id.widget_ball_root,
                SimpleWidgetReceiver.actionIntent(context, EightBallReceiver::class.java, ACTION_ASK, appWidgetId),
            )
        }
}

class EightBallReceiver : SimpleWidgetReceiver() {
    override val widget = EightBallWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        if (intent.action != EightBallWidget.ACTION_ASK) return false
        val manager = AppWidgetManager.getInstance(context)
        runWidgetWork("EightBallReceiver") {
            // Shuffle for a moment, then settle on the stored answer.
            repeat(5) {
                manager.updateAppWidget(appWidgetId, EightBallWidget.build(context, appWidgetId, EightBallWidget.randomAnswer()))
                SystemClock.sleep(80)
            }
            EightBallWidget.save(context, appWidgetId, EightBallWidget.randomAnswer())
            manager.updateAppWidget(appWidgetId, EightBallWidget.build(context, appWidgetId))
        }
        return true
    }
}

// ------------------------------------------------------------ Daily thought

object QuoteWidget : SimpleWidget {
    /** Original one-liners (no attribution needed), one per day, cycling through the year. */
    private val thoughts = listOf(
        "Start small. Start today.",
        "Done is better than perfect.",
        "Slow is smooth, and smooth is fast.",
        "Your future self is watching. Be kind to them.",
        "Rest is part of the work.",
        "One honest hour beats a distracted day.",
        "Make it work, then make it good.",
        "Curiosity is a habit. Feed it.",
        "Small steps still leave footprints.",
        "Clear the desk, clear the mind.",
        "Ask the simple question first.",
        "Progress hides in the boring days.",
        "Do the hard thing while you still have energy.",
        "Notice one good thing before noon.",
        "Say it plainly.",
        "A short walk fixes more than you expect.",
        "Finish what you started yesterday.",
        "Less, but better.",
        "Be patient with the first draft.",
        "Today is a fresh page.",
        "Listen twice as much as you talk.",
        "Keep the promise you made to yourself.",
        "Mistakes are just very specific feedback.",
        "Water, sleep, sunlight. Start there.",
        "You don't need to feel ready to begin.",
        "Tidy as you go.",
        "Good habits are quiet.",
        "Look up from the screen for a moment.",
        "Ship it, then learn from it.",
        "Be the calm in the room.",
    )

    override fun build(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_quote).apply {
            setTextViewText(R.id.quote_text, thoughts[(today() % thoughts.size).toInt()])
            SimpleWidgetReceiver.openAppIntent(context)?.let { setOnClickPendingIntent(R.id.widget_quote_root, it) }
        }
}

class QuoteReceiver : SimpleWidgetReceiver() {
    override val widget = QuoteWidget
}
