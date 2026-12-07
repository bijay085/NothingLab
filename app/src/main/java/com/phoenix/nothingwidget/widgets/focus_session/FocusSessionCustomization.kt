package com.phoenix.nothingwidget.widgets.focus_session

import android.content.Context
import android.widget.RemoteViews
import com.phoenix.nothingwidget.core.widget_config.ColorChoice
import com.phoenix.nothingwidget.core.widget_config.ElementProperty
import com.phoenix.nothingwidget.core.widget_config.ElementSpec
import com.phoenix.nothingwidget.core.widget_config.ElementStyleConfig
import com.phoenix.nothingwidget.core.widget_config.IconStyleChoice
import com.phoenix.nothingwidget.core.widget_config.StylePresets
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationRepository

object FocusSessionCustomization : WidgetCustomization {
    const val ELEMENT_TIMER = "timer"

    override val widgetId: String = FocusSessionConfig.WIDGET_ID
    override val defaults = WidgetCustomizationConfig(
        widgetId = widgetId,
        backgroundColor = StylePresets.BLACK,
        elements = mapOf(
            ELEMENT_TIMER to ElementStyleConfig(
                elementId = ELEMENT_TIMER,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 0,
                iconStyle = FocusSessionConfig.MINUTES_25,
            ),
        ),
    )
    override val backgroundChoices: List<ColorChoice> = emptyList()
    override val elementSpecs = listOf(
        ElementSpec(
            elementId = ELEMENT_TIMER,
            title = "Timer length",
            properties = setOf(ElementProperty.ICON_STYLE),
            iconStyleChoices = listOf(
                IconStyleChoice("5 min", FocusSessionConfig.MINUTES_5),
                IconStyleChoice("15 min", FocusSessionConfig.MINUTES_15),
                IconStyleChoice("25 min", FocusSessionConfig.MINUTES_25),
                IconStyleChoice("45 min", FocusSessionConfig.MINUTES_45),
                IconStyleChoice("60 min", FocusSessionConfig.MINUTES_60),
            ),
            customInputLabel = "Custom",
        ),
    )

    fun durationMs(config: WidgetCustomizationConfig): Long =
        config.elements[ELEMENT_TIMER]?.iconStyle
            ?.toLongOrNull()
            ?.coerceIn(1L, 180L)
            ?.times(60_000L)
            ?: FocusSessionConfig.DEFAULT_DURATION_MS

    override fun previewViews(context: Context, config: WidgetCustomizationConfig): RemoteViews =
        FocusSessionRenderer.build(context, config, preview = true)

    override fun refresh(context: Context) {
        val durationMs = durationMs(
            WidgetCustomizationRepository.config(context, this),
        )
        val id = android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID
        val state = FocusSessionStateStore.read(context, id, durationMs)
        if (!state.running) {
            FocusSessionStateStore.save(
                context,
                id,
                FocusSessionStateStore.State(durationMs, 0L, false),
            )
        }
        FocusSessionRenderer.renderAll(context)
    }
}
