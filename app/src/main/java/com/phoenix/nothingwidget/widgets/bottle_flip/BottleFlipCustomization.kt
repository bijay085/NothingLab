package com.phoenix.nothingwidget.widgets.bottle_flip

import android.content.Context
import android.widget.RemoteViews
import com.phoenix.nothingwidget.core.widget_config.ElementProperty
import com.phoenix.nothingwidget.core.widget_config.ElementSpec
import com.phoenix.nothingwidget.core.widget_config.ElementStyleConfig
import com.phoenix.nothingwidget.core.widget_config.IconStyleChoice
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig

object BottleFlipCustomization : WidgetCustomization {
    const val COLOR_DARK = 0xFF0B0B0D.toInt()
    const val COLOR_BLACK = 0xFF000000.toInt()
    const val ELEMENT_BOTTLE = "bottle"
    const val STYLE_STANDARD = "standard"
    const val STYLE_PIXELATED = "pixelated"
    const val STYLE_NO_BORDER = "no_border"

    override val widgetId: String = BottleFlipConfig.WIDGET_ID

    override val defaults = WidgetCustomizationConfig(
        widgetId = widgetId,
        backgroundColor = COLOR_DARK,
        elements = mapOf(
            ELEMENT_BOTTLE to ElementStyleConfig(
                elementId = ELEMENT_BOTTLE,
                textColor = 0xFFFFFFFF.toInt(),
                fontFamily = "clean",
                fontSize = 0,
                iconStyle = STYLE_STANDARD,
            ),
        ),
    )

    override val backgroundChoices: List<com.phoenix.nothingwidget.core.widget_config.ColorChoice> = emptyList()

    override val elementSpecs = listOf(
        ElementSpec(
            elementId = ELEMENT_BOTTLE,
            title = "Bottle style",
            properties = setOf(ElementProperty.ICON_STYLE),
            iconStyleChoices = listOf(
                IconStyleChoice("Standard", STYLE_STANDARD),
                IconStyleChoice("Pixelated", STYLE_PIXELATED),
                IconStyleChoice("No border", STYLE_NO_BORDER),
            ),
        ),
    )

    override fun previewViews(context: Context, config: WidgetCustomizationConfig): RemoteViews =
        BottleFlipRenderer.build(context, config, rotation = 0f, interactive = false)

    override fun refresh(context: Context) = BottleFlipRenderer.renderAll(context)
}
