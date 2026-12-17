package com.phoenix.nothingwidget.widgets.calendar

import android.content.Context
import android.widget.RemoteViews
import com.phoenix.nothingwidget.core.widget_config.ColorChoice
import com.phoenix.nothingwidget.core.widget_config.ElementSpec
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig
import com.phoenix.nothingwidget.core.widget_config.StylePresets

object CalendarCustomization : WidgetCustomization {
    override val widgetId: String = CalendarConfig.WIDGET_ID

    override val defaults = WidgetCustomizationConfig(
        widgetId = widgetId,
        backgroundColor = StylePresets.BLACK,
        elements = emptyMap(),
    )

    override val backgroundChoices = listOf(
        ColorChoice("Black", StylePresets.BLACK),
        ColorChoice("Dark Navy", StylePresets.DARK_NAVY),
        ColorChoice("Light", StylePresets.LIGHT),
        ColorChoice("Transparent", StylePresets.TRANSPARENT),
    )

    override val elementSpecs: List<ElementSpec> = emptyList()

    override fun previewViews(context: Context, config: WidgetCustomizationConfig): RemoteViews =
        CalendarRenderer.build(context, config, interactive = false)

    override fun refresh(context: Context) = CalendarRenderer.renderAll(context)
}
