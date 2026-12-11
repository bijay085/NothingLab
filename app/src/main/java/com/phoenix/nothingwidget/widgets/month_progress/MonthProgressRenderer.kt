package com.phoenix.nothingwidget.widgets.month_progress

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.widgets.utility.TapApp
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

object MonthProgressRenderer {
    /** 7 columns x 5 rows; day N of the month is cell N (cells past the month's end stay hidden). */
    private val dotIds = intArrayOf(
        R.id.month_dot_01,
        R.id.month_dot_02,
        R.id.month_dot_03,
        R.id.month_dot_04,
        R.id.month_dot_05,
        R.id.month_dot_06,
        R.id.month_dot_07,
        R.id.month_dot_08,
        R.id.month_dot_09,
        R.id.month_dot_10,
        R.id.month_dot_11,
        R.id.month_dot_12,
        R.id.month_dot_13,
        R.id.month_dot_14,
        R.id.month_dot_15,
        R.id.month_dot_16,
        R.id.month_dot_17,
        R.id.month_dot_18,
        R.id.month_dot_19,
        R.id.month_dot_20,
        R.id.month_dot_21,
        R.id.month_dot_22,
        R.id.month_dot_23,
        R.id.month_dot_24,
        R.id.month_dot_25,
        R.id.month_dot_26,
        R.id.month_dot_27,
        R.id.month_dot_28,
        R.id.month_dot_29,
        R.id.month_dot_30,
        R.id.month_dot_31,
        R.id.month_dot_32,
        R.id.month_dot_33,
        R.id.month_dot_34,
        R.id.month_dot_35,
    )

    private const val PAST = 0xFFD7D7D7.toInt()
    private const val TODAY = 0xFFFF3038.toInt()
    private const val FUTURE = 0xFF333333.toInt()
    private const val HIDDEN = 0x00000000

    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        ids.forEach { manager.updateAppWidget(it, build(context, it)) }
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, MonthProgressWidgetReceiver::class.java),
        )
        render(context, manager, ids)
    }

    fun build(context: Context, appWidgetId: Int): RemoteViews {
        val now = Calendar.getInstance()
        val today = now.get(Calendar.DAY_OF_MONTH)
        val days = now.getActualMaximum(Calendar.DAY_OF_MONTH)
        val percent = today * 100 / days
        return RemoteViews(context.packageName, R.layout.widget_month_progress).apply {
            setTextViewText(
                R.id.month_progress_label,
                DateFormatSymbols().months[now.get(Calendar.MONTH)].uppercase(Locale.getDefault()),
            )
            setTextViewText(R.id.month_progress_percent, "$percent%")
            TapApp.pendingIntent(context, appWidgetId)?.let { setOnClickPendingIntent(R.id.widget_month_progress_root, it) }
            setTextViewText(R.id.month_progress_remaining, "${days - today} DAYS LEFT")
            dotIds.forEachIndexed { index, id ->
                val day = index + 1
                setTextColor(
                    id,
                    when {
                        day > days -> HIDDEN
                        day < today -> PAST
                        day == today -> TODAY
                        else -> FUTURE
                    },
                )
            }
        }
    }
}