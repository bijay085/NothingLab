package com.phoenix.nothingwidget.widgets.calendar

import android.content.Context
import android.widget.RemoteViews
import com.phoenix.nothingwidget.core.widget_config.ColorChoice
import com.phoenix.nothingwidget.core.widget_config.ElementSpec
import com.phoenix.nothingwidget.core.widget_config.StylePresets
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig

object CalendarAgendaCustomization : WidgetCustomization {
    override val widgetId: String = CalendarAgendaConfig.WIDGET_ID

    override val defaults = WidgetCustomizationConfig(
        widgetId = widgetId,
        backgroundColor = StylePresets.BLACK,
        elements = emptyMap(),
    )

    override val backgroundChoices: List<ColorChoice> = emptyList()
    override val elementSpecs: List<ElementSpec> = emptyList()

    override fun previewViews(context: Context, config: WidgetCustomizationConfig): RemoteViews =
        CalendarAgendaRenderer.build(context)

    override fun refresh(context: Context) = CalendarAgendaRenderer.renderAll(context)
}
