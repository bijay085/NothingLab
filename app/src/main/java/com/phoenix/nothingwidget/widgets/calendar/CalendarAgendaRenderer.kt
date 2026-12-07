package com.phoenix.nothingwidget.widgets.calendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

object CalendarAgendaRenderer {
    private val dayViewIds = intArrayOf(
        R.id.agenda_day_0,
        R.id.agenda_day_1,
        R.id.agenda_day_2,
        R.id.agenda_day_3,
        R.id.agenda_day_4,
        R.id.agenda_day_5,
        R.id.agenda_day_6,
    )

    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val views = build(context)
        ids.forEach { id -> manager.updateAppWidget(id, views) }
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, CalendarAgendaWidgetReceiver::class.java),
        )
        render(context, manager, ids)
    }

    fun build(context: Context): RemoteViews {
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH)
        val monthTitle = DateFormatSymbols().months[month].uppercase(Locale.getDefault())
        val today = now.get(Calendar.DAY_OF_MONTH)
        val dayOfWeekIndex = (now.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val firstOfWeek = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -dayOfWeekIndex)
        }
        val weekDays = (0 until 7).map { offset ->
            (firstOfWeek.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, offset)
            }
        }
        val weekdayTitle = now.getDisplayName(
            Calendar.DAY_OF_WEEK,
            Calendar.LONG,
            Locale.getDefault(),
        )?.uppercase(Locale.getDefault()).orEmpty()
        val daysLeft = now.getActualMaximum(Calendar.DAY_OF_MONTH) - today
        return RemoteViews(context.packageName, R.layout.widget_calendar_agenda).apply {
            setTextViewText(R.id.agenda_day_big, today.toString().padStart(2, '0'))
            setTextViewText(R.id.agenda_month, monthTitle)
            setTextViewText(R.id.agenda_year, now.get(Calendar.YEAR).toString())
            setTextViewText(R.id.agenda_weekday, weekdayTitle)
            setTextViewText(R.id.agenda_week, "WEEK ${now.get(Calendar.WEEK_OF_YEAR)}")
            setTextViewText(R.id.agenda_days_left, "${daysLeft} DAYS LEFT")
            dayViewIds.forEachIndexed { index, viewId ->
                setTextViewText(viewId, weekDays[index].get(Calendar.DAY_OF_MONTH).toString())
                setTextColor(viewId, 0xFFFFFFFF.toInt())
            }
            setTextColor(dayViewIds[dayOfWeekIndex], 0xFFFFFFFF.toInt())
            setInt(dayViewIds[dayOfWeekIndex], "setBackgroundResource", R.drawable.agenda_today_background)
            setOnClickPendingIntent(R.id.widget_calendar_agenda_root, openCalendarPendingIntent(context))
        }
    }

    private fun openCalendarPendingIntent(context: Context): PendingIntent {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PendingIntent.getActivity(
            context,
            8802,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
