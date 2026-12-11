package com.phoenix.nothingwidget.widgets.month_progress

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

class MonthProgressWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runWidgetWork(TAG) { MonthProgressRenderer.render(context, manager, ids) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (
            intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            runWidgetWork(TAG) { MonthProgressRenderer.renderAll(context) }
        }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { com.phoenix.nothingwidget.widgets.utility.TapApp.set(context, it, null) }
    }

    private companion object {
        const val TAG = "MonthProgressWidget"
    }
}