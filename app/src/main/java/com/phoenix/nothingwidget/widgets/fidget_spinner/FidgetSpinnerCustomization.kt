package com.phoenix.nothingwidget.widgets.fidget_spinner

import android.content.Context
import android.widget.RemoteViews
import com.phoenix.nothingwidget.core.widget_config.ElementProperty
import com.phoenix.nothingwidget.core.widget_config.ElementSpec
import com.phoenix.nothingwidget.core.widget_config.ElementStyleConfig
import com.phoenix.nothingwidget.core.widget_config.IconStyleChoice
import com.phoenix.nothingwidget.core.widget_config.StylePresets
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig

object FidgetSpinnerCustomization : WidgetCustomization {
    const val ELEMENT_SPINNER = "spinner"
    const val STYLE_RED = "red_accent"
    const val STYLE_MONO = "monochrome"
    const val STYLE_PIXELATED = "pixelated"
    const val STYLE_NO_BORDER = "no_border"

    const val COLOR_DARK = 0xFF0B0B0D.toInt()
    const val COLOR_BLACK = 0xFF000000.toInt()

    override val widgetId: String = FidgetSpinnerConfig.WIDGET_ID

    override val defaults = WidgetCustomizationConfig(
        widgetId = widgetId,
        backgroundColor = COLOR_DARK,
        elements = mapOf(
            ELEMENT_SPINNER to ElementStyleConfig(
                elementId = ELEMENT_SPINNER,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 0,
                iconStyle = STYLE_RED,
            ),
        ),
    )

    override val backgroundChoices: List<com.phoenix.nothingwidget.core.widget_config.ColorChoice> = emptyList()

    override val elementSpecs = listOf(
        ElementSpec(
            elementId = ELEMENT_SPINNER,
            title = "Spinner style",
            properties = setOf(ElementProperty.ICON_STYLE),
            iconStyleChoices = listOf(
                IconStyleChoice("Red accent", STYLE_RED),
                IconStyleChoice("Monochrome", STYLE_MONO),
                IconStyleChoice("Pixelated", STYLE_PIXELATED),
                IconStyleChoice("No border", STYLE_NO_BORDER),
            ),
        ),
    )

    override fun previewViews(context: Context, config: WidgetCustomizationConfig): RemoteViews =
        FidgetSpinnerRenderer.build(
            context = context,
            config = config,
            rotation = 0f,
            interactive = false,
        )

    override fun refresh(context: Context) = FidgetSpinnerRenderer.renderAll(context)
}
