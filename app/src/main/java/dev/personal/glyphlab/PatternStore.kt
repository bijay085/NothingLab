package dev.personal.glyphlab

import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.edit
import android.os.BatteryManager
import java.util.Calendar

/** Only private on-device preferences. No storage permission or network required. */
class PatternStore(context: Context) {
    private val appContext = context.applicationContext
    val preferences: SharedPreferences = appContext.getSharedPreferences("personal_glyph_v2", Context.MODE_PRIVATE)

    var selectedId: String
        get() {
            val saved = preferences.getString(KEY_SELECTED, "custom") ?: "custom"
            if (!GlyphPatterns.isSelectable(saved)) return "custom"
            return if (saved == "custom_animation" && customAnimationJson == null) "custom" else saved
        }
        set(value) {
            require(GlyphPatterns.isSelectable(value))
            preferences.edit { putString(KEY_SELECTED, value) }
        }

    var brightness: Int
        get() = preferences.getInt(KEY_BRIGHTNESS, 55).coerceIn(1, 100)
        set(value) { preferences.edit { putInt(KEY_BRIGHTNESS, value.coerceIn(1, 100)) } }

    /** Rotation is a per-design preference: not every glyph looks right spinning. */
    fun continuousRotation(id: String = selectedId): Boolean =
        preferences.getBoolean(KEY_CONTINUOUS_ROTATION_PREFIX + id, false)

    fun setContinuousRotation(id: String, enabled: Boolean) {
        preferences.edit { putBoolean(KEY_CONTINUOUS_ROTATION_PREFIX + id, enabled) }
    }

    /** How often the charging bolt briefly blinks while charging, in seconds. */
    var chargingBlinkIntervalSec: Int
        get() = preferences.getInt(KEY_CHARGE_BLINK_SEC, 60).coerceIn(15, 180)
        set(value) { preferences.edit { putInt(KEY_CHARGE_BLINK_SEC, value.coerceIn(15, 180)) } }

    val chargingLimit: Int
        get() = preferences.getInt(KEY_CHARGING_LIMIT, 100).coerceIn(1, 100)

    fun custom(): PixelPattern = PixelPattern.decode(preferences.getString(KEY_CUSTOM, null))
        ?: PixelPattern.blank()

    fun saveCustom(pattern: PixelPattern) {
        preferences.edit { putString(KEY_CUSTOM, pattern.encode()).putString(KEY_SELECTED, "custom") }
    }

    val customAnimationJson: String?
        get() = preferences.getString(KEY_CUSTOM_ANIMATION_JSON, null)

    fun saveCustomAnimation(json: String) {
        preferences.edit {
            putString(KEY_CUSTOM_ANIMATION_JSON, json)
            putString(KEY_SELECTED, "custom_animation")
        }
    }

    var whatsappAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_WHATSAPP_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_WHATSAPP_ALERTS_ENABLED, value) } }

    var gmailAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_GMAIL_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_GMAIL_ALERTS_ENABLED, value) } }

    var instagramAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_INSTAGRAM_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_INSTAGRAM_ALERTS_ENABLED, value) } }

    var facebookAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_FACEBOOK_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_FACEBOOK_ALERTS_ENABLED, value) } }

    var messengerAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_MESSENGER_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_MESSENGER_ALERTS_ENABLED, value) } }

    var discordAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_DISCORD_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_DISCORD_ALERTS_ENABLED, value) } }

    var googleAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_GOOGLE_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_GOOGLE_ALERTS_ENABLED, value) } }

    var xboxAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_XBOX_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_XBOX_ALERTS_ENABLED, value) } }

    var youtubeAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_YOUTUBE_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_YOUTUBE_ALERTS_ENABLED, value) } }

    var redditAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_REDDIT_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_REDDIT_ALERTS_ENABLED, value) } }

    var viberAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_VIBER_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_VIBER_ALERTS_ENABLED, value) } }

    var outlookAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_OUTLOOK_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_OUTLOOK_ALERTS_ENABLED, value) } }

    var xAlertsEnabled: Boolean
        get() = preferences.getBoolean(KEY_X_ALERTS_ENABLED, true)
        set(value) { preferences.edit { putBoolean(KEY_X_ALERTS_ENABLED, value) } }

    /** Marks that a WhatsApp notification should restart the active Glyph animation. */
    fun triggerWhatsAppNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!whatsappAlertsEnabled) return
        preferences.edit {
            putLong(KEY_WHATSAPP_ALERT_UNTIL, System.currentTimeMillis() + durationMs)
             }
    }

    val whatsappNotificationActive: Boolean
        get() {
            if (!whatsappAlertsEnabled) return false
            val until = preferences.getLong(KEY_WHATSAPP_ALERT_UNTIL, 0L)
            return until > System.currentTimeMillis()
        }

    fun triggerGmailNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!gmailAlertsEnabled) return
        preferences.edit {
            putLong(KEY_GMAIL_ALERT_UNTIL, System.currentTimeMillis() + durationMs)
             }
    }

    val gmailNotificationActive: Boolean
        get() = gmailAlertsEnabled &&
            preferences.getLong(KEY_GMAIL_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerInstagramNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!instagramAlertsEnabled) return
        preferences.edit {
            putLong(KEY_INSTAGRAM_ALERT_UNTIL, System.currentTimeMillis() + durationMs)
             }
    }

    val instagramNotificationActive: Boolean
        get() = instagramAlertsEnabled &&
            preferences.getLong(KEY_INSTAGRAM_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerFacebookNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!facebookAlertsEnabled) return
        preferences.edit {
            putLong(KEY_FACEBOOK_ALERT_UNTIL, System.currentTimeMillis() + durationMs)
             }
    }

    val facebookNotificationActive: Boolean
        get() = facebookAlertsEnabled &&
            preferences.getLong(KEY_FACEBOOK_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerMessengerNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!messengerAlertsEnabled) return
        preferences.edit {
            putLong(KEY_MESSENGER_ALERT_UNTIL, System.currentTimeMillis() + durationMs)
             }
    }

    val messengerNotificationActive: Boolean
        get() = messengerAlertsEnabled &&
            preferences.getLong(KEY_MESSENGER_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerDiscordNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!discordAlertsEnabled) return
        preferences.edit { putLong(KEY_DISCORD_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val discordNotificationActive: Boolean
        get() = discordAlertsEnabled &&
            preferences.getLong(KEY_DISCORD_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerGoogleNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!googleAlertsEnabled) return
        preferences.edit { putLong(KEY_GOOGLE_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val googleNotificationActive: Boolean
        get() = googleAlertsEnabled &&
            preferences.getLong(KEY_GOOGLE_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerXboxNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!xboxAlertsEnabled) return
        preferences.edit { putLong(KEY_XBOX_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val xboxNotificationActive: Boolean
        get() = xboxAlertsEnabled &&
            preferences.getLong(KEY_XBOX_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerYoutubeNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!youtubeAlertsEnabled) return
        preferences.edit { putLong(KEY_YOUTUBE_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val youtubeNotificationActive: Boolean
        get() = youtubeAlertsEnabled &&
            preferences.getLong(KEY_YOUTUBE_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerRedditNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!redditAlertsEnabled) return
        preferences.edit { putLong(KEY_REDDIT_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val redditNotificationActive: Boolean
        get() = redditAlertsEnabled &&
            preferences.getLong(KEY_REDDIT_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerViberNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!viberAlertsEnabled) return
        preferences.edit { putLong(KEY_VIBER_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val viberNotificationActive: Boolean
        get() = viberAlertsEnabled &&
            preferences.getLong(KEY_VIBER_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerOutlookNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!outlookAlertsEnabled) return
        preferences.edit { putLong(KEY_OUTLOOK_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val outlookNotificationActive: Boolean
        get() = outlookAlertsEnabled &&
            preferences.getLong(KEY_OUTLOOK_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    fun triggerXNotification(durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!xAlertsEnabled) return
        preferences.edit { putLong(KEY_X_ALERT_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    val xNotificationActive: Boolean
        get() = xAlertsEnabled &&
            preferences.getLong(KEY_X_ALERT_UNTIL, 0L) > System.currentTimeMillis()

    private val notificationIds = listOf(
        "whatsapp_notification",
        "gmail_notification",
        "instagram_notification",
        "facebook_notification",
        "messenger_notification",
        "discord_notification",
        "google_notification",
        "xbox_notification",
        "youtube_notification",
        "reddit_notification",
        "viber_notification",
        "outlook_notification",
        "x_notification",
    )

    /**
     * Records a supported notification and makes it the temporary override. The newest active
     * notification wins; when it expires, the normal trigger/selection priority resumes.
     */
    fun triggerNotification(id: String, durationMs: Long = WHATSAPP_ALERT_DURATION_MS) {
        if (!notificationEnabled(id)) return
        when (id) {
            "whatsapp_notification" -> triggerWhatsAppNotification(durationMs)
            "gmail_notification" -> triggerGmailNotification(durationMs)
            "instagram_notification" -> triggerInstagramNotification(durationMs)
            "facebook_notification" -> triggerFacebookNotification(durationMs)
            "messenger_notification" -> triggerMessengerNotification(durationMs)
            "discord_notification" -> triggerDiscordNotification(durationMs)
            "google_notification" -> triggerGoogleNotification(durationMs)
            "xbox_notification" -> triggerXboxNotification(durationMs)
            "youtube_notification" -> triggerYoutubeNotification(durationMs)
            "reddit_notification" -> triggerRedditNotification(durationMs)
            "viber_notification" -> triggerViberNotification(durationMs)
            "outlook_notification" -> triggerOutlookNotification(durationMs)
            "x_notification" -> triggerXNotification(durationMs)
            else -> return
        }
        val now = System.currentTimeMillis()
        preferences.edit {
            putString(KEY_LAST_NOTIFICATION_ID, id)
            putLong(KEY_NOTIFICATION_LAST_AT_PREFIX + id, now)
             }
    }

    /** Returns the current notification override, if one is still active. */
    fun activeNotificationId(): String? {
        val lastId = preferences.getString(KEY_LAST_NOTIFICATION_ID, null)
        if (lastId != null && notificationActive(lastId)) return lastId
        return notificationIds
            .filter(::notificationActive)
            .maxByOrNull { id -> preferences.getLong(KEY_NOTIFICATION_LAST_AT_PREFIX + id, 0L) }
    }

    private fun notificationEnabled(id: String): Boolean = when (id) {
        "whatsapp_notification" -> whatsappAlertsEnabled
        "gmail_notification" -> gmailAlertsEnabled
        "instagram_notification" -> instagramAlertsEnabled
        "facebook_notification" -> facebookAlertsEnabled
        "messenger_notification" -> messengerAlertsEnabled
        "discord_notification" -> discordAlertsEnabled
        "google_notification" -> googleAlertsEnabled
        "xbox_notification" -> xboxAlertsEnabled
        "youtube_notification" -> youtubeAlertsEnabled
        "reddit_notification" -> redditAlertsEnabled
        "viber_notification" -> viberAlertsEnabled
        "outlook_notification" -> outlookAlertsEnabled
        "x_notification" -> xAlertsEnabled
        else -> false
    }

    private fun notificationActive(id: String): Boolean = when (id) {
        "whatsapp_notification" -> whatsappNotificationActive
        "gmail_notification" -> gmailNotificationActive
        "instagram_notification" -> instagramNotificationActive
        "facebook_notification" -> facebookNotificationActive
        "messenger_notification" -> messengerNotificationActive
        "discord_notification" -> discordNotificationActive
        "google_notification" -> googleNotificationActive
        "xbox_notification" -> xboxNotificationActive
        "youtube_notification" -> youtubeNotificationActive
        "reddit_notification" -> redditNotificationActive
        "viber_notification" -> viberNotificationActive
        "outlook_notification" -> outlookNotificationActive
        "x_notification" -> xNotificationActive
        else -> false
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

    fun triggerEnabled(id: String): Boolean = when (id) {
        "coffee_trigger" -> coffeeTriggerEnabled
        "work_notification_trigger" -> workTriggerEnabled
        "cigarette_puff_trigger" -> cigaretteTriggerEnabled
        "charging_trigger" -> chargingTriggerEnabled
        "weight_training_trigger" -> weightTrainingTriggerEnabled
        "night_night_trigger" -> nightNightTriggerEnabled
        else -> false
    }

    fun triggerSetting(id: String): String = when (id) {
        "coffee_trigger" -> preferences.getString(KEY_COFFEE_SCHEDULE, "07:00-07:30") ?: "07:00-07:30"
        "work_notification_trigger" -> preferences.getString(KEY_WORK_SCHEDULE, "09:00-17:00") ?: "09:00-17:00"
        "cigarette_puff_trigger" -> preferences.getString(KEY_CIGARETTE_SCHEDULE, "07:00-07:30") ?: "07:00-07:30"
        "charging_trigger" -> preferences.getInt(KEY_CHARGING_LIMIT, 100).toString()
        "weight_training_trigger" -> preferences.getString(KEY_WEIGHT_TRAINING_SCHEDULE, "06:00-07:00") ?: "06:00-07:00"
        "night_night_trigger" -> preferences.getString(KEY_NIGHT_NIGHT_SCHEDULE, "21:00-05:00") ?: "21:00-05:00"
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
            else -> return
        }
        if (id == "charging_trigger") {
            preferences.edit { putInt(key, value.toIntOrNull()?.coerceIn(1, 100) ?: 100) }
        } else {
            preferences.edit { putString(key, value) }
        }
    }

    val coffeeTriggerActive: Boolean
        get() = coffeeTriggerEnabled && scheduleActive(triggerSetting("coffee_trigger"))

    val workTriggerActive: Boolean
        get() = workTriggerEnabled && scheduleActive(triggerSetting("work_notification_trigger"))

    val cigaretteTriggerActive: Boolean
        get() = cigaretteTriggerEnabled && scheduleActive(triggerSetting("cigarette_puff_trigger"))

    val weightTrainingTriggerActive: Boolean
        get() = weightTrainingTriggerEnabled && scheduleActive(triggerSetting("weight_training_trigger"))

    val nightNightTriggerActive: Boolean
        get() = nightNightTriggerEnabled && scheduleActive(triggerSetting("night_night_trigger"))

    val chargingTriggerActive: Boolean
        get() {
            if (!chargingTriggerEnabled) return false
            val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return false
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val percent = (level * 100 / scale).coerceIn(0, 100)
            return plugged != 0 && status == BatteryManager.BATTERY_STATUS_CHARGING && percent < chargingLimit
        }

    private fun scheduleActive(value: String): Boolean {
        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return value.split(",").any { window ->
            val parts = window.trim().split("-")
            if (parts.size != 2) return@any false
            val start = parseMinutes(parts[0])
            val end = parseMinutes(parts[1])
            if (start == null || end == null) return@any false
            if (start <= end) currentMinutes in start until end
            else currentMinutes in start until 24 * 60 || currentMinutes in 0 until end
        }
    }

    private fun parseMinutes(value: String): Int? {
        val parts = value.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
    }

    var foregroundPreviewActive: Boolean
        get() = preferences.getBoolean(KEY_FOREGROUND_PREVIEW, false)
        set(value) { preferences.edit { putBoolean(KEY_FOREGROUND_PREVIEW, value) } }

    fun current(): PixelPattern = if (selectedId == "custom") custom()
        else GlyphPatterns.build(selectedId, appContext)

    fun favoriteGlyphIds(): Set<String> =
        preferences.getStringSet(KEY_FAVORITE_GLYPHS, emptySet()).orEmpty()


    fun setGlyphFavorite(id: String, favorite: Boolean) {
        val updated = favoriteGlyphIds().toMutableSet().apply {
            if (favorite) add(id) else remove(id)
        }
        preferences.edit { putStringSet(KEY_FAVORITE_GLYPHS, updated) }
    }

    companion object {
        const val KEY_SELECTED = "selected_pattern"
        const val KEY_CUSTOM = "custom_pattern"
        const val KEY_BRIGHTNESS = "brightness_pct"
        const val KEY_CONTINUOUS_ROTATION_PREFIX = "continuous_rotation_"
        const val KEY_CHARGE_BLINK_SEC = "charging_blink_interval_sec"
        const val KEY_FOREGROUND_PREVIEW = "foreground_preview_active"
        const val KEY_FAVORITE_GLYPHS = "favorite_glyphs"
        const val KEY_CUSTOM_ANIMATION_JSON = "custom_animation_json"
        const val KEY_WHATSAPP_ALERT_UNTIL = "whatsapp_alert_until"
        const val WHATSAPP_ALERT_DURATION_MS = 10_000L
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
    }
}
