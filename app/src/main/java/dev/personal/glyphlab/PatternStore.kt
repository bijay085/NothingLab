package dev.personal.glyphlab

import android.content.Context
import android.content.SharedPreferences

/** Only private on-device preferences. No storage permission or network required. */
class PatternStore(context: Context) {
    private val appContext = context.applicationContext
    val preferences: SharedPreferences = appContext.getSharedPreferences("personal_glyph_v2", Context.MODE_PRIVATE)

    var selectedId: String
        get() {
            val saved = preferences.getString(KEY_SELECTED, "heart") ?: "heart"
            return if (GlyphPatterns.entries.any { it.id == saved }) saved else "heart"
        }
        set(value) {
            require(GlyphPatterns.entries.any { it.id == value })
            preferences.edit().putString(KEY_SELECTED, value).apply()
        }

    var brightness: Int
        get() = preferences.getInt(KEY_BRIGHTNESS, 55).coerceIn(1, 100)
        set(value) { preferences.edit().putInt(KEY_BRIGHTNESS, value.coerceIn(1, 100)).apply() }

    /** Rotation is a per-design preference: not every glyph looks right spinning. */
    fun continuousRotation(id: String = selectedId): Boolean =
        preferences.getBoolean(KEY_CONTINUOUS_ROTATION_PREFIX + id, false)

    fun setContinuousRotation(id: String, enabled: Boolean) {
        preferences.edit().putBoolean(KEY_CONTINUOUS_ROTATION_PREFIX + id, enabled).apply()
    }

    /** How often the charging bolt briefly blinks while charging, in seconds. */
    var chargingBlinkIntervalSec: Int
        get() = preferences.getInt(KEY_CHARGE_BLINK_SEC, 60).coerceIn(15, 180)
        set(value) { preferences.edit().putInt(KEY_CHARGE_BLINK_SEC, value.coerceIn(15, 180)).apply() }

    fun custom(): PixelPattern = PixelPattern.decode(preferences.getString(KEY_CUSTOM, null))
        ?: GlyphPatterns.build("heart")

    fun saveCustom(pattern: PixelPattern) {
        preferences.edit().putString(KEY_CUSTOM, pattern.encode()).putString(KEY_SELECTED, "custom").apply()
    }

    fun current(): PixelPattern = if (selectedId == "custom") custom()
        else GlyphPatterns.build(selectedId, appContext)

    companion object {
        const val KEY_SELECTED = "selected_pattern"
        const val KEY_CUSTOM = "custom_pattern"
        const val KEY_BRIGHTNESS = "brightness_pct"
        const val KEY_CONTINUOUS_ROTATION_PREFIX = "continuous_rotation_"
        const val KEY_CHARGE_BLINK_SEC = "charging_blink_interval_sec"
    }
}
