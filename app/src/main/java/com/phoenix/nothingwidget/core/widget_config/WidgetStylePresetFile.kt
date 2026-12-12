package com.phoenix.nothingwidget.core.widget_config

import java.io.InputStream
import java.io.OutputStream
import org.json.JSONObject

/** Portable styles contain only customization settings for one widget type. */
object WidgetStylePresetFile {
    private const val FORMAT = "nothing-lab-widget-preset"
    private const val VERSION = 1
    private const val MAX_BYTES = 64 * 1024

    fun write(output: OutputStream, config: WidgetCustomizationConfig) {
        val elements = JSONObject()
        for ((id, style) in config.elements) {
            elements.put(id, JSONObject()
                .put("color", style.textColor)
                .put("font", style.fontFamily)
                .put("size", style.fontSize)
                .put("weight", style.fontWeight)
                .put("enabled", style.enabled)
                .put("icon", style.iconStyle ?: JSONObject.NULL))
        }
        val bytes = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("widget", config.widgetId)
            .put("background", config.backgroundColor)
            .put("elements", elements)
            .toString(2)
            .toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "Widget preset is too large." }
        output.write(bytes)
    }

    data class Loaded(val config: WidgetCustomizationConfig, val defaultsUsed: List<String>)

    fun read(input: InputStream, widget: WidgetCustomization): Loaded {
        val bytes = input.readNBytes(MAX_BYTES + 1)
        require(bytes.size <= MAX_BYTES) { "Widget preset is too large." }
        val root = JSONObject(bytes.toString(Charsets.UTF_8))
        require(root.opt("format") == FORMAT && root.opt("version") == VERSION) {
            "Choose a supported Nothing Lab widget preset."
        }
        require(root.opt("widget") == widget.widgetId) { "This preset is for a different widget type." }
        val background = root.opt("background") as? Int
            ?: throw IllegalArgumentException("The preset has an invalid background color.")
        val elements = root.getJSONObject("elements")
        val specs = widget.elementSpecs.associateBy { it.elementId }
        val defaultsUsed = mutableListOf<String>()
        val config = widget.defaults.copy(
            backgroundColor = background,
            elements = widget.defaults.elements.mapValues { (id, fallback) ->
                val spec = specs[id]
                val label = spec?.title ?: id
                val saved = elements.optJSONObject(id) ?: run {
                    defaultsUsed += "$label: all settings"
                    return@mapValues fallback
                }
                fun <T> valueOrDefault(value: T?, default: T, field: String): T {
                    if (value != null) return value
                    defaultsUsed += "$label: $field"
                    return default
                }

                val font = (saved.opt("font") as? String)?.takeIf { value ->
                    value == fallback.fontFamily || spec?.fontChoices?.any { it.key == value } == true
                }
                val size = (saved.opt("size") as? Int)?.takeIf { value ->
                    value == fallback.fontSize || spec?.sizeChoices?.any { it.sizeSp == value } == true
                }
                val weight = (saved.opt("weight") as? String)?.takeIf {
                    it == ElementStyleConfig.FONT_WEIGHT_NORMAL || it == ElementStyleConfig.FONT_WEIGHT_LIGHT
                }
                val icon = (saved.opt("icon") as? String)?.takeIf { value ->
                    value == fallback.iconStyle || spec?.iconStyleChoices?.any { it.key == value } == true ||
                        (spec?.customInputLabel != null && value.toIntOrNull()?.let { it in 1..180 } == true)
                }
                fallback.copy(
                    textColor = valueOrDefault(saved.opt("color") as? Int, fallback.textColor, "color"),
                    fontFamily = valueOrDefault(font, fallback.fontFamily, "font"),
                    fontSize = valueOrDefault(size, fallback.fontSize, "size"),
                    fontWeight = valueOrDefault(weight, fallback.fontWeight, "weight"),
                    enabled = valueOrDefault(saved.opt("enabled") as? Boolean, fallback.enabled, "visibility"),
                    iconStyle = if (saved.has("icon") && saved.isNull("icon") && fallback.iconStyle == null) null
                        else valueOrDefault(icon, fallback.iconStyle, "style"),
                )
            },
        )
        return Loaded(config, defaultsUsed)
    }
}
