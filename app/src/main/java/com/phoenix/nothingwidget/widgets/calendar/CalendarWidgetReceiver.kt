package com.phoenix.nothingwidget.widgets.calendar

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

class CalendarWidgetReceiver : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (
            intent.action == CalendarConfig.ACTION_REFRESH ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            runWidgetWork(TAG) { CalendarRenderer.renderAll(context) }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runWidgetWork(TAG) { CalendarRenderer.render(context, manager, ids) }
    }

    private companion object {
        const val TAG = "CalendarWidget"
    }
}
