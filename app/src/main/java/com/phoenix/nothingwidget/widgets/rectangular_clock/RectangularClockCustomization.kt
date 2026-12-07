package com.phoenix.nothingwidget.widgets.rectangular_clock

import android.content.Context
import android.widget.RemoteViews
import com.phoenix.nothingwidget.core.widget_config.ColorChoice
import com.phoenix.nothingwidget.core.widget_config.ElementProperty
import com.phoenix.nothingwidget.core.widget_config.ElementSpec
import com.phoenix.nothingwidget.core.widget_config.ElementStyleConfig
import com.phoenix.nothingwidget.core.widget_config.FontChoice
import com.phoenix.nothingwidget.core.widget_config.IconStyleChoice
import com.phoenix.nothingwidget.core.widget_config.SizeChoice
import com.phoenix.nothingwidget.core.widget_config.StylePresets
import com.phoenix.nothingwidget.core.widget_config.ToggleChoice
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomization
import com.phoenix.nothingwidget.core.widget_config.WidgetCustomizationConfig

/**
 * Rectangular Clock style model for the shared Customize screen / DataStore.
 * Keys: `rectangular_clock.<element>.color|font|size|weight|enabled|icon_style`
 */
object RectangularClockCustomization : WidgetCustomization {

    const val ELEMENT_TIME = "time"
    const val ELEMENT_AMPM = "ampm"
    const val ELEMENT_DAY = "day"
    const val ELEMENT_DATE = "date"
    const val ELEMENT_ALARM = "alarm"
    const val ELEMENT_ALARM_ICON = "alarm_icon"
    const val ELEMENT_GLOW = "glow"
    const val ELEMENT_LAYOUT = "layout"
    const val ELEMENT_CORNER = "corner"

    const val COLOR_DARK = 0xFF09090B.toInt()
    const val COLOR_DARK_NAVY = StylePresets.DARK_NAVY
    const val COLOR_BLACK = StylePresets.BLACK

    const val WEIGHT_REGULAR = "regular"
    const val WEIGHT_BOLD = "bold"

    const val LAYOUT_SPLIT = "split"
    const val LAYOUT_CENTERED = "centered"

    const val CORNER_SMALL = "corner_s"
    const val CORNER_MEDIUM = "corner_m"
    const val CORNER_LARGE = "corner_l"

    const val GLOW_LOW = "glow_low"
    const val GLOW_MEDIUM = "glow_medium"
    const val GLOW_HIGH = "glow_high"

    private val timeFonts = listOf(
        FontChoice("NDot", StylePresets.FONT_NDOT),
        FontChoice("Digital", StylePresets.FONT_DIGITAL),
        FontChoice("Futuristic", StylePresets.FONT_FUTURISTIC),
        FontChoice("Pixel Mono", StylePresets.FONT_PIXEL_MONO),
        FontChoice("Spooky", StylePresets.FONT_DARK_SPOOKY),
    )

    private val ampmFonts = listOf(
        FontChoice("NDot", StylePresets.FONT_NDOT),
        FontChoice("Clean", StylePresets.FONT_CLEAN),
        FontChoice("Digital", StylePresets.FONT_DIGITAL),
        FontChoice("Pixel Mono", StylePresets.FONT_PIXEL_MONO),
    )

    private val dateFonts = listOf(
        FontChoice("Clean", StylePresets.FONT_CLEAN),
        FontChoice("Futuristic", StylePresets.FONT_FUTURISTIC),
        FontChoice("Pixel Mono", StylePresets.FONT_PIXEL_MONO),
    )

    private val alarmFonts = listOf(
        FontChoice("Clean", StylePresets.FONT_CLEAN),
        FontChoice("Digital", StylePresets.FONT_DIGITAL),
        FontChoice("Pixel Mono", StylePresets.FONT_PIXEL_MONO),
    )

    override val widgetId: String = RectangularClockConfig.WIDGET_ID

    override val defaults = WidgetCustomizationConfig(
        widgetId = widgetId,
        backgroundColor = COLOR_DARK,
        elements = mapOf(
            ELEMENT_TIME to ElementStyleConfig(
                elementId = ELEMENT_TIME,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_NDOT,
                fontSize = 80,
                fontWeight = ElementStyleConfig.FONT_WEIGHT_NORMAL,
                iconStyle = WEIGHT_REGULAR,
            ),
            ELEMENT_AMPM to ElementStyleConfig(
                elementId = ELEMENT_AMPM,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_NDOT,
                fontSize = 11,
            ),
            ELEMENT_DAY to ElementStyleConfig(
                elementId = ELEMENT_DAY,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 13,
            ),
            ELEMENT_DATE to ElementStyleConfig(
                elementId = ELEMENT_DATE,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 13,
                enabled = true,
            ),
            ELEMENT_ALARM to ElementStyleConfig(
                elementId = ELEMENT_ALARM,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 13,
                fontWeight = ElementStyleConfig.FONT_WEIGHT_LIGHT,
                enabled = true,
            ),
            ELEMENT_ALARM_ICON to ElementStyleConfig(
                elementId = ELEMENT_ALARM_ICON,
                textColor = 0xFFFF3038.toInt(),
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 0,
            ),
            ELEMENT_GLOW to ElementStyleConfig(
                elementId = ELEMENT_GLOW,
                textColor = 0xFFFF3038.toInt(),
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 0,
                enabled = true,
                iconStyle = GLOW_MEDIUM,
            ),
            ELEMENT_LAYOUT to ElementStyleConfig(
                elementId = ELEMENT_LAYOUT,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 0,
                iconStyle = LAYOUT_SPLIT,
            ),
            ELEMENT_CORNER to ElementStyleConfig(
                elementId = ELEMENT_CORNER,
                textColor = StylePresets.WHITE,
                fontFamily = StylePresets.FONT_CLEAN,
                fontSize = 0,
                iconStyle = CORNER_MEDIUM,
            ),
        ),
    )

    override val backgroundChoices = listOf(
        ColorChoice("Current default", COLOR_DARK),
        ColorChoice("Dark Navy", COLOR_DARK_NAVY),
        ColorChoice("Black", COLOR_BLACK),
        ColorChoice("Transparent", 0x00000000),
    )

    override val elementSpecs = listOf(
        ElementSpec(
            elementId = ELEMENT_CORNER,
            title = "Corner Radius",
            properties = setOf(ElementProperty.ICON_STYLE),
            iconStyleChoices = listOf(
                IconStyleChoice("Small", CORNER_SMALL),
                IconStyleChoice("Medium", CORNER_MEDIUM),
                IconStyleChoice("Large", CORNER_LARGE),
            ),
        ),
        ElementSpec(
            elementId = ELEMENT_TIME,
            title = "Time",
            properties = setOf(
                ElementProperty.COLOR,
                ElementProperty.FONT,
                ElementProperty.SIZE,
                ElementProperty.ICON_STYLE,
            ),
            colorChoices = StylePresets.textColors,
            fontChoices = timeFonts,
            sizeChoices = listOf(
                SizeChoice("Small", 66),
                SizeChoice("Medium", 80),
                SizeChoice("Large", 88),
            ),
            iconStyleChoices = listOf(
                IconStyleChoice("Regular", WEIGHT_REGULAR),
                IconStyleChoice("Bold", WEIGHT_BOLD),
            ),
        ),
        ElementSpec(
            elementId = ELEMENT_AMPM,
            title = "AM / PM",
            properties = setOf(ElementProperty.COLOR, ElementProperty.FONT, ElementProperty.SIZE),
            colorChoices = StylePresets.textColors,
            fontChoices = ampmFonts,
            sizeChoices = listOf(SizeChoice("Default", 11)),
        ),
        ElementSpec(
            elementId = ELEMENT_DAY,
            title = "Day",
            properties = setOf(ElementProperty.COLOR),
            colorChoices = StylePresets.textColors,
        ),
        ElementSpec(
            elementId = ELEMENT_DATE,
            title = "Date",
            properties = setOf(
                ElementProperty.COLOR,
                ElementProperty.FONT,
                ElementProperty.SIZE,
                ElementProperty.ENABLED,
            ),
            colorChoices = StylePresets.textColors,
            fontChoices = dateFonts,
            sizeChoices = listOf(
                SizeChoice("Small", 12),
                SizeChoice("Medium", 13),
                SizeChoice("Large", 15),
            ),
            toggleChoices = listOf(
                ToggleChoice("On", true),
                ToggleChoice("Off", false),
            ),
        ),
        ElementSpec(
            elementId = ELEMENT_ALARM_ICON,
            title = "Alarm Icon",
            properties = setOf(ElementProperty.COLOR),
            colorChoices = StylePresets.textColors + ColorChoice("Red", 0xFFFF3038.toInt()),
        ),
        ElementSpec(
            elementId = ELEMENT_ALARM,
            title = "Alarm",
            properties = setOf(
                ElementProperty.COLOR,
                ElementProperty.FONT,
                ElementProperty.SIZE,
                ElementProperty.ENABLED,
            ),
            colorChoices = StylePresets.textColors + ColorChoice("Soft", StylePresets.ALARM_DEFAULT),
            fontChoices = alarmFonts,
            sizeChoices = listOf(SizeChoice("Small", 12), SizeChoice("Medium", 13)),
            toggleChoices = listOf(
                ToggleChoice("On", true),
                ToggleChoice("Off", false),
            ),
        ),
        ElementSpec(
            elementId = ELEMENT_GLOW,
            title = "Red Glow",
            properties = setOf(
                ElementProperty.ENABLED,
                ElementProperty.COLOR,
                ElementProperty.ICON_STYLE,
            ),
            colorChoices = listOf(
                ColorChoice("Red", 0xFFFF3038.toInt()),
                ColorChoice("Blue", StylePresets.BLUE),
                ColorChoice("Purple", StylePresets.PURPLE),
            ),
            toggleChoices = listOf(
                ToggleChoice("On", true),
                ToggleChoice("Off", false),
            ),
            iconStyleChoices = listOf(
                IconStyleChoice("Low", GLOW_LOW),
                IconStyleChoice("Medium", GLOW_MEDIUM),
                IconStyleChoice("High", GLOW_HIGH),
            ),
        ),
        ElementSpec(
            elementId = ELEMENT_LAYOUT,
            title = "Time Layout",
            properties = setOf(ElementProperty.ICON_STYLE),
            iconStyleChoices = listOf(
                IconStyleChoice("Left time + right date", LAYOUT_SPLIT),
                IconStyleChoice("Centered time + bottom info", LAYOUT_CENTERED),
            ),
        ),
    )

    override fun previewViews(context: Context, config: WidgetCustomizationConfig): RemoteViews =
        RectangularClockRenderer.build(context, config, interactive = false)

    override fun refresh(context: Context) = RectangularClockRenderer.renderAll(context)
}
