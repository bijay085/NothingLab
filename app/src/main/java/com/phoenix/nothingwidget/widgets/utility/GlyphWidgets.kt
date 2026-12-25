package com.phoenix.nothingwidget.widgets.utility

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.format.DateFormat
import android.util.LruCache
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import dev.personal.glyphlab.GlyphAnimationCatalog
import dev.personal.glyphlab.GlyphDevice
import dev.personal.glyphlab.PixelPattern
import android.widget.Toast
import dev.personal.glyphlab.PatternStore
import dev.personal.glyphlab.GlyphPatterns
import dev.personal.glyphlab.GlyphToyService
import java.util.Calendar

// --------------------------------------------------------------- Glyph clock

/** The time drawn as dot-matrix digits, in the same dotted style as the Glyph Matrix. */
object GlyphClockWidget : SimpleWidget {
    // 5x7 digit font, one string per row.
    private val font = arrayOf(
        arrayOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        arrayOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        arrayOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
        arrayOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
        arrayOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        arrayOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        arrayOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        arrayOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        arrayOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        arrayOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    )

    // Grid: digit(5) gap digit(5) gap colon(1) gap digit(5) gap digit(5) = 25 columns x 7 rows.
    private const val COLUMNS = 25
    private const val ROWS = 7
    private const val PITCH_PX = 14

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val now = Calendar.getInstance()
        val use24 = DateFormat.is24HourFormat(context)
        val hour = if (use24) now.get(Calendar.HOUR_OF_DAY) else now.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val minute = now.get(Calendar.MINUTE)
        val bitmap = Bitmap.createBitmap(COLUMNS * PITCH_PX, ROWS * PITCH_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = PITCH_PX * 0.38f

        fun dot(column: Int, row: Int, on: Boolean) {
            paint.color = if (on) Color.WHITE else Color.argb(30, 255, 255, 255)
            canvas.drawCircle((column + 0.5f) * PITCH_PX, (row + 0.5f) * PITCH_PX, radius, paint)
        }

        fun digit(value: Int?, startColumn: Int) {
            for (row in 0 until ROWS) for (col in 0 until 5) {
                dot(startColumn + col, row, value != null && font[value][row][col] == '1')
            }
        }

        // 12-hour mode hides the leading zero of the hour (e.g. 9:05, not 09:05).
        digit(if (!use24 && hour < 10) null else hour / 10, 0)
        digit(hour % 10, 6)
        for (row in 0 until ROWS) dot(12, row, row == 2 || row == 4)
        digit(minute / 10, 14)
        digit(minute % 10, 20)

        return RemoteViews(context.packageName, R.layout.widget_glyph_clock).apply {
            setImageViewBitmap(R.id.glyph_clock_image, bitmap)
            SimpleWidgetReceiver.openAppIntent(context)?.let { setOnClickPendingIntent(R.id.widget_glyph_clock_root, it) }
        }
    }
}

class GlyphClockReceiver : SimpleWidgetReceiver() {
    override val widget = GlyphClockWidget
    override val refreshIntervalMs = 60_000L // non-wakeup: only ticks while the phone is awake
}

// ----------------------------------------------------------------- Glyph list

/** Browses independently until the user gives the Carousel control of the rear Glyph. */
object GlyphListWidget : SimpleWidget {
    const val ACTION_PREV = "com.phoenix.nothingwidget.widgets.utility.GLYPH_PREV"
    const val ACTION_NEXT = "com.phoenix.nothingwidget.widgets.utility.GLYPH_NEXT"
    const val ACTION_ACTIVATE = "com.phoenix.nothingwidget.widgets.utility.GLYPH_ACTIVATE"
    const val ACTION_AUTO_SHUFFLE = "com.phoenix.nothingwidget.widgets.utility.GLYPH_AUTO_SHUFFLE"
    const val ACTION_AUTO_OFF = "com.phoenix.nothingwidget.widgets.utility.GLYPH_AUTO_OFF"

    private data class ThumbnailKey(val id: String, val phone3: Boolean, val size: Int)

    private val thumbnails = object : LruCache<ThumbnailKey, Bitmap>(2 * 1024 * 1024) {
        override fun sizeOf(key: ThumbnailKey, value: Bitmap): Int = value.allocationByteCount
    }

    private fun thumbnail(context: Context, id: String, phone3: Boolean, size: Int): Bitmap? {
        val key = ThumbnailKey(id, phone3, size)
        thumbnails.get(key)?.let { return it }
        val pattern = runCatching { GlyphAnimationCatalog.previewPattern(context, id) }.getOrNull() ?: return null
        return GlyphPreviewWidget.draw(pattern, size).also { thumbnails.put(key, it) }
    }

    fun isActive(context: Context, appWidgetId: Int): Boolean {
        val store = PatternStore(context)
        return store.carouselSession(appWidgetId) != null && currentId(context, appWidgetId) == store.selectedId
    }

    /** Minutes between automatic shuffles; 0 = off. */
    fun shuffleEveryMin(context: Context, appWidgetId: Int): Int {
        val state = SimpleWidgetReceiver.state(context)
        val id = settingsId(context, appWidgetId)
        return state.getInt("gl_every_$id", 0)
    }

    private fun settingsId(context: Context, appWidgetId: Int): Int =
        if (SimpleWidgetReceiver.state(context).contains("gl_every_$appWidgetId")) {
            appWidgetId
        } else {
            AppWidgetManager.INVALID_APPWIDGET_ID
        }

    /** Whether this Carousel keeps the rear Glyph lit with the screen off. */
    fun showWhenLocked(context: Context, appWidgetId: Int): Boolean =
        SimpleWidgetReceiver.state(context).getBoolean("gl_show_locked_$appWidgetId", true)

    /** The active Carousel's screen-off setting, resolved from the stored owner. */
    fun showWhenLocked(context: Context): Boolean {
        val owner = PatternStore(context).carouselOwner() ?: return false
        return showWhenLocked(context, owner)
    }

    fun saveSettings(
        context: Context,
        appWidgetId: Int,
        ids: Set<String>?,
        everyMin: Int,
        showWhenLocked: Boolean,
        offAt: Int,
    ) {
        SimpleWidgetReceiver.state(context).edit {
            if (ids == null) remove("gl_ids_$appWidgetId") else putStringSet("gl_ids_$appWidgetId", ids)
            putInt("gl_every_$appWidgetId", everyMin)
            putBoolean("gl_show_locked_$appWidgetId", showWhenLocked)
            putInt("gl_off_at_$appWidgetId", offAt)
            remove("gl_off_due_$appWidgetId")
        }
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            scheduleAutoShuffle(context, appWidgetId)
            scheduleAutoOff(context, appWidgetId)
        }
    }

    /** Time of day, in minutes after midnight, the Carousel turns itself off; -1 = never. */
    fun offAt(context: Context, appWidgetId: Int): Int =
        SimpleWidgetReceiver.state(context).getInt("gl_off_at_$appWidgetId", -1)

    /** Keeps an already pending turn-off time, so browsing can't push a late one to tomorrow. */
    fun scheduleAutoOff(context: Context, appWidgetId: Int) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = SimpleWidgetReceiver.actionIntent(context, GlyphListReceiver::class.java, ACTION_AUTO_OFF, appWidgetId)
        val minutes = offAt(context, appWidgetId)
        if (minutes < 0 || PatternStore(context).carouselSession(appWidgetId) == null) {
            alarms.cancel(intent)
            return
        }
        val state = SimpleWidgetReceiver.state(context)
        val due = state.getLong("gl_off_due_$appWidgetId", 0L).takeIf { it > 0L }
            ?: Calendar.getInstance().run {
                set(Calendar.HOUR_OF_DAY, minutes / 60)
                set(Calendar.MINUTE, minutes % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
                timeInMillis
            }
        state.edit { putLong("gl_off_due_$appWidgetId", due) }
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, due, intent)
        }
    }

    fun turnOffIfDue(context: Context, appWidgetId: Int) {
        val state = SimpleWidgetReceiver.state(context)
        val due = state.getLong("gl_off_due_$appWidgetId", 0L)
        if (due == 0L || System.currentTimeMillis() < due) return
        state.edit { remove("gl_off_due_$appWidgetId") }
        if (PatternStore(context).carouselSession(appWidgetId) != null) deactivate(context)
    }

    private val shuffleTimer = Handler(Looper.getMainLooper())

    private fun autoShuffleIntent(context: Context, appWidgetId: Int): PendingIntent =
        SimpleWidgetReceiver.actionIntent(context, GlyphListReceiver::class.java, ACTION_AUTO_SHUFFLE, appWidgetId)

    /** One-shot non-wakeup alarm: the widget is only visible when the screen is on. */
    fun scheduleAutoShuffle(context: Context, appWidgetId: Int, delayMs: Long? = null) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val minutes = shuffleEveryMin(context, appWidgetId)
        if (minutes <= 0 || PatternStore(context).carouselSession(appWidgetId) == null) {
            alarms.cancel(autoShuffleIntent(context, appWidgetId))
            return
        }
        val wait = delayMs ?: (minutes * 60_000L)
        val deadline = SystemClock.elapsedRealtime() + wait
        SimpleWidgetReceiver.state(context).edit {
            putLong("gl_due_$appWidgetId", deadline)
            remove("gl_left_$appWidgetId")
        }
        val shuffle = autoShuffleIntent(context, appWidgetId)
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, deadline, shuffle)
        // The alarm is inexact and can be minutes late; this keeps to the countdown while awake.
        shuffleTimer.removeCallbacksAndMessages(null)
        shuffleTimer.postDelayed({ runCatching { shuffle.send() } }, wait)
    }

    /** Freezes the countdown while the Carousel is paused by the lock. */
    fun pauseShuffle(context: Context) {
        val id = PatternStore(context).carouselOwner() ?: return
        if (shuffleEveryMin(context, id) <= 0) return
        val state = SimpleWidgetReceiver.state(context)
        val left = state.getLong("gl_due_$id", 0L) - SystemClock.elapsedRealtime()
        if (left <= 0L) return
        state.edit { putLong("gl_left_$id", left) }
        shuffleTimer.removeCallbacksAndMessages(null)
        cancelAutoShuffle(context, id)
    }

    fun resumeShuffle(context: Context) {
        val id = PatternStore(context).carouselOwner() ?: return
        val left = SimpleWidgetReceiver.state(context).getLong("gl_left_$id", 0L)
        if (left <= 0L) return
        scheduleAutoShuffle(context, id, left)
        val app = context.applicationContext
        launchWidgetWork("GlyphListResume") { refresh(app) }
    }

    fun isAutoShuffleDue(context: Context, appWidgetId: Int): Boolean =
        shuffleEveryMin(context, appWidgetId) > 0 &&
            SystemClock.elapsedRealtime() >= SimpleWidgetReceiver.state(context)
                .getLong("gl_due_$appWidgetId", Long.MAX_VALUE)

    fun cancelAutoShuffle(context: Context, appWidgetId: Int) {
        context.getSystemService(AlarmManager::class.java)?.cancel(autoShuffleIntent(context, appWidgetId))
    }

    /** Favorites first, then the rest of the animation library A-Z; only designs for this phone's matrix. */
    fun allEntries(context: Context): List<GlyphPatterns.Entry> {
        val store = PatternStore(context)
        val favorites = store.favoriteGlyphIds()
        return GlyphPatterns.selectableEntries(GlyphDevice.isPhone3(store))
            .filter { it.category == "Animations" }
            .sortedWith(compareBy({ it.id !in favorites }, { it.title.lowercase() }))
    }

    /** The Glyphs this widget was set to cycle through; null means all of them. */
    fun chosen(context: Context, appWidgetId: Int): Set<String>? {
        val id = settingsId(context, appWidgetId)
        return SimpleWidgetReceiver.state(context).getStringSet("gl_ids_$id", null)
    }

    /** What this widget cycles through: its chosen Glyphs, or all when nothing (valid) is chosen. */
    fun entries(context: Context, appWidgetId: Int): List<GlyphPatterns.Entry> {
        val all = allEntries(context)
        val picked = chosen(context, appWidgetId) ?: return all
        return all.filter { it.id in picked }.ifEmpty { all }
    }

    /** Re-render every Glyph carousel (call after the selected Glyph changes). */
    fun refresh(context: Context) {
        followSelection(context)
        SimpleWidgetReceiver.renderAll(context, GlyphListReceiver::class.java, this)
    }

    /** A running Carousel shows whatever was last picked, here or in the Glyph section. */
    private fun followSelection(context: Context) {
        val store = PatternStore(context)
        val owner = store.carouselOwner() ?: return
        // With Glyph Interface off nothing is applied, so leave browsing alone.
        if (GlyphDevice.isInterfaceEnabled(context) == false) return
        val selected = store.selectedId
        if (entries(context, owner).none { it.id == selected }) return
        SimpleWidgetReceiver.state(context).edit { putString("gl_visible_$owner", selected) }
    }

    private fun visibleIndex(context: Context, appWidgetId: Int, list: List<GlyphPatterns.Entry>): Int {
        val saved = SimpleWidgetReceiver.state(context).getString("gl_visible_$appWidgetId", null)
        return list.indexOfFirst { it.id == saved }.coerceAtLeast(0)
    }

    private fun saveVisible(context: Context, appWidgetId: Int, id: String) {
        SimpleWidgetReceiver.state(context).edit { putString("gl_visible_$appWidgetId", id) }
        // Browsing is the shortcut: the Glyph shown is applied at once.
        activate(context, appWidgetId, id)
    }

    /** The Glyph currently visible in this Carousel, or null when the list is empty. */
    fun currentId(context: Context, appWidgetId: Int): String? {
        val list = entries(context, appWidgetId)
        return list.getOrNull(visibleIndex(context, appWidgetId, list))?.id
    }

    fun activate(context: Context, appWidgetId: Int, id: String): String? {
        val list = entries(context, appWidgetId)
        if (list.getOrNull(visibleIndex(context, appWidgetId, list))?.id != id) {
            return "The Carousel changed. Tap the Glyph shown now to activate it."
        }
        if (GlyphDevice.isInterfaceEnabled(context) == false) {
            return "Turn on Glyph Interface to show this Glyph."
        }
        // A fresh activation starts its own turn-off time.
        if (PatternStore(context).carouselSession(appWidgetId) == null) {
            SimpleWidgetReceiver.state(context).edit { remove("gl_off_due_$appWidgetId") }
        }
        if (!PatternStore(context).selectFromCarousel(appWidgetId, id)) {
            return "This Glyph is unavailable for the selected phone model."
        }
        GlyphToyService.showFromCarousel(context)
        scheduleAutoShuffle(context, appWidgetId)
        scheduleAutoOff(context, appWidgetId)
        return null
    }

    /** Releases this Carousel's claim on the rear Glyph. */
    fun deactivate(context: Context) {
        PatternStore(context).saveCustom(PixelPattern.blank())
    }

    fun step(context: Context, appWidgetId: Int, delta: Int) {
        val list = entries(context, appWidgetId)
        if (list.size < 2) return
        val current = visibleIndex(context, appWidgetId, list)
        saveVisible(context, appWidgetId, list[(current + delta + list.size) % list.size].id)
    }

    fun shuffle(context: Context, appWidgetId: Int) {
        val list = entries(context, appWidgetId)
        if (list.size < 2) return
        val current = visibleIndex(context, appWidgetId, list)
        val offset = kotlin.random.Random.nextInt(1, list.size)
        saveVisible(context, appWidgetId, list[(current + offset) % list.size].id)
    }

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val list = entries(context, appWidgetId)
        val index = visibleIndex(context, appWidgetId, list)
        val receiver = GlyphListReceiver::class.java
        val prev = SimpleWidgetReceiver.actionIntent(context, receiver, ACTION_PREV, appWidgetId)
        val next = SimpleWidgetReceiver.actionIntent(context, receiver, ACTION_NEXT, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_glyph_list).apply {
            // Swallows taps outside the buttons so the launcher does not open the app.
            setOnClickPendingIntent(
                R.id.widget_glyph_list_root,
                SimpleWidgetReceiver.actionIntent(context, receiver, "glyph_list.IGNORE_TAP", appWidgetId),
            )
            if (list.isEmpty()) {
                setTextViewText(R.id.glyph_title, "NO GLYPHS")
                setViewVisibility(R.id.glyph_activate, View.GONE)
                return@apply
            }
            val main = list[index]
            val prevEntry = list[(index - 1 + list.size) % list.size]
            val nextEntry = list[(index + 1) % list.size]
            val phone3 = GlyphDevice.isPhone3(PatternStore(context))
            setImageViewBitmap(R.id.glyph_main_image, thumbnail(context, main.id, phone3, 180))
            setImageViewBitmap(R.id.glyph_prev_image, thumbnail(context, prevEntry.id, phone3, 96))
            setImageViewBitmap(R.id.glyph_next_image, thumbnail(context, nextEntry.id, phone3, 96))
            setTextViewText(R.id.glyph_title, main.title.uppercase())
            setTextViewText(R.id.glyph_state, "${index + 1}/${list.size}")
            val activated = isActive(context, appWidgetId)
            setTextViewText(R.id.glyph_activate, if (activated) "Activated" else "Activate")
            setTextColor(R.id.glyph_activate, if (activated) COLOR_ACCENT else Color.WHITE)
            setContentDescription(R.id.glyph_activate, if (activated) "Activated. Tap to deactivate" else "Activate Glyph")
            setViewVisibility(R.id.glyph_activate, View.VISIBLE)
            val due = SimpleWidgetReceiver.state(context).getLong("gl_due_$appWidgetId", 0L)
            val counting = activated && shuffleEveryMin(context, appWidgetId) > 0 && due > SystemClock.elapsedRealtime()
            setViewVisibility(R.id.glyph_countdown, if (counting) View.VISIBLE else View.GONE)
            setChronometerCountDown(R.id.glyph_countdown, true)
            setChronometer(R.id.glyph_countdown, due, "Shuffle %s", counting)
            // An activity, so it may open a settings page when something is off.
            val activate = PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, GlyphCarouselTapActivity::class.java)
                    .setData(android.net.Uri.fromParts("glyph-carousel", main.id, null))
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                PendingIntent.FLAG_IMMUTABLE,
            )
            setOnClickPendingIntent(R.id.glyph_activate, activate)
            setOnClickPendingIntent(R.id.glyph_prev_btn, prev)
            setOnClickPendingIntent(R.id.glyph_prev_image, prev)
            setOnClickPendingIntent(R.id.glyph_next_btn, next)
            setOnClickPendingIntent(R.id.glyph_next_image, next)
        }
    }
}

class GlyphListReceiver : SimpleWidgetReceiver() {
    override val widget = GlyphListWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val action = intent.action
        if (action != GlyphListWidget.ACTION_PREV && action != GlyphListWidget.ACTION_NEXT &&
            action != GlyphListWidget.ACTION_AUTO_SHUFFLE && action != GlyphListWidget.ACTION_ACTIVATE &&
            action != GlyphListWidget.ACTION_AUTO_OFF
        ) return false
        val app = context.applicationContext
        runWidgetWork("GlyphListReceiver") {
            if (appWidgetId !in AppWidgetManager.getInstance(app)
                    .getAppWidgetIds(ComponentName(app, GlyphListReceiver::class.java))
            ) return@runWidgetWork
            when (action) {
                GlyphListWidget.ACTION_PREV -> GlyphListWidget.step(app, appWidgetId, -1)
                GlyphListWidget.ACTION_NEXT -> GlyphListWidget.step(app, appWidgetId, 1)
                GlyphListWidget.ACTION_AUTO_OFF -> GlyphListWidget.turnOffIfDue(app, appWidgetId)
                GlyphListWidget.ACTION_AUTO_SHUFFLE -> {
                    if (!GlyphListWidget.isAutoShuffleDue(app, appWidgetId)) return@runWidgetWork
                    GlyphListWidget.scheduleAutoShuffle(app, appWidgetId)
                    if (!GlyphListWidget.isActive(app, appWidgetId)) return@runWidgetWork
                    GlyphListWidget.shuffle(app, appWidgetId)
                }
                GlyphListWidget.ACTION_ACTIVATE -> {
                    val id = intent.data?.takeIf { it.scheme == "glyph-carousel" }?.schemeSpecificPart
                        ?: return@runWidgetWork
                    if (GlyphListWidget.isActive(app, appWidgetId)) {
                        GlyphListWidget.deactivate(app)
                    } else {
                        GlyphListWidget.activate(app, appWidgetId, id)?.let { message ->
                            app.mainExecutor.execute {
                                Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
            GlyphListWidget.refresh(app)
        }
        return true
    }

    // Alarms are lost on reboot / app update; those also call onUpdate, so restart the timers there.
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        super.onUpdate(context, manager, ids)
        ids.forEach {
            GlyphListWidget.scheduleAutoShuffle(context, it)
            GlyphListWidget.scheduleAutoOff(context, it)
        }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { GlyphListWidget.cancelAutoShuffle(context, it) }
        super.onDeleted(context, ids)
        val app = context.applicationContext
        runWidgetWork("GlyphListReceiver") {
            val store = PatternStore(app)
            ids.forEach { store.releaseCarousel(it) }
        }
    }
}

object GlyphStatusWidget : SimpleWidget {
    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val store = PatternStore(context)
        val phone3 = GlyphDevice.isPhone3(store)
        val activeNotification = store.activeNotificationId()
        val activeTrigger = store.activeTriggerId()
        val label = when {
            activeNotification != null -> GlyphPatterns.entry(activeNotification).title
            activeTrigger != null -> GlyphPatterns.entry(activeTrigger).title
            store.selectedId == "custom_animation" -> {
                val activeId = store.activePersonalAnimationId
                store.personalAnimations().firstOrNull { it.id == activeId }?.name
                    ?: GlyphPatterns.entry("custom_animation").title
            }
            else -> GlyphPatterns.entry(store.selectedId).title
        }
        val state = when {
            activeNotification != null -> "NOTIFICATION"
            activeTrigger != null -> "TRIGGER"
            else -> "READY"
        }
        return RemoteViews(context.packageName, R.layout.widget_glyph_status).apply {
            setTextViewText(R.id.glyph_status_title, "GLYPH STATUS")
            setTextViewText(R.id.glyph_status_value, label.uppercase())
            setTextViewText(R.id.glyph_status_state, state + "  " + if (phone3) "PHONE 3" else "4A PRO")
            SimpleWidgetReceiver.openAppIntent(context)?.let { setOnClickPendingIntent(R.id.widget_glyph_status_root, it) }
        }
    }

    fun refresh(context: Context) {
        val app = context.applicationContext
        launchWidgetWork("GlyphStatusWidget") {
            SimpleWidgetReceiver.renderAll(app, GlyphStatusReceiver::class.java, GlyphStatusWidget)
        }
    }
}

class GlyphStatusReceiver : SimpleWidgetReceiver() {
    override val widget = GlyphStatusWidget
    override val refreshIntervalMs = 5L * 60_000L
}

object MediaWidget : SimpleWidget {
    const val ACTION_TOGGLE = "com.phoenix.nothingwidget.widgets.utility.MEDIA_TOGGLE"

    private fun hasNotificationAccess(context: Context): Boolean = runCatching {
        context.getSystemService(android.app.NotificationManager::class.java)
            ?.isNotificationListenerAccessGranted(
                ComponentName(context, dev.personal.glyphlab.GlyphNotificationService::class.java),
            ) == true
    }.getOrDefault(false)

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_media_status)
        if (!hasNotificationAccess(context)) {
            views.setTextViewText(R.id.media_title, "ENABLE NOTIFICATION ACCESS")
            views.setTextViewText(R.id.media_artist, "Tap to allow media controls")
            views.setTextViewText(R.id.media_state, "PERMISSION")
            views.setViewVisibility(R.id.media_toggle, View.GONE)
            val settingsIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_media_root, settingsIntent)
            return views
        }
        val controller = try {
            context.getSystemService(android.media.session.MediaSessionManager::class.java)
                ?.getActiveSessions(
                    ComponentName(context, dev.personal.glyphlab.GlyphNotificationService::class.java),
                )
                .orEmpty()
                .firstOrNull()
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
        if (controller == null) {
            views.setTextViewText(R.id.media_title, "NO MEDIA")
            views.setTextViewText(R.id.media_artist, "Start playback to see it here")
            views.setTextViewText(R.id.media_state, "MEDIA SESSION")
            views.setViewVisibility(R.id.media_toggle, View.GONE)
        } else {
            val title = controller.metadata
                ?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)
                .orEmpty()
                .ifBlank { "UNKNOWN TRACK" }
            val artist = controller.metadata
                ?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST)
                .orEmpty()
                .ifBlank { "UNKNOWN ARTIST" }
            val playing = controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
            views.setTextViewText(R.id.media_title, title)
            views.setTextViewText(R.id.media_artist, artist)
            views.setTextViewText(R.id.media_state, if (playing) "PLAYING" else "PAUSED")
            views.setTextViewText(R.id.media_toggle, if (playing) "PAUSE" else "PLAY")
            views.setViewVisibility(R.id.media_toggle, View.VISIBLE)
            val toggle = SimpleWidgetReceiver.actionIntent(context, MediaReceiver::class.java, ACTION_TOGGLE, appWidgetId)
            views.setOnClickPendingIntent(R.id.media_toggle, toggle)
        }
        SimpleWidgetReceiver.openAppIntent(context)?.let { views.setOnClickPendingIntent(R.id.widget_media_root, it) }
        return views
    }

    fun refresh(context: Context) {
        val app = context.applicationContext
        launchWidgetWork("MediaWidget") {
            SimpleWidgetReceiver.renderAll(app, MediaReceiver::class.java, MediaWidget)
        }
    }

    fun toggle(context: Context) {
        runCatching {
            val manager = context.getSystemService(android.media.session.MediaSessionManager::class.java) ?: return
            val controller = manager.getActiveSessions(ComponentName(context, dev.personal.glyphlab.GlyphNotificationService::class.java)).firstOrNull() ?: return
            if (controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING) controller.transportControls.pause()
            else controller.transportControls.play()
        }
    }
}

class MediaReceiver : SimpleWidgetReceiver() {
    override val widget = MediaWidget
    override val refreshIntervalMs = 5L * 60_000L

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        if (intent.action != MediaWidget.ACTION_TOGGLE) return false
        runWidgetWork("MediaReceiver") {
            MediaWidget.toggle(context.applicationContext)
            renderAll(context.applicationContext, MediaReceiver::class.java, MediaWidget)
        }
        return true
    }
}