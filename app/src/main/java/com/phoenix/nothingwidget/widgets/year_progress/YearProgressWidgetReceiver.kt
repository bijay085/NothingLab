package com.phoenix.nothingwidget.widgets.year_progress

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

class YearProgressWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        runWidgetWork(TAG) { YearProgressRenderer.render(context, manager, ids) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (
            intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            runWidgetWork(TAG) { YearProgressRenderer.renderAll(context) }
        }
    }

    private companion object {
        const val TAG = "YearProgressWidget"
    }
}
