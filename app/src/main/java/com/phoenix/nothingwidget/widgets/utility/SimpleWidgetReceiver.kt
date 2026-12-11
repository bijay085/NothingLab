package com.phoenix.nothingwidget.widgets.utility

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.widget.RemoteViews
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

/** One home-screen widget's content. Runs on the widget background thread (see runWidgetWork). */
interface SimpleWidget {
    fun build(context: Context, appWidgetId: Int): RemoteViews
}

/**
 * Shared plumbing for the small "utility" widgets: background rendering, optional periodic
 * refresh (non-wakeup alarm, so the screen-off phone is never woken for a widget) and tap actions.
 */
abstract class SimpleWidgetReceiver : AppWidgetProvider() {
    protected abstract val widget: SimpleWidget

    /** 0 = no periodic refresh; date/time/timezone changes still refresh. */
    protected open val refreshIntervalMs: Long = 0L

    /** Return true when [intent] was a tap action this receiver handled. Runs on the main thread. */
    protected open fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean = false

    private val tag: String get() = javaClass.simpleName

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID && onWidgetAction(context, intent, id)) return
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            -> {
                val receiver = javaClass
                runWidgetWork(tag) { renderAll(context, receiver, widget) }
                scheduleRefresh(context)
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runWidgetWork(tag) {
            ids.forEach { manager.updateAppWidget(it, widget.build(context, it)) }
        }
        scheduleRefresh(context)
    }

    override fun onEnabled(context: Context) = scheduleRefresh(context)

    override fun onDisabled(context: Context) {
        if (refreshIntervalMs <= 0L) return
        context.getSystemService(AlarmManager::class.java)?.cancel(refreshIntent(context))
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val editor = state(context).edit()
        val doomed = ids.map { "_$it" }
        state(context).all.keys.filter { key -> doomed.any { key.endsWith(it) } }.forEach(editor::remove)
        editor.apply()
    }

    /** Re-render just one widget instance, off the main thread. */
    protected fun updateOne(context: Context, appWidgetId: Int) {
        runWidgetWork(tag) {
            AppWidgetManager.getInstance(context)
                .updateAppWidget(appWidgetId, widget.build(context, appWidgetId))
        }
    }

    private fun scheduleRefresh(context: Context) {
        if (refreshIntervalMs <= 0L) return
        context.getSystemService(AlarmManager::class.java)?.setAndAllowWhileIdle(
            AlarmManager.RTC, // non-wakeup
            System.currentTimeMillis() + refreshIntervalMs,
            refreshIntent(context),
        )
    }

    private fun refreshIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        javaClass.name.hashCode(),
        Intent(context, javaClass).setAction(ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val ACTION_REFRESH = "com.phoenix.nothingwidget.widgets.utility.ACTION_REFRESH"

        fun renderAll(context: Context, receiver: Class<*>, widget: SimpleWidget) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, receiver)).forEach {
                manager.updateAppWidget(it, widget.build(context, it))
            }
        }

        /** Per-widget state (counter, note, stopwatch, ...); keys end with `_<appWidgetId>`. */
        fun state(context: Context): SharedPreferences =
            context.applicationContext.getSharedPreferences("utility_widgets", Context.MODE_PRIVATE)

        fun actionIntent(context: Context, receiver: Class<*>, action: String, appWidgetId: Int): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                appWidgetId * 31 + action.hashCode(),
                Intent(context, receiver).setAction(action)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        fun openAppIntent(context: Context): PendingIntent? {
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
            return PendingIntent.getActivity(
                context,
                0,
                launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}

internal const val COLOR_ON = 0xFFD7D7D7.toInt()
internal const val COLOR_OFF = 0xFF333333.toInt()
internal const val COLOR_ACCENT = 0xFFFF3038.toInt()

/** One colored dot per entry, wrapped every [perRow] dots; a single view, so it stays cheap. */
internal fun dotsColored(colors: List<Int>, perRow: Int = colors.size): CharSequence =
    SpannableStringBuilder().apply {
        colors.forEachIndexed { index, color ->
            val start = length
            append('●')
            setSpan(ForegroundColorSpan(color), start, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            when {
                index == colors.lastIndex -> Unit
                (index + 1) % perRow == 0 -> append('\n')
                else -> append(' ')
            }
        }
    }

/** "● ● ● ○ ○" style bar drawn as one colored text, so it costs a single view. */
internal fun dotBar(filled: Int, total: Int, onColor: Int = COLOR_ON, offColor: Int = COLOR_OFF): CharSequence =
    SpannableStringBuilder().apply {
        repeat(total) { index ->
            val start = length
            append('●')
            setSpan(
                ForegroundColorSpan(if (index < filled) onColor else offColor),
                start,
                length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            if (index < total - 1) append(' ')
        }
    }
