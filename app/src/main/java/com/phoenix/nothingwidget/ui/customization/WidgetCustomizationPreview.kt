package com.phoenix.nothingwidget.ui.customization

import android.appwidget.AppWidgetHostView
import android.util.Log
import android.widget.RemoteViews
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.isTransparent
import com.phoenix.nothingwidget.ui.theme.AppTheme
import com.phoenix.nothingwidget.widgets.calendar.CalendarConfig
import com.phoenix.nothingwidget.widgets.device_health.DeviceHealthConfig
import com.phoenix.nothingwidget.widgets.focus_session.FocusSessionConfig
import com.phoenix.nothingwidget.widgets.quick_actions.QuickActionsConfig
import com.phoenix.nothingwidget.widgets.quick_actions.QuickActionsPreview
import com.phoenix.nothingwidget.widgets.rectangular_clock.RectangularClockConfig
import com.phoenix.nothingwidget.widgets.screen_time_large.ScreenTimeLargeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/**
 * Live Customize-screen preview.
 *
 * Quick Actions uses a Compose-only strip ([QuickActionsPreview]): AppWidgetHostView
 * fails on its HorizontalScrollView layout ("Couldn't add widget").
 * Other widgets still host RemoteViews at a home-screen-like cell size.
 */
@Composable
fun WidgetCustomizationPreview(
    customization: WidgetCustomization,
    config: WidgetCustomizationConfig,
    modifier: Modifier = Modifier.height(PREVIEW_AREA_HEIGHT),
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (isTransparent(config.backgroundColor)) {
                    Modifier.drawBehind {
                        drawRect(Color(0xFF303036))
                        val cell = 12.dp.toPx()
                        var row = 0
                        var y = 0f
                        while (y < size.height) {
                            var col = 0
                            var x = 0f
                            while (x < size.width) {
                                if ((row + col) % 2 == 0) {
                                    drawRect(Color(0xFF3D3D45), topLeft = Offset(x, y), size = Size(cell, cell))
                                }
                                x += cell
                                col++
                            }
                            y += cell
                            row++
                        }
                    }
                } else {
                    Modifier.background(colors.previewSurface)
                },
            )
            .border(1.dp, colors.previewBorder, shape),
    ) {
        if (customization.widgetId == QuickActionsConfig.WIDGET_ID) {
            QuickActionsPreview(
                config = config,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        } else {
            val app = LocalContext.current.applicationContext
            var previewTick by remember(customization.widgetId) { mutableLongStateOf(0L) }
            LaunchedEffect(customization.widgetId) {
                delay(60_000L - (System.currentTimeMillis() % 60_000L))
                while (isActive) {
                    previewTick++
                    delay(60_000L)
                }
            }
            val preview by produceState<Result<RemoteViews>?>(null, customization, config, previewTick) {
                value = withContext(Dispatchers.IO) {
                    runCatching { customization.previewViews(app, config) }
                        .onFailure { Log.w("WidgetPreview", "Could not prepare widget preview", it) }
                }
            }
            val views = preview?.getOrNull()
            if (views == null) {
                Text(
                    if (preview == null) "Loading preview" else "Preview unavailable",
                    color = colors.textSecondary,
                )
            } else {
                val (width, height) = when (customization.widgetId) {
                    FocusSessionConfig.WIDGET_ID -> 300.dp to 202.dp
                    CalendarConfig.WIDGET_ID, DeviceHealthConfig.WIDGET_ID, RectangularClockConfig.WIDGET_ID ->
                        300.dp to 160.dp
                    ScreenTimeLargeConfig.WIDGET_ID -> 196.dp to 196.dp
                    else -> 156.dp to 156.dp
                }
                AndroidView(
                    factory = { context -> AppWidgetHostView(context).apply { setPadding(0, 0, 0, 0) } },
                    update = { host ->
                        if (host.tag !== views) {
                            host.updateAppWidget(views)
                            host.tag = views
                        }
                    },
                    modifier = Modifier.size(width, height),
                )
            }
        }
    }
}

private val PREVIEW_AREA_HEIGHT = 220.dp
