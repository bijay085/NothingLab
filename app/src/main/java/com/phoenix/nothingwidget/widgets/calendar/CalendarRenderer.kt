package com.phoenix.nothingwidget.widgets.calendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.RemoteViews
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository
import com.phoenix.nothingwidget.core.widget_config.setSolidBackground
import java.text.DateFormatSymbols
import java.util.Calendar

object CalendarRenderer {
    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val config = WidgetCustomizationRepository.config(context, CalendarCustomization)
        ids.forEach { id -> manager.updateAppWidget(id, build(context, config)) }
    }

    fun renderAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, CalendarWidgetReceiver::class.java),
        )
        render(context, manager, ids)
    }

    fun build(context: Context, config: WidgetCustomizationConfig): RemoteViews {
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH)
        val year = now.get(Calendar.YEAR)
        val monthTitle = "${DateFormatSymbols().months[month].uppercase()} $year"
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDay = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = now.get(Calendar.DAY_OF_MONTH)
        val cells = buildList {
            repeat(firstDay) { add("  ") }
            for (day in 1..daysInMonth) add(if (day == today) "[$day]" else day.toString().padStart(2, ' '))
            while (size % 7 != 0) add("  ")
        }
        val grid = cells.chunked(7).joinToString("\n") { row -> row.joinToString(" ") }
        return RemoteViews(context.packageName, R.layout.widget_calendar).apply {
            setSolidBackground(
                viewId = R.id.widget_calendar_root,
                color = config.backgroundColor,
                tintableBaseRes = R.drawable.calendar_background_tintable,
                presetResFor = { color ->
                    when (color) {
                        CalendarCustomization.defaults.backgroundColor -> R.drawable.calendar_background
                        CalendarCustomization.backgroundChoices[1].color -> R.drawable.calendar_background_navy
                        CalendarCustomization.backgroundChoices[2].color -> R.drawable.calendar_background_light
                        else -> null
                    }
                },
            )
            setTextViewText(R.id.calendar_month, monthTitle)
            setTextViewText(R.id.calendar_grid, grid)
            setOnClickPendingIntent(R.id.widget_calendar_root, openCalendarPendingIntent(context))
        }
    }

    private fun openCalendarPendingIntent(context: Context): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI)
        return PendingIntent.getActivity(
            context,
            8801,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
