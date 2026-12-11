package com.phoenix.nothingwidget.widgets.calendar

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

class CalendarAgendaWidgetReceiver : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            runWidgetWork(TAG) { CalendarAgendaRenderer.renderAll(context) }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runWidgetWork(TAG) { CalendarAgendaRenderer.render(context, manager, ids) }
    }

    private companion object {
        const val TAG = "CalendarAgendaWidget"
    }
}
