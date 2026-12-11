package dev.personal.glyphlab

import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import androidx.core.content.edit
import android.os.BatteryManager
import java.io.File
import java.io.IOException
import java.util.Calendar

/** Only private on-device preferences. No storage permission or network required. */
class PatternStore(context: Context) {
    private val appContext = context.applicationContext
    val preferences: SharedPreferences = appContext.getSharedPreferences("personal_glyph_v2", Context.MODE_PRIVATE)

    var selectedId: String
        get() {
            val saved = preferences.getString(KEY_SELECTED, "custom") ?: "custom"
            if (!GlyphPatterns.isSelectable(saved)) return "custom"
            // A design with no file for this phone's matrix can't be shown on it.
            if (!GlyphAnimationCatalog.isAvailable(saved, GlyphDevice.isPhone3(this))) return "custom"
            return if (saved == "custom_animation" && !hasCustomAnimation()) "custom" else saved
        }
        set(value) {
            require(GlyphPatterns.isSelectable(value))
            preferences.edit { putString(KEY_SELECTED, value) }
        }

    /** Which Glyph Matrix to drive: [MODEL_AUTO] (detect), [MODEL_PHONE3] or [MODEL_4A_PRO]. */
    var glyphMatrixModel: String
        get() = preferences.getString(KEY_MATRIX_MODEL, MODEL_AUTO) ?: MODEL_AUTO
        set(value) { preferences.edit { putString(KEY_MATRIX_MODEL, value) } }

    var brightness: Int
        get() = preferences.getInt(KEY_BRIGHTNESS, 55).coerceIn(1, 100)
        set(value) { preferences.edit { putInt(KEY_BRIGHTNESS, value.coerceIn(1, 100)) } }

    /** Rotation is a per-design preference: not every glyph looks right spinning. */
    fun continuousRotation(id: String = selectedId): Boolean =
        preferences.getBoolean(KEY_CONTINUOUS_ROTATION_PREFIX + id, false)

    val chargingLimit: Int
        get() = preferences.getInt(KEY_CHARGING_LIMIT, 100).coerceIn(1, 100)

    fun custom(): PixelPattern = PixelPattern.decode(preferences.getString(KEY_CUSTOM, null))
        ?: PixelPattern.blank()

    fun saveCustom(pattern: PixelPattern) {
        preferences.edit { putString(KEY_CUSTOM, pattern.encode()).putString(KEY_SELECTED, "custom") }
    }

    /*
     * The imported custom animation lives in its own file, not in SharedPreferences.
     * SharedPreferences keeps the whole file in memory and rewrites all of it on every edit,
     * so a large JSON there was rewritten to disk on every notification, toggle and trigger.
     * Preferences only hold a small revision number (also the "has a custom animation" flag).
     */
    private val customAnimationFile: File
        get() = File(appContext.filesDir, CUSTOM_ANIMATION_FILE)

    init {
        // One-time migration for installs that stored the JSON in preferences.
        if (preferences.contains(KEY_CUSTOM_ANIMATION_JSON)) migrateLegacyCustomAnimation()
    }

    /** In-memory check (no disk access), cheap enough for every Glyph tick. */
    private fun hasCustomAnimation(): Boolean =
        preferences.contains(KEY_CUSTOM_ANIMATION_REVISION) ||
            preferences.contains(KEY_CUSTOM_ANIMATION_JSON)

    val customAnimationJson: String?
        get() {
            if (preferences.contains(KEY_CUSTOM_ANIMATION_JSON)) return migrateLegacyCustomAnimation()
            if (!preferences.contains(KEY_CUSTOM_ANIMATION_REVISION)) return null
            return try {
                customAnimationFile.readText()
            } catch (_: IOException) {
                null
            }
        }

    fun saveCustomAnimation(json: String) {
        writeCustomAnimationFile(json)
        preferences.edit {
            // A new revision value also tells the AOD service to reload when the same id is
            // re-imported while already selected (the selected id itself doesn't change).
            putLong(KEY_CUSTOM_ANIMATION_REVISION, System.currentTimeMillis())
            putString(KEY_SELECTED, "custom_animation")
        }
    }

    private fun migrateLegacyCustomAnimation(): String? {
        val legacy = preferences.getString(KEY_CUSTOM_ANIMATION_JSON, null)
        if (legacy != null) {
            try {
                writeCustomAnimationFile(legacy)
            } catch (_: IOException) {
                return legacy // keep the preference copy; try again next time
            }
        }
        preferences.edit {
            remove(KEY_CUSTOM_ANIMATION_JSON)
            if (legacy != null) putLong(KEY_CUSTOM_ANIMATION_REVISION, System.currentTimeMillis())
        }
        return legacy
    }

    /** Write to a temp file, then rename, so a reader never sees a half-written animation. */
    private fun writeCustomAnimationFile(json: String) {
        val target = customAnimationFile
        val temp = File(appContext.filesDir, "$CUSTOM_ANIMATION_FILE.tmp")
        temp.writeText(json)
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
    }

    private fun alertEnabled(key: String) = preferences.getBoolean(key, true)
    private fun setAlertEnabled(key: String, value: Boolean) = preferences.edit { putBoolean(key, value) }

    /** Whether alerts for a notification glyph id (e.g. "gmail_notification") are on. */
    fun notificationAlertsEnabled(id: String): Boolean =
        NOTIFICATION_KEYS[id]?.let { alertEnabled(it.enabledKey) } ?: false

    fun setNotificationAlertsEnabled(id: String, enabled: Boolean) {
        NOTIFICATION_KEYS[id]?.let { setAlertEnabled(it.enabledKey, enabled) }
    }

    /**
     * Records a supported notification and makes it the temporary override. The newest active
     * notification wins; when it expires, the normal trigger/selection priority resumes.
     */
    fun triggerNotification(
        id: String,
        durationMs: Long = NOTIFICATION_DURATION_MS,
    ) {
        val keys = NOTIFICATION_KEYS[id] ?: return
        if (!alertEnabled(keys.enabledKey)) return
        // No file for this phone's matrix (e.g. a Phone (3)-only app on the 4a Pro): nothing to show.
        if (!GlyphAnimationCatalog.isAvailable(id, GlyphDevice.isPhone3(this))) return
        val now = System.currentTimeMillis()
        preferences.edit {
            putLong(keys.untilKey, now + durationMs)
            putString(KEY_LAST_NOTIFICATION_ID, id)
            putLong(KEY_NOTIFICATION_LAST_AT_PREFIX + id, now)
        }
    }

    /** Days a scheduled trigger runs on, as a bitmask: bit 0 = Monday ... bit 6 = Sunday. */
    fun triggerDays(id: String): Int =
        preferences.getInt(KEY_TRIGGER_DAYS_PREFIX + id, ALL_DAYS).and(ALL_DAYS).takeIf { it != 0 } ?: ALL_DAYS

    fun setTriggerDays(id: String, mask: Int) {
        preferences.edit { putInt(KEY_TRIGGER_DAYS_PREFIX + id, mask.and(ALL_DAYS).takeIf { it != 0 } ?: ALL_DAYS) }
    }

    /** Returns the current notification override, if one is still active. */
    fun activeNotificationId(now: Long = System.currentTimeMillis()): String? {
        val lastId = preferences.getString(KEY_LAST_NOTIFICATION_ID, null)
        if (lastId != null && notificationActive(lastId, now)) return lastId
        var best: String? = null
        var bestAt = Long.MIN_VALUE
        for (id in NOTIFICATION_KEYS.keys) {
            if (!notificationActive(id, now)) continue
            val at = preferences.getLong(KEY_NOTIFICATION_LAST_AT_PREFIX + id, 0L)
            if (best == null || at > bestAt) {
                best = id
                bestAt = at
            }
        }
        return best
    }

    private fun notificationActive(id: String, now: Long): Boolean {
        val keys = NOTIFICATION_KEYS[id] ?: return false
        return alertEnabled(keys.enabledKey) && preferences.getLong(keys.untilKey, 0L) > now
    }

    var coffeeTriggerEnabled: Boolean
        get() = preferences.getBoolean(KEY_COFFEE_TRIGGER_ENABLED, false)
        set(value) { preferences.edit { putBoolean(KEY_COFFEE_TRIGGER_ENABLED, value) } }

    var workTriggerEnabled: Boolean
        get() = preferences.getBoolean(KEY_WORK_TRIGGER_ENABLED, false)
        set(value) { preferences.edit { putBoolean(KEY_WORK_TRIGGER_ENABLED, value) } }

    var cigaretteTriggerEnabled: Boolean
        get() = preferences.getBoolean(KEY_CIGARETTE_TRIGGER_ENABLED, false)
        set(value) { preferences.edit { putBoolean(KEY_CIGARETTE_TRIGGER_ENABLED, value) } }

    var chargingTriggerEnabled: Boolean
        get() = preferences.getBoolean(KEY_CHARGING_TRIGGER_ENABLED, false)
        set(value) { preferences.edit { putBoolean(KEY_CHARGING_TRIGGER_ENABLED, value) } }

    var weightTrainingTriggerEnabled: Boolean
        get() = preferences.getBoolean(KEY_WEIGHT_TRAINING_TRIGGER_ENABLED, false)
        set(value) { preferences.edit { putBoolean(KEY_WEIGHT_TRAINING_TRIGGER_ENABLED, value) } }

    var nightNightTriggerEnabled: Boolean
        get() = preferences.getBoolean(KEY_NIGHT_NIGHT_TRIGGER_ENABLED, false)
        set(value) { preferences.edit { putBoolean(KEY_NIGHT_NIGHT_TRIGGER_ENABLED, value) } }

    var waterTriggerEnabled: Boolean
        get() = preferences.getBoolean(KEY_WATER_TRIGGER_ENABLED, false)
        set(value) { preferences.edit { putBoolean(KEY_WATER_TRIGGER_ENABLED, value) } }

    /** Chosen Phone (3) animation variant for a notification/trigger slot, or null = default. */
    fun variantKey(id: String): String? = preferences.getString(KEY_VARIANT_PREFIX + id, null)

    fun setVariantKey(id: String, key: String) {
        preferences.edit { putString(KEY_VARIANT_PREFIX + id, key) }
    }

    fun triggerEnabled(id: String): Boolean = when (id) {
        "coffee_trigger" -> coffeeTriggerEnabled
        "work_notification_trigger" -> workTriggerEnabled
        "cigarette_puff_trigger" -> cigaretteTriggerEnabled
        "charging_trigger" -> chargingTriggerEnabled
        "weight_training_trigger" -> weightTrainingTriggerEnabled
        "night_night_trigger" -> nightNightTriggerEnabled
        "water_reminder_trigger" -> waterTriggerEnabled
        else -> false
    }

    fun triggerSetting(id: String): String = when (id) {
        "coffee_trigger" -> preferences.getString(KEY_COFFEE_SCHEDULE, "07:00-07:30") ?: "07:00-07:30"
        "work_notification_trigger" -> preferences.getString(KEY_WORK_SCHEDULE, "09:00-17:00") ?: "09:00-17:00"
        "cigarette_puff_trigger" -> preferences.getString(KEY_CIGARETTE_SCHEDULE, "07:00-07:30") ?: "07:00-07:30"
        "charging_trigger" -> preferences.getInt(KEY_CHARGING_LIMIT, 100).toString()
        "weight_training_trigger" -> preferences.getString(KEY_WEIGHT_TRAINING_SCHEDULE, "06:00-07:00") ?: "06:00-07:00"
        "night_night_trigger" -> preferences.getString(KEY_NIGHT_NIGHT_SCHEDULE, "21:00-05:00") ?: "21:00-05:00"
        "water_reminder_trigger" -> preferences.getString(KEY_WATER_SCHEDULE, "10:00-10:30") ?: "10:00-10:30"
        else -> ""
    }

    fun setTriggerEnabled(id: String, enabled: Boolean) {
        when (id) {
            "coffee_trigger" -> coffeeTriggerEnabled = enabled
            "work_notification_trigger" -> workTriggerEnabled = enabled
            "cigarette_puff_trigger" -> cigaretteTriggerEnabled = enabled
            "charging_trigger" -> chargingTriggerEnabled = enabled
            "weight_training_trigger" -> weightTrainingTriggerEnabled = enabled
            "night_night_trigger" -> nightNightTriggerEnabled = enabled
            "water_reminder_trigger" -> waterTriggerEnabled = enabled
        }
    }

    fun setTriggerSetting(id: String, value: String) {
        val key = when (id) {
            "coffee_trigger" -> KEY_COFFEE_SCHEDULE
            "work_notification_trigger" -> KEY_WORK_SCHEDULE
            "cigarette_puff_trigger" -> KEY_CIGARETTE_SCHEDULE
            "charging_trigger" -> KEY_CHARGING_LIMIT
            "weight_training_trigger" -> KEY_WEIGHT_TRAINING_SCHEDULE
            "night_night_trigger" -> KEY_NIGHT_NIGHT_SCHEDULE
            "water_reminder_trigger" -> KEY_WATER_SCHEDULE
            else -> return
        }
        if (id == "charging_trigger") {
            preferences.edit { putInt(key, value.toIntOrNull()?.coerceIn(1, 100) ?: 100) }
        } else {
            preferences.edit { putString(key, value) }
        }
    }

    val coffeeTriggerActive: Boolean
        get() = coffeeTriggerEnabled && scheduleActive("coffee_trigger")

    val workTriggerActive: Boolean
        get() = workTriggerEnabled && scheduleActive("work_notification_trigger")

    val cigaretteTriggerActive: Boolean
        get() = cigaretteTriggerEnabled && scheduleActive("cigarette_puff_trigger")

    val weightTrainingTriggerActive: Boolean
        get() = weightTrainingTriggerEnabled && scheduleActive("weight_training_trigger")

    val nightNightTriggerActive: Boolean
        get() = nightNightTriggerEnabled && scheduleActive("night_night_trigger")

    val waterTriggerActive: Boolean
        get() = waterTriggerEnabled && scheduleActive("water_reminder_trigger")

    private fun scheduleActive(triggerId: String): Boolean =
        scheduleActive(triggerSetting(triggerId), triggerDays(triggerId))

    /**
     * Uses an already-known ACTION_BATTERY_CHANGED broadcast so callers that receive it
     * themselves avoid a sticky-broadcast IPC per check.
     */
    fun chargingTriggerActive(batteryState: Intent?): Boolean {
        if (!chargingTriggerEnabled || batteryState == null) return false
        val plugged = batteryState.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val status = batteryState.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val level = batteryState.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryState.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = (level * 100 / scale).coerceIn(0, 100)
        return plugged != 0 && status == BatteryManager.BATTERY_STATUS_CHARGING && percent < chargingLimit
    }

    /**
     * Whether now falls in any of the comma-separated "HH:mm-HH:mm" windows on an allowed day
     * ([days] bitmask, Monday = bit 0). A window that crosses midnight belongs to the day it
     * *started* on, so "21:00-05:00" on Monday only is active until 05:00 Tuesday.
     */
    private fun scheduleActive(value: String, days: Int): Boolean {
        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val today = (now.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Calendar: Sunday = 1 -> Monday = 0
        return windowsActive(value, days, currentMinutes, today)
    }

    var foregroundPreviewActive: Boolean
        get() = preferences.getBoolean(KEY_FOREGROUND_PREVIEW, false)
        set(value) { preferences.edit { putBoolean(KEY_FOREGROUND_PREVIEW, value) } }

    fun current(id: String): PixelPattern = if (id == "custom") custom()
        else GlyphPatterns.build(id, appContext)

    fun favoriteGlyphIds(): Set<String> =
        preferences.getStringSet(KEY_FAVORITE_GLYPHS, emptySet()).orEmpty()


    fun setGlyphFavorite(id: String, favorite: Boolean) {
        val updated = favoriteGlyphIds().toMutableSet().apply {
            if (favorite) add(id) else remove(id)
        }
        preferences.edit { putStringSet(KEY_FAVORITE_GLYPHS, updated) }
    }

    private class NotificationKeys(val enabledKey: String, val untilKey: String)

    companion object {
        const val KEY_SELECTED = "selected_pattern"
        const val KEY_CUSTOM = "custom_pattern"
        const val KEY_BRIGHTNESS = "brightness_pct"
        const val KEY_MATRIX_MODEL = "glyph_matrix_model"
        const val MODEL_AUTO = "auto"
        const val MODEL_PHONE3 = "phone3"
        const val MODEL_4A_PRO = "4a_pro"
        const val KEY_CONTINUOUS_ROTATION_PREFIX = "continuous_rotation_"
        const val KEY_FOREGROUND_PREVIEW = "foreground_preview_active"
        const val KEY_FAVORITE_GLYPHS = "favorite_glyphs"
        /** Legacy: the JSON used to be stored here; migrated to [CUSTOM_ANIMATION_FILE]. */
        const val KEY_CUSTOM_ANIMATION_JSON = "custom_animation_json"
        const val KEY_CUSTOM_ANIMATION_REVISION = "custom_animation_revision"
        private const val CUSTOM_ANIMATION_FILE = "custom_animation.json"
        const val KEY_WHATSAPP_ALERT_UNTIL = "whatsapp_alert_until"
        const val NOTIFICATION_DURATION_MS = 10_000L
        const val ALL_DAYS = 0b1111111
        const val KEY_TRIGGER_DAYS_PREFIX = "trigger_days_"
        const val KEY_VARIANT_PREFIX = "variant_"
        const val KEY_WHATSAPP_ALERTS_ENABLED = "whatsapp_alerts_enabled"
        const val KEY_GMAIL_ALERT_UNTIL = "gmail_alert_until"
        const val KEY_GMAIL_ALERTS_ENABLED = "gmail_alerts_enabled"
        const val KEY_INSTAGRAM_ALERT_UNTIL = "instagram_alert_until"
        const val KEY_INSTAGRAM_ALERTS_ENABLED = "instagram_alerts_enabled"
        const val KEY_FACEBOOK_ALERT_UNTIL = "facebook_alert_until"
        const val KEY_FACEBOOK_ALERTS_ENABLED = "facebook_alerts_enabled"
        const val KEY_MESSENGER_ALERT_UNTIL = "messenger_alert_until"
        const val KEY_MESSENGER_ALERTS_ENABLED = "messenger_alerts_enabled"
        const val KEY_DISCORD_ALERT_UNTIL = "discord_alert_until"
        const val KEY_DISCORD_ALERTS_ENABLED = "discord_alerts_enabled"
        const val KEY_GOOGLE_ALERT_UNTIL = "google_alert_until"
        const val KEY_GOOGLE_ALERTS_ENABLED = "google_alerts_enabled"
        const val KEY_XBOX_ALERT_UNTIL = "xbox_alert_until"
        const val KEY_XBOX_ALERTS_ENABLED = "xbox_alerts_enabled"
        const val KEY_YOUTUBE_ALERT_UNTIL = "youtube_alert_until"
        const val KEY_YOUTUBE_ALERTS_ENABLED = "youtube_alerts_enabled"
        const val KEY_REDDIT_ALERT_UNTIL = "reddit_alert_until"
        const val KEY_REDDIT_ALERTS_ENABLED = "reddit_alerts_enabled"
        const val KEY_VIBER_ALERT_UNTIL = "viber_alert_until"
        const val KEY_VIBER_ALERTS_ENABLED = "viber_alerts_enabled"
        const val KEY_OUTLOOK_ALERT_UNTIL = "outlook_alert_until"
        const val KEY_OUTLOOK_ALERTS_ENABLED = "outlook_alerts_enabled"
        const val KEY_X_ALERT_UNTIL = "x_alert_until"
        const val KEY_X_ALERTS_ENABLED = "x_alerts_enabled"
        const val KEY_LAST_NOTIFICATION_ID = "last_notification_override_id"
        const val KEY_NOTIFICATION_LAST_AT_PREFIX = "notification_last_at_"
        const val KEY_COFFEE_TRIGGER_ENABLED = "coffee_trigger_enabled"
        const val KEY_COFFEE_SCHEDULE = "coffee_schedule"
        const val KEY_WORK_TRIGGER_ENABLED = "work_trigger_enabled"
        const val KEY_WORK_SCHEDULE = "work_schedule"
        const val KEY_CIGARETTE_TRIGGER_ENABLED = "cigarette_trigger_enabled"
        const val KEY_CIGARETTE_SCHEDULE = "cigarette_schedule"
        const val KEY_CHARGING_TRIGGER_ENABLED = "charging_trigger_enabled"
        const val KEY_CHARGING_LIMIT = "charging_limit"
        const val KEY_WEIGHT_TRAINING_TRIGGER_ENABLED = "weight_training_trigger_enabled"
        const val KEY_WEIGHT_TRAINING_SCHEDULE = "weight_training_schedule"
        const val KEY_NIGHT_NIGHT_TRIGGER_ENABLED = "night_night_trigger_enabled"
        const val KEY_NIGHT_NIGHT_SCHEDULE = "night_night_schedule"
        const val KEY_WATER_TRIGGER_ENABLED = "water_trigger_enabled"
        const val KEY_WATER_SCHEDULE = "water_schedule"

        /** Notification override id -> its preference keys, in fallback priority order. */
        private val NOTIFICATION_KEYS: Map<String, NotificationKeys> = linkedMapOf(
            "whatsapp_notification" to NotificationKeys(KEY_WHATSAPP_ALERTS_ENABLED, KEY_WHATSAPP_ALERT_UNTIL),
            "gmail_notification" to NotificationKeys(KEY_GMAIL_ALERTS_ENABLED, KEY_GMAIL_ALERT_UNTIL),
            "instagram_notification" to NotificationKeys(KEY_INSTAGRAM_ALERTS_ENABLED, KEY_INSTAGRAM_ALERT_UNTIL),
            "facebook_notification" to NotificationKeys(KEY_FACEBOOK_ALERTS_ENABLED, KEY_FACEBOOK_ALERT_UNTIL),
            "messenger_notification" to NotificationKeys(KEY_MESSENGER_ALERTS_ENABLED, KEY_MESSENGER_ALERT_UNTIL),
            "discord_notification" to NotificationKeys(KEY_DISCORD_ALERTS_ENABLED, KEY_DISCORD_ALERT_UNTIL),
            "google_notification" to NotificationKeys(KEY_GOOGLE_ALERTS_ENABLED, KEY_GOOGLE_ALERT_UNTIL),
            "xbox_notification" to NotificationKeys(KEY_XBOX_ALERTS_ENABLED, KEY_XBOX_ALERT_UNTIL),
            "youtube_notification" to NotificationKeys(KEY_YOUTUBE_ALERTS_ENABLED, KEY_YOUTUBE_ALERT_UNTIL),
            "reddit_notification" to NotificationKeys(KEY_REDDIT_ALERTS_ENABLED, KEY_REDDIT_ALERT_UNTIL),
            "viber_notification" to NotificationKeys(KEY_VIBER_ALERTS_ENABLED, KEY_VIBER_ALERT_UNTIL),
            "outlook_notification" to NotificationKeys(KEY_OUTLOOK_ALERTS_ENABLED, KEY_OUTLOOK_ALERT_UNTIL),
            "x_notification" to NotificationKeys(KEY_X_ALERTS_ENABLED, KEY_X_ALERT_UNTIL),
            // Phone (3)-only apps (their animations exist only for the Phone (3) matrix).
            "phonepe_notification" to NotificationKeys("phonepe_alerts_enabled", "phonepe_alert_until"),
            "twitch_notification" to NotificationKeys("twitch_alerts_enabled", "twitch_alert_until"),
            "threads_notification" to NotificationKeys("threads_alerts_enabled", "threads_alert_until"),
            "tiktok_notification" to NotificationKeys("tiktok_alerts_enabled", "tiktok_alert_until"),
            "linkedin_notification" to NotificationKeys("linkedin_alerts_enabled", "linkedin_alert_until"),
            "telegram_notification" to NotificationKeys("telegram_alerts_enabled", "telegram_alert_until"),
            "spotify_notification" to NotificationKeys("spotify_alerts_enabled", "spotify_alert_until"),
            "teams_notification" to NotificationKeys("teams_alerts_enabled", "teams_alert_until"),
            "snapchat_notification" to NotificationKeys("snapchat_alerts_enabled", "snapchat_alert_until"),
        )

        val NOTIFICATION_UNTIL_KEYS: Set<String> = NOTIFICATION_KEYS.values.mapTo(HashSet()) { it.untilKey }
        val NOTIFICATION_ENABLED_KEYS: Set<String> = NOTIFICATION_KEYS.values.mapTo(HashSet()) { it.enabledKey }
    }
}

/**
 * True if [currentMinutes] on weekday [today] (Monday = 0) falls in any comma-separated
 * "HH:mm-HH:mm" window of [value] on an allowed day ([days] bitmask, Monday = bit 0).
 * A window crossing midnight belongs to the day it started on.
 */
internal fun windowsActive(value: String, days: Int, currentMinutes: Int, today: Int): Boolean {
    fun allowed(day: Int) = days and (1 shl day) != 0
    return value.split(",").any { window ->
        val parts = window.trim().split("-")
        if (parts.size != 2) return@any false
        val start = parseMinutes(parts[0])
        val end = parseMinutes(parts[1])
        if (start == null || end == null) return@any false
        if (start <= end) {
            currentMinutes in start until end && allowed(today)
        } else {
            (currentMinutes in start until 24 * 60 && allowed(today)) ||
                (currentMinutes in 0 until end && allowed((today + 6) % 7))
        }
    }
}

private fun parseMinutes(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
}