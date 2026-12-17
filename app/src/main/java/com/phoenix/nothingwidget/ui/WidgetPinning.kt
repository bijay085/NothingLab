package com.phoenix.nothingwidget.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import com.phoenix.nothingwidget.ui.data.WidgetCatalog
import com.phoenix.nothingwidget.ui.model.WidgetItem
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeRepository
import com.phoenix.nothingwidget.widgets.screen_time.ScreenTimeWidgetReceiver
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeWidgetReceiver
import com.phoenix.nothingwidget.widgets.weather.WeatherLocationHelper
import com.phoenix.nothingwidget.widgets.weather.WeatherWidgetReceiver

/** Placed home-screen instances per widget id, plus the first placed id for edit actions. */
data class InstalledWidgetSnapshot(
    val counts: Map<String, Int>,
    val firstIds: Map<String, Int>,
)

fun installedWidgetSnapshot(context: Context, catalog: List<WidgetItem>): InstalledWidgetSnapshot {
    val manager = AppWidgetManager.getInstance(context)
    val counts = mutableMapOf<String, Int>()
    val firstIds = mutableMapOf<String, Int>()
    for (widget in catalog) {
        val provider = ComponentName(context.packageName, widget.providerClassName)
        val ids = manager.getAppWidgetIds(provider)
        if (ids.isNotEmpty()) {
            counts[widget.id] = ids.size
            firstIds[widget.id] = ids.first()
        }
    }
    return InstalledWidgetSnapshot(counts, firstIds)
}

/**
 * App-side "Add to Home Screen" using [AppWidgetManager.requestPinAppWidget].
 */
fun requestAddWidgetToHome(
    context: Context,
    widget: WidgetItem,
    requestLocationPermission: (() -> Unit)? = null,
    requestUsageAccess: (() -> Unit)? = null,
) {
    if (widget.id == WidgetCatalog.ID_WEATHER && !WeatherLocationHelper.hasLocationPermission(context)) {
        requestLocationPermission?.invoke()
        Toast.makeText(
            context,
            "Allow location first, then add Weather again.",
            Toast.LENGTH_LONG,
        ).show()
        return
    }

    val needsUsageAccess = widget.id == WidgetCatalog.ID_SCREEN_TIME ||
        widget.id == WidgetCatalog.ID_SCREEN_TIME_LARGE
    if (needsUsageAccess && !ScreenTimeRepository.hasUsageAccess(context)) {
        requestUsageAccess?.invoke()
        Toast.makeText(
            context,
            "Allow usage access first, then add Screen Time again.",
            Toast.LENGTH_LONG,
        ).show()
        return
    }

    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) {
        Toast.makeText(
            context,
            "Pinning isn’t supported here. Long-press the home screen → Widgets → Nothing Lab.",
            Toast.LENGTH_LONG,
        ).show()
        return
    }

    val provider = ComponentName(context.packageName, widget.providerClassName)
    val accepted = manager.requestPinAppWidget(provider, null, null)
    if (!accepted) {
        Toast.makeText(
            context,
            "Couldn’t start pin request. Try Widgets from the home screen.",
            Toast.LENGTH_LONG,
        ).show()
        return
    }

    if (widget.id == WidgetCatalog.ID_WEATHER) {
        // Always re-capture after pin so DataStore city is written into RemoteViews.
        WeatherWidgetReceiver.captureLocationThenRefresh(context)
    }

    if (widget.id == WidgetCatalog.ID_SCREEN_TIME) {
        ScreenTimeWidgetReceiver.requestRefresh(context)
    }
    if (widget.id == WidgetCatalog.ID_SCREEN_TIME_LARGE) {
        ScreenTimeLargeWidgetReceiver.requestRefresh(context)
    }
}
