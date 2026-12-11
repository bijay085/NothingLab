package com.phoenix.nothingwidget.widgets.weather

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork

/**
 * Weather AppWidgetProvider: no UI styling here.
 * All RemoteViews updates go through [WeatherWidgetRenderer].
 */
class WeatherWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        runWidgetWork(TAG) { WeatherWidgetRenderer.render(context, appWidgetManager, appWidgetIds) }
        WeatherRefreshWorker.enqueuePeriodic(context)
        // onUpdate also fires on launcher restarts and resizes; don't refetch recent weather.
        WeatherRefreshWorker.enqueueNowIfStale(context)
    }

    override fun onEnabled(context: Context) {
        captureLocationThenRefresh(context)
    }

    override fun onDisabled(context: Context) {
        WeatherRefreshWorker.cancel(context)
    }

    companion object {
        private const val TAG = "WeatherWidget"

        fun pushCurrent(context: Context) {
            val appContext = context.applicationContext
            launchWidgetWork(TAG) { WeatherWidgetRenderer.renderAll(appContext) }
        }

        fun requestRefresh(context: Context) {
            val appContext = context.applicationContext
            launchWidgetWork(TAG) { WeatherWidgetRenderer.renderAll(appContext) }
            WeatherRefreshWorker.enqueueNow(appContext)
        }

        /**
         * Automatic variant for app start: takes a location fix and fetches weather only when the
         * cached weather is stale, instead of every time the app is opened.
         */
        fun refreshIfStale(context: Context) {
            if (WeatherCache.isFresh(context, APP_OPEN_REFRESH_AGE_MS)) return
            captureLocationThenRefresh(context)
        }

        private const val APP_OPEN_REFRESH_AGE_MS = 30L * 60L * 1000L

        fun captureLocationThenRefresh(context: Context) {
            val appContext = context.applicationContext
            WeatherLocationHelper.captureAndPersist(appContext) { city ->
                launchWidgetWork(TAG) { WeatherWidgetRenderer.renderAll(appContext, cityOverride = city) }
                WeatherRefreshWorker.enqueueNow(appContext)
            }
        }
    }
}
