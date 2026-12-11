package dev.personal.glyphlab

import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import androidx.core.content.edit
import android.os.BatteryManager
import android.os.Process
import java.io.File
import java.io.IOException
import java.util.Calendar

/** Only private on-device preferences. No storage permission or network required. */
class PatternStore(context: Context) {
    private val appContext = context.applicationContext
    val preferences: SharedPreferences = appContext.getSharedPreferences("personal_glyph_v2", Context.MODE_PRIVATE)

    private val phone3: Boolean get() = GlyphDevice.isPhone3(this)

    var selectedId: String
        get() {
            val saved = preferences.getString(KEY_SELECTED, "custom") ?: "custom"
            if (!GlyphPatterns.isSelectable(saved)) return "custom"
            // A design with no file for this phone's matrix can't be shown on it.
            if (!GlyphAnimationCatalog.isAvailable(saved, phone3)) return "custom"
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

    // ---- Notification Glyphs ------------------------------------------------------------------

    /** Whether alerts for a notification Glyph (e.g. "gmail_notification") are on. On by default. */
    fun notificationAlertsEnabled(id: String): Boolean =
        id in GlyphPatterns.notificationIds && preferences.getBoolean(alertsKey(id), true)

    fun setNotificationAlertsEnabled(id: String, enabled: Boolean) {
        if (id in GlyphPatterns.notificationIds) preferences.edit { putBoolean(alertsKey(id), enabled) }
    }

    /**
     * Shows notification Glyph [id] for [NOTIFICATION_DURATION_MS], replacing any one already
     * showing. Only the newest notification matters, so it is stored as a single id + end time.
     */
    fun triggerNotification(id: String) {
        if (!notificationAlertsEnabled(id)) return
        // No file for this phone's matrix (e.g. a Phone (3)-only app on the 4a Pro): nothing to show.
        if (!GlyphAnimationCatalog.isAvailable(id, phone3)) return
        val now = System.currentTimeMillis()
        preferences.edit {
            putString(KEY_NOTIFICATION_ID, id)
            putLong(KEY_NOTIFICATION_LAST_PREFIX + id, now)
            putLong(KEY_NOTIFICATION_UNTIL, now + NOTIFICATION_DURATION_MS)
        }
    }

    /** When notification Glyph [id] last started showing, or 0 if never. */
    fun notificationLastShownAt(id: String): Long =
        preferences.getLong(KEY_NOTIFICATION_LAST_PREFIX + id, 0L)

    /** Stops notification Glyph [id] early (the user opened or cleared the message). */
    fun clearNotification(id: String) {
        if (activeNotificationId() == id) preferences.edit { putLong(KEY_NOTIFICATION_UNTIL, 0L) }
    }

    /** The notification Glyph showing right now, or null. */
    fun activeNotificationId(now: Long = System.currentTimeMillis()): String? {
        if (preferences.getLong(KEY_NOTIFICATION_UNTIL, 0L) <= now) return null
        return preferences.getString(KEY_NOTIFICATION_ID, null)?.takeIf { notificationAlertsEnabled(it) }
    }

    // ---- Triggers -----------------------------------------------------------------------------

    fun triggerEnabled(id: String): Boolean =
        enabledKey(id)?.let { preferences.getBoolean(it, false) } ?: false

    fun setTriggerEnabled(id: String, enabled: Boolean) {
        enabledKey(id)?.let { key -> preferences.edit { putBoolean(key, enabled) } }
    }

    /** Charging: the stop percentage. Others: comma-separated "HH:mm-HH:mm" windows. */
    fun triggerSetting(id: String): String {
        if (id == CHARGING_TRIGGER) return chargingLimit.toString()
        val trigger = SCHEDULED_TRIGGERS[id] ?: return ""
        return preferences.getString(trigger.scheduleKey, trigger.defaultSchedule) ?: trigger.defaultSchedule
    }

    fun setTriggerSetting(id: String, value: String) {
        if (id == CHARGING_TRIGGER) {
            preferences.edit { putInt(KEY_CHARGING_LIMIT, value.toIntOrNull()?.coerceIn(1, 100) ?: 100) }
            return
        }
        val trigger = SCHEDULED_TRIGGERS[id] ?: return
        preferences.edit { putString(trigger.scheduleKey, value) }
    }

    /** Days a scheduled trigger runs on, as a bitmask: bit 0 = Monday ... bit 6 = Sunday. */
    fun triggerDays(id: String): Int =
        preferences.getInt(KEY_TRIGGER_DAYS_PREFIX + id, ALL_DAYS).and(ALL_DAYS).takeIf { it != 0 } ?: ALL_DAYS

    fun setTriggerDays(id: String, mask: Int) {
        preferences.edit { putInt(KEY_TRIGGER_DAYS_PREFIX + id, mask.and(ALL_DAYS).takeIf { it != 0 } ?: ALL_DAYS) }
    }

    /**
     * The scheduled trigger that should show now: the first, in priority order, that is on, in
     * one of its time windows today, and has a file for this phone's matrix. Null if none.
     */
    fun activeTriggerId(): String? {
        val now = Calendar.getInstance()
        val minutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val today = (now.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Calendar: Sunday = 1 -> Monday = 0
        return SCHEDULED_TRIGGERS.keys.firstOrNull { id ->
            triggerEnabled(id) &&
                windowsActive(triggerSetting(id), triggerDays(id), minutes, today) &&
                GlyphAnimationCatalog.isAvailable(id, phone3)
        }
    }

    /**
     * When the active trigger can next change: the nearest start or end of any window of an
     * enabled scheduled trigger, as epoch millis (null if none is on). Days aren't checked; an
     * alarm on an off day just finds nothing to change.
     */
    fun nextTriggerChangeAt(now: Long = System.currentTimeMillis()): Long? {
        val edges = SCHEDULED_TRIGGERS.keys.filter { triggerEnabled(it) && GlyphAnimationCatalog.isAvailable(it, phone3) }
            .flatMap { parseWindows(triggerSetting(it)) }
            .flatMap { (start, end) -> listOf(start, end) }
        if (edges.isEmpty()) return null
        val at = Calendar.getInstance().apply { timeInMillis = now }
        val nowMinutes = at.get(Calendar.HOUR_OF_DAY) * 60 + at.get(Calendar.MINUTE)
        val ahead = minutesUntilNextEdge(edges, nowMinutes)
        at.set(Calendar.SECOND, 0)
        at.set(Calendar.MILLISECOND, 0)
        at.add(Calendar.MINUTE, ahead)
        return at.timeInMillis
    }

    /**
     * Uses an already-known ACTION_BATTERY_CHANGED broadcast so callers that receive it
     * themselves avoid a sticky-broadcast IPC per check.
     */
    fun chargingTriggerActive(batteryState: Intent?): Boolean {
        if (!triggerEnabled(CHARGING_TRIGGER) || batteryState == null) return false
        val plugged = batteryState.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val status = batteryState.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        return plugged != 0 && status == BatteryManager.BATTERY_STATUS_CHARGING &&
            batteryPercent(batteryState) < chargingLimit
    }

    /** Chosen Phone (3) animation variant for a notification/trigger slot, or null = default. */
    fun variantKey(id: String): String? = preferences.getString(KEY_VARIANT_PREFIX + id, null)

    fun setVariantKey(id: String, key: String) {
        preferences.edit { putString(KEY_VARIANT_PREFIX + id, key) }
    }

    // ---- Other ----------------------------------------------------------------------------------

    /**
     * The app's own preview owns the matrix. Saved with the process id: if the process dies
     * mid-preview (swiped away, crash), a plain flag stayed true and blocked the Glyph for good.
     */
    var foregroundPreviewActive: Boolean
        get() = preferences.getBoolean(KEY_FOREGROUND_PREVIEW, false) &&
            preferences.getInt(KEY_FOREGROUND_PREVIEW_PID, 0) == Process.myPid()
        set(value) {
            preferences.edit {
                putBoolean(KEY_FOREGROUND_PREVIEW, value)
                putInt(KEY_FOREGROUND_PREVIEW_PID, Process.myPid())
            }
        }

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

    /** A scheduled trigger's preference keys. [blocksCharging]: also hides the charging view. */
    private class ScheduledTrigger(
        val enabledKey: String,
        val scheduleKey: String,
        val defaultSchedule: String,
        val blocksCharging: Boolean,
    )

    companion object {
        const val KEY_SELECTED = "selected_pattern"
        const val KEY_CUSTOM = "custom_pattern"
        const val KEY_BRIGHTNESS = "brightness_pct"
        const val KEY_MATRIX_MODEL = "glyph_matrix_model"
        const val MODEL_AUTO = "auto"
        const val MODEL_PHONE3 = "phone3"
        const val MODEL_4A_PRO = "4a_pro"
        const val KEY_FOREGROUND_PREVIEW = "foreground_preview_active"
        const val KEY_FOREGROUND_PREVIEW_PID = "foreground_preview_pid"
        const val KEY_FAVORITE_GLYPHS = "favorite_glyphs"
        /** Legacy: the JSON used to be stored here; migrated to [CUSTOM_ANIMATION_FILE]. */
        const val KEY_CUSTOM_ANIMATION_JSON = "custom_animation_json"
        const val KEY_CUSTOM_ANIMATION_REVISION = "custom_animation_revision"
        private const val CUSTOM_ANIMATION_FILE = "custom_animation.json"
        const val KEY_NOTIFICATION_ID = "notification_id"
        const val KEY_NOTIFICATION_UNTIL = "notification_until"
        const val KEY_NOTIFICATION_LAST_PREFIX = "notification_last_"
        const val NOTIFICATION_DURATION_MS = 10_000L
        const val ALL_DAYS = 0b1111111
        const val KEY_TRIGGER_DAYS_PREFIX = "trigger_days_"
        const val KEY_VARIANT_PREFIX = "variant_"
        const val CHARGING_TRIGGER = "charging_trigger"
        private const val KEY_CHARGING_ENABLED = "charging_trigger_enabled"
        private const val KEY_CHARGING_LIMIT = "charging_limit"

        /** Scheduled triggers in priority order: when several are active, the first one shows. */
        private val SCHEDULED_TRIGGERS: Map<String, ScheduledTrigger> = linkedMapOf(
            "work_notification_trigger" to ScheduledTrigger("work_trigger_enabled", "work_schedule", "09:00-17:00", true),
            "coffee_trigger" to ScheduledTrigger("coffee_trigger_enabled", "coffee_schedule", "07:00-07:30", true),
            "cigarette_puff_trigger" to ScheduledTrigger("cigarette_trigger_enabled", "cigarette_schedule", "07:00-07:30", true),
            "weight_training_trigger" to ScheduledTrigger("weight_training_trigger_enabled", "weight_training_schedule", "06:00-07:00", false),
            "night_night_trigger" to ScheduledTrigger("night_night_trigger_enabled", "night_night_schedule", "21:00-05:00", false),
            "water_reminder_trigger" to ScheduledTrigger("water_trigger_enabled", "water_schedule", "10:00-10:30", false),
        )

        /** Whether scheduled trigger [id] also hides the charging view while it shows. */
        fun triggerBlocksCharging(id: String): Boolean = SCHEDULED_TRIGGERS[id]?.blocksCharging == true

        private fun enabledKey(id: String): String? =
            if (id == CHARGING_TRIGGER) KEY_CHARGING_ENABLED else SCHEDULED_TRIGGERS[id]?.enabledKey

        /** Per-app on/off key, e.g. "gmail_notification" -> "gmail_alerts_enabled" (the keys older versions used). */
        private fun alertsKey(id: String) = id.removeSuffix("_notification") + "_alerts_enabled"

        fun batteryPercent(state: Intent): Int {
            val level = state.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
            val scale = state.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            return (level * 100 / scale).coerceIn(0, 100)
        }
    }
}

/**
 * True if [currentMinutes] on weekday [today] (Monday = 0) falls in any comma-separated
 * "HH:mm-HH:mm" window of [value] on an allowed day ([days] bitmask, Monday = bit 0).
 * A window crossing midnight belongs to the day it started on.
 */
internal fun windowsActive(value: String, days: Int, currentMinutes: Int, today: Int): Boolean {
    fun allowed(day: Int) = days and (1 shl day) != 0
    return parseWindows(value).any { (start, end) ->
        if (start <= end) {
            currentMinutes in start until end && allowed(today)
        } else {
            (currentMinutes in start until 24 * 60 && allowed(today)) ||
                (currentMinutes in 0 until end && allowed((today + 6) % 7))
        }
    }
}

/** Minutes (1..1440) from [nowMinutes] to the nearest of [edges]; an edge in the current minute has already passed. */
internal fun minutesUntilNextEdge(edges: List<Int>, nowMinutes: Int): Int =
    edges.minOf { edge -> (edge - nowMinutes - 1).mod(24 * 60) + 1 }

/** "HH:mm-HH:mm,HH:mm-HH:mm" -> (start, end) minute pairs; malformed windows are skipped. */
internal fun parseWindows(value: String): List<Pair<Int, Int>> = value.split(",").mapNotNull { window ->
    val parts = window.trim().split("-")
    if (parts.size != 2) return@mapNotNull null
    val start = parseMinutes(parts[0]) ?: return@mapNotNull null
    val end = parseMinutes(parts[1]) ?: return@mapNotNull null
    start to end
}

private fun parseMinutes(value: String): Int? {
    val parts = value.trim().split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
}
