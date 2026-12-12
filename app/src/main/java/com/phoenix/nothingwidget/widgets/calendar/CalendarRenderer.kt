package com.phoenix.nothingwidget.widgets.calendar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

    fun build(context: Context, config: WidgetCustomizationConfig, interactive: Boolean = true): RemoteViews {
        val now = Calendar.getInstance()
        val month = now.get(Calendar.MONTH)
        val year = now.get(Calendar.YEAR)
        val monthTitle = DateFormatSymbols().months[month].uppercase()
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDay = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = now.get(Calendar.DAY_OF_MONTH)
        val calendarDays = MutableList(42) { "" }
        for (day in 1..daysInMonth) {
            calendarDays[firstDay + day - 1] = day.toString()
        }
        val dayViewIds = listOf(
            R.id.calendar_day_00,
            R.id.calendar_day_01,
            R.id.calendar_day_02,
            R.id.calendar_day_03,
            R.id.calendar_day_04,
            R.id.calendar_day_05,
            R.id.calendar_day_06,
            R.id.calendar_day_07,
            R.id.calendar_day_08,
            R.id.calendar_day_09,
            R.id.calendar_day_10,
            R.id.calendar_day_11,
            R.id.calendar_day_12,
            R.id.calendar_day_13,
            R.id.calendar_day_14,
            R.id.calendar_day_15,
            R.id.calendar_day_16,
            R.id.calendar_day_17,
            R.id.calendar_day_18,
            R.id.calendar_day_19,
            R.id.calendar_day_20,
            R.id.calendar_day_21,
            R.id.calendar_day_22,
            R.id.calendar_day_23,
            R.id.calendar_day_24,
            R.id.calendar_day_25,
            R.id.calendar_day_26,
            R.id.calendar_day_27,
            R.id.calendar_day_28,
            R.id.calendar_day_29,
            R.id.calendar_day_30,
            R.id.calendar_day_31,
            R.id.calendar_day_32,
            R.id.calendar_day_33,
            R.id.calendar_day_34,
            R.id.calendar_day_35,
            R.id.calendar_day_36,
            R.id.calendar_day_37,
            R.id.calendar_day_38,
            R.id.calendar_day_39,
            R.id.calendar_day_40,
            R.id.calendar_day_41
        )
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
            setTextViewText(R.id.calendar_today, "TODAY ${today.toString().padStart(2, '0')}")
            setTextViewText(R.id.calendar_year, year.toString())
            dayViewIds.forEachIndexed { index, viewId ->
                setTextViewText(viewId, calendarDays[index])
            }
            setTextColor(dayViewIds[firstDay + today - 1], 0xFFFF3B3B.toInt())
            if (interactive) setOnClickPendingIntent(R.id.widget_calendar_root, openCalendarPendingIntent(context))
        }
    }

    private fun openCalendarPendingIntent(context: Context): PendingIntent {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PendingIntent.getActivity(
            context,
            8801,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
