package dev.personal.glyphlab

import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import androidx.core.content.edit
import android.os.BatteryManager
import android.os.Process
import android.os.SystemClock
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Calendar
import java.util.UUID
import org.json.JSONObject

data class PersonalGlyphAnimation(
    val id: String,
    val name: String,
    val phone3: Boolean,
    internal val signature: String? = null,
)

data class PersonalGlyphImport(val entry: PersonalGlyphAnimation, val added: Boolean)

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
        set(value) = synchronized(selectionLock) {
            require(GlyphPatterns.isSelectable(value))
            // A running Carousel stays on and follows this selection.
            preferences.edit { putString(KEY_SELECTED, value) }
        }

    /** Widget id of the Carousel currently owning the rear Glyph, if any. */
    fun carouselOwner(): Int? = synchronized(selectionLock) {
        preferences.getInt(KEY_CAROUSEL_OWNER, -1).takeIf { it != -1 }
    }

    fun carouselSession(widgetId: Int): Long? = synchronized(selectionLock) {
        if (preferences.getInt(KEY_CAROUSEL_OWNER, -1) != widgetId) return@synchronized null
        preferences.getLong(KEY_CAROUSEL_SESSION, 0).takeIf { it != 0L }
    }

    fun selectFromCarousel(widgetId: Int, glyphId: String): Boolean =
        synchronized(selectionLock) {
            val session = carouselSession(widgetId)
            if (!GlyphPatterns.isSelectable(glyphId) || !GlyphAnimationCatalog.isAvailable(glyphId, phone3)) {
                return@synchronized false
            }
            preferences.edit {
                if (session == null) {
                    putInt(KEY_CAROUSEL_OWNER, widgetId)
                    putLong(KEY_CAROUSEL_SESSION, SystemClock.elapsedRealtimeNanos())
                }
                putString(KEY_SELECTED, glyphId)
                putLong(KEY_CAROUSEL_REDISPLAY, SystemClock.elapsedRealtimeNanos())
            }
            true
        }

    fun releaseCarousel(widgetId: Int? = null) {
        synchronized(selectionLock) {
            if (widgetId != null && carouselSession(widgetId) == null) return
            preferences.edit {
                remove(KEY_CAROUSEL_OWNER)
                remove(KEY_CAROUSEL_SESSION)
            }
        }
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

    fun saveCustom(pattern: PixelPattern) = synchronized(selectionLock) {
        val previous = preferences.getString(KEY_SELECTED, null)
        preferences.edit {
            if (previous != null && previous != "custom" && pattern.encode() == PixelPattern.blank().encode()) {
                putString(KEY_LAST_SELECTED, previous)
            }
            remove(KEY_CAROUSEL_OWNER)
            remove(KEY_CAROUSEL_SESSION)
            putString(KEY_CUSTOM, pattern.encode())
            putString(KEY_SELECTED, "custom")
        }
    }

    /*
     * The imported custom animation lives in its own file, not in SharedPreferences.
     * SharedPreferences keeps the whole file in memory and rewrites all of it on every edit,
     * so a large JSON there was rewritten to disk on every notification, toggle and trigger.
     * Preferences only hold a small revision number (also the "has a custom animation" flag).
     */
    private val customAnimationFile: File
        get() = File(appContext.filesDir, CUSTOM_ANIMATION_FILE)

    /** In-memory check (no disk access), cheap enough for every Glyph tick. */
    private val libraryPrefs by lazy {
        appContext.getSharedPreferences("personal_glyph_library", Context.MODE_PRIVATE)
    }

    val activePersonalAnimationId: String?
        get() = preferences.getString(KEY_PERSONAL_ANIMATION, null)
            ?: LEGACY_ANIMATION_ID.takeIf {
                preferences.contains(KEY_CUSTOM_ANIMATION_REVISION) ||
                    preferences.contains(KEY_CUSTOM_ANIMATION_JSON)
            }

    private fun hasCustomAnimation(): Boolean {
        if (activePersonalAnimationId == null) return false
        return !preferences.contains(KEY_PERSONAL_PHONE3) ||
            preferences.getBoolean(KEY_PERSONAL_PHONE3, false) == phone3
    }

    val customAnimationJson: String?
        get() = synchronized(customAnimationLock) {
            val id = activePersonalAnimationId ?: return@synchronized null
            personalAnimationJson(id)
        }

    fun personalAnimationJson(id: String): String? = synchronized(customAnimationLock) {
        if (id == LEGACY_ANIMATION_ID) readLegacyAnimation()
        else readAnimationFile(personalAnimationFile(id))
    }

    fun personalAnimations(): List<PersonalGlyphAnimation> = synchronized(customAnimationLock) {
        val saved = libraryPrefs.all.keys.mapNotNull(::readPersonalAnimation)
        val legacy = if (saved.none { it.id == LEGACY_ANIMATION_ID }) {
            readLegacyAnimation()?.let { json ->
                runCatching { GlyphAnimationJson.parseImport(json) }.getOrNull()
                    ?.let { personalEntry(LEGACY_ANIMATION_ID, it, contentSignature(it)).also(::writePersonalEntry) }
            }
        } else null
        (saved + listOfNotNull(legacy)).sortedBy { it.name }
    }

    fun saveCustomAnimation(
        json: String,
        animation: GlyphAnimation,
        selectIfCompatible: Boolean = true,
    ): PersonalGlyphImport = synchronized(customAnimationLock) {
        val signature = contentSignature(animation)
        val existing = personalAnimations().firstNotNullOfOrNull { entry ->
            if (entry.signature == signature && personalAnimationExists(entry.id)) return@firstNotNullOfOrNull entry
            if (entry.signature != null) return@firstNotNullOfOrNull null
            val saved = personalAnimationJson(entry.id)?.let { text ->
                runCatching { GlyphAnimationJson.parseImport(text) }.getOrNull()
            } ?: return@firstNotNullOfOrNull null
            val updated = entry.copy(signature = contentSignature(saved))
            writePersonalEntry(updated)
            updated.takeIf { it.signature == signature }
        }
        val entry = existing ?: personalEntry(UUID.randomUUID().toString(), animation, signature).also {
            writeCustomAnimationFile(personalAnimationFile(it.id), json)
            writePersonalEntry(it)
        }
        if (selectIfCompatible && entry.phone3 == phone3) selectPersonalAnimation(entry.id)
        PersonalGlyphImport(entry, added = existing == null)
    }

    private fun contentSignature(animation: GlyphAnimation): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(animation.frames.first().side.toByte())
        val duration = ByteBuffer.allocate(Long.SIZE_BYTES)
        val pixels = ByteArray(animation.frames.first().pixels.size)
        for (frame in animation.frames) {
            duration.putLong(0, frame.durationMs)
            digest.update(duration.array())
            for (index in pixels.indices) pixels[index] = frame.pixels[index].toByte()
            digest.update(pixels)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun selectPersonalAnimation(id: String): PersonalGlyphAnimation = synchronized(customAnimationLock) {
        val entry = requireNotNull(readPersonalAnimation(id)) { "Saved Glyph could not be found." }
        require(entry.phone3 == phone3) { "This Glyph is for a different phone model." }
        check(personalAnimationExists(id)) { "Saved Glyph file could not be found." }
        synchronized(selectionLock) {
            preferences.edit {
                putString(KEY_PERSONAL_ANIMATION, id)
                putBoolean(KEY_PERSONAL_PHONE3, entry.phone3)
                putString(KEY_SELECTED, "custom_animation")
            }
        }
        entry
    }

    fun renamePersonalAnimation(id: String, name: String) = synchronized(customAnimationLock) {
        val title = name.trim()
        require(title.isNotEmpty() && title.length <= PERSONAL_ANIMATION_NAME_LIMIT) { "Enter a valid Glyph name." }
        val entry = requireNotNull(readPersonalAnimation(id)) { "Saved Glyph could not be found." }
        writePersonalEntry(entry.copy(name = title))
    }

    fun removePersonalAnimation(id: String) = synchronized(customAnimationLock) {
        requireNotNull(readPersonalAnimation(id)) { "Saved Glyph could not be found." }
        val active = activePersonalAnimationId == id
        val file = if (id == LEGACY_ANIMATION_ID) customAnimationFile else personalAnimationFile(id)
        if (file.exists() && !file.delete()) throw IOException("Could not remove the saved Glyph.")
        preferences.edit {
            if (id == LEGACY_ANIMATION_ID) {
                remove(KEY_CUSTOM_ANIMATION_JSON)
                remove(KEY_CUSTOM_ANIMATION_REVISION)
            }
            if (active) {
                remove(KEY_PERSONAL_ANIMATION)
                remove(KEY_PERSONAL_PHONE3)
                if (preferences.getString(KEY_SELECTED, null) == "custom_animation") putString(KEY_SELECTED, "custom")
            }
        }
        libraryPrefs.edit { remove(id) }
    }

    private fun personalAnimationExists(id: String): Boolean = if (id == LEGACY_ANIMATION_ID) {
        preferences.contains(KEY_CUSTOM_ANIMATION_JSON) || customAnimationFile.isFile
    } else personalAnimationFile(id).isFile

    private fun personalEntry(id: String, animation: GlyphAnimation, signature: String): PersonalGlyphAnimation =
        PersonalGlyphAnimation(
            id,
            animation.title.trim().take(PERSONAL_ANIMATION_NAME_LIMIT).ifBlank { "Imported Glyph" },
            animation.frames.first().side == GlyphFrame.PHONE3_SIDE,
            signature,
        )

    private fun readPersonalAnimation(id: String): PersonalGlyphAnimation? =
        libraryPrefs.getString(id, null)?.let { metadata ->
            runCatching {
                val entry = JSONObject(metadata)
                PersonalGlyphAnimation(
                    id, entry.getString("name"), entry.getBoolean("phone3"),
                    entry.optString("signature").takeIf { it.isNotEmpty() },
                )
            }.getOrNull()
        }

    private fun writePersonalEntry(entry: PersonalGlyphAnimation) {
        libraryPrefs.edit {
            putString(entry.id, JSONObject()
                .put("name", entry.name)
                .put("phone3", entry.phone3)
                .put("signature", entry.signature)
                .toString())
        }
    }

    private fun personalAnimationFile(id: String): File {
        require(UUID.fromString(id).toString() == id) { "Invalid saved Glyph ID." }
        return File(appContext.filesDir, "glyph-$id.json")
    }

    private fun readLegacyAnimation(): String? {
        if (preferences.contains(KEY_CUSTOM_ANIMATION_JSON)) {
            migrateLegacyCustomAnimation()?.let { return it }
        }
        if (!preferences.contains(KEY_CUSTOM_ANIMATION_REVISION)) return null
        return readAnimationFile(customAnimationFile)
    }

    private fun readAnimationFile(file: File): String? = try {
        file.readText()
    } catch (_: IOException) {
        null
    }

    private fun migrateLegacyCustomAnimation(): String? {
        val legacy = preferences.getString(KEY_CUSTOM_ANIMATION_JSON, null) ?: return null
        try {
            writeCustomAnimationFile(customAnimationFile, legacy)
        } catch (_: IOException) {
            return legacy
        }
        preferences.edit {
            remove(KEY_CUSTOM_ANIMATION_JSON)
            putLong(KEY_CUSTOM_ANIMATION_REVISION, System.currentTimeMillis())
        }
        return legacy
    }

    /** Write to a temp file, then rename, so a reader never sees a half-written animation. */
    private fun writeCustomAnimationFile(target: File, json: String) {
        val temp = File.createTempFile("glyph-animation-", ".tmp", target.parentFile)
        try {
            temp.writeText(json)
            if (!temp.renameTo(target)) throw IOException("Could not replace the Glyph animation")
        } finally {
            temp.delete()
        }
    }

    // ---- Notification Glyphs ------------------------------------------------------------------

    /** Whether alerts for a notification Glyph (e.g. "gmail_notification") are on. On by default. */
    fun notificationAlertsEnabled(id: String): Boolean =
        if (id in GlyphPatterns.notificationIds) preferences.getBoolean(alertsKey(id), true)
        else id in appGlyphs().values

    /** Apps the user gave their own Glyph: package name to Glyph id. */
    fun appGlyphs(): Map<String, String> =
        preferences.getStringSet(KEY_APP_GLYPHS, emptySet()).orEmpty()
            .associate { it.substringBefore('|') to it.substringAfter('|') }

    /** Gives [packageName] the Glyph [id], or takes it away when [id] is null. */
    fun setAppGlyph(packageName: String, id: String?) {
        val next = appGlyphs().toMutableMap()
        if (id == null) next.remove(packageName) else next[packageName] = id
        preferences.edit { putStringSet(KEY_APP_GLYPHS, next.map { "${it.key}|${it.value}" }.toSet()) }
    }

    fun setNotificationAlertsEnabled(id: String, enabled: Boolean) {
        if (id !in GlyphPatterns.notificationIds) return
        preferences.edit {
            putBoolean(alertsKey(id), enabled)
            if (!enabled && preferences.getString(KEY_NOTIFICATION_ID, null) == id) {
                putLong(KEY_NOTIFICATION_UNTIL, 0L)
            }
        }
    }

    /** Bulk toggle for "Turn on all" / "Turn off all" with a single preference write. */
    fun setNotificationAlertsEnabled(ids: Collection<String>, enabled: Boolean) {
        val valid = ids.filter { it in GlyphPatterns.notificationIds }
        if (valid.isEmpty()) return
        val activeId = preferences.getString(KEY_NOTIFICATION_ID, null)
        preferences.edit {
            valid.forEach { id -> putBoolean(alertsKey(id), enabled) }
            if (!enabled && activeId in valid) putLong(KEY_NOTIFICATION_UNTIL, 0L)
        }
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

    /** When the most recent eligible alert for [id] arrived, or 0 if never. */
    fun notificationLastAlertAt(id: String): Long =
        preferences.getLong(KEY_NOTIFICATION_LAST_PREFIX + id, 0L)

    /** Stops notification Glyph [id] early (the user opened or cleared the message). */
    fun clearNotification(id: String) {
        if (activeNotificationId() == id) preferences.edit { putLong(KEY_NOTIFICATION_UNTIL, 0L) }
    }

    val notificationUntil: Long get() = preferences.getLong(KEY_NOTIFICATION_UNTIL, 0L)

    /** The newest eligible notification Glyph that still has playback time. */
    fun activeNotificationId(now: Long = System.currentTimeMillis(), until: Long = notificationUntil): String? {
        if (until <= now) return null
        return preferences.getString(KEY_NOTIFICATION_ID, null)?.takeIf {
            notificationAlertsEnabled(it) && GlyphAnimationCatalog.isAvailable(it, phone3)
        }
    }

    // ---- Triggers -----------------------------------------------------------------------------

    fun triggerEnabled(id: String): Boolean =
        enabledKey(id)?.let { preferences.getBoolean(it, false) } ?: false

    fun setTriggerEnabled(id: String, enabled: Boolean) {
        enabledKey(id)?.let { key -> preferences.edit { putBoolean(key, enabled) } }
    }

    /** Bulk toggle for "Turn on all" / "Turn off all" with a single preference write. */
    fun setTriggersEnabled(ids: Collection<String>, enabled: Boolean) {
        val keys = ids.mapNotNull(::enabledKey)
        if (keys.isEmpty()) return
        preferences.edit { keys.forEach { key -> putBoolean(key, enabled) } }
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
    fun activeTriggerId(
        now: Long = System.currentTimeMillis(),
        excluded: Set<String> = emptySet(),
    ): String? {
        if (inTriggerQuietHours(now)) return null
        val clock = Calendar.getInstance().apply { timeInMillis = now }
        val minutes = clock.get(Calendar.HOUR_OF_DAY) * 60 + clock.get(Calendar.MINUTE)
        val today = (clock.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Calendar: Sunday = 1 -> Monday = 0
        return SCHEDULED_TRIGGERS.keys.firstOrNull { id ->
            id !in excluded && triggerEnabled(id) &&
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
        val windows = SCHEDULED_TRIGGERS.keys
            .filter { triggerEnabled(it) && GlyphAnimationCatalog.isAvailable(it, phone3) }
            .flatMap { parseWindows(triggerSetting(it)) }
        val quiet = if (windows.isEmpty()) emptyList() else parseWindows(triggerQuietHours.orEmpty())
        val edges = (windows + quiet).flatMap { (start, end) -> listOf(start, end) }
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
        if (!triggerEnabled(CHARGING_TRIGGER) || batteryState == null || inTriggerQuietHours()) return false
        val plugged = batteryState.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val status = batteryState.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        return plugged != 0 && status == BatteryManager.BATTERY_STATUS_CHARGING &&
            batteryPercent(batteryState) < chargingLimit
    }

    /** "HH:mm-HH:mm" during which no trigger Glyph shows, or null when off. Notifications ignore it. */
    var triggerQuietHours: String?
        get() = preferences.getString(KEY_TRIGGER_QUIET, null)
        set(value) { preferences.edit { putString(KEY_TRIGGER_QUIET, value) } }

    private fun inTriggerQuietHours(now: Long = System.currentTimeMillis()): Boolean {
        val window = triggerQuietHours ?: return false
        val clock = Calendar.getInstance().apply { timeInMillis = now }
        val minutes = clock.get(Calendar.HOUR_OF_DAY) * 60 + clock.get(Calendar.MINUTE)
        val today = (clock.get(Calendar.DAY_OF_WEEK) + 5) % 7
        return windowsActive(window, ALL_DAYS, minutes, today)
    }

    /** The Glyph that was showing before it was last switched off. */
    val lastSelectedId: String? get() = preferences.getString(KEY_LAST_SELECTED, null)

    val isGlyphOff: Boolean get() = selectedId == "custom" && custom().encode() == PixelPattern.blank().encode()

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
        const val KEY_APP_GLYPHS = "app_glyphs"
        const val KEY_TRIGGER_QUIET = "trigger_quiet_hours"
        const val KEY_LAST_SELECTED = "last_selected_pattern"
        const val KEY_CAROUSEL_REDISPLAY = "carousel_redisplay"
        const val KEY_CAROUSEL_OWNER = "carousel_owner"
        const val KEY_CAROUSEL_SESSION = "carousel_session"
        private val selectionLock = Any()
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
        const val KEY_PERSONAL_ANIMATION = "personal_animation"
        const val KEY_PERSONAL_PHONE3 = "personal_animation_phone3"
        const val PERSONAL_ANIMATION_NAME_LIMIT = 80
        private const val LEGACY_ANIMATION_ID = "legacy"
        private const val CUSTOM_ANIMATION_FILE = "custom_animation.json"
        private val customAnimationLock = Any()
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

        /**
         * Scheduled triggers in priority order: when several are active, the first one shows. Short
         * reminders come first and interrupt charging; the long Work and Night Night windows come
         * last and give way to it, or they would hide both for hours.
         */
        private val SCHEDULED_TRIGGERS: Map<String, ScheduledTrigger> = linkedMapOf(
            "coffee_trigger" to ScheduledTrigger("coffee_trigger_enabled", "coffee_schedule", "07:00-07:30", true),
            "cigarette_puff_trigger" to ScheduledTrigger("cigarette_trigger_enabled", "cigarette_schedule", "07:00-07:30", true),
            "weight_training_trigger" to ScheduledTrigger("weight_training_trigger_enabled", "weight_training_schedule", "06:00-07:00", true),
            "water_reminder_trigger" to ScheduledTrigger("water_trigger_enabled", "water_schedule", "10:00-10:30", true),
            "reminder_trigger" to ScheduledTrigger("reminder_trigger_enabled", "reminder_schedule", "12:00-12:15", true),
            "work_notification_trigger" to ScheduledTrigger("work_trigger_enabled", "work_schedule", "09:00-17:00", false),
            "night_night_trigger" to ScheduledTrigger("night_night_trigger_enabled", "night_night_schedule", "21:00-05:00", false),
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
