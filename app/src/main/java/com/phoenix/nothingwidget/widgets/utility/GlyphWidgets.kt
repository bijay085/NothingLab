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
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.core.widget_state.runWidgetWork
import dev.personal.glyphlab.GlyphAnimationCatalog
import dev.personal.glyphlab.GlyphDevice
import dev.personal.glyphlab.PatternStore
import dev.personal.glyphlab.GlyphPatterns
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

/**
 * A Glyph carousel for the home screen: the active Glyph in the middle with its neighbours on
 * both sides. The arrows (or a side Glyph) step to the previous / next one and make it the
 * selected Glyph right away, the same saved choice as Activate in the app.
 */
object GlyphListWidget : SimpleWidget {
    const val ACTION_PREV = "com.phoenix.nothingwidget.widgets.utility.GLYPH_PREV"
    const val ACTION_NEXT = "com.phoenix.nothingwidget.widgets.utility.GLYPH_NEXT"
    const val ACTION_SHUFFLE = "com.phoenix.nothingwidget.widgets.utility.GLYPH_SHUFFLE"
    const val ACTION_AUTO_SHUFFLE = "com.phoenix.nothingwidget.widgets.utility.GLYPH_AUTO_SHUFFLE"

    /** Whether the SHUFFLE button is shown on this widget (default yes). */
    fun showShuffle(context: Context, appWidgetId: Int): Boolean =
        SimpleWidgetReceiver.state(context).getBoolean("gl_btn_$appWidgetId", true)

    /** Minutes between automatic shuffles; 0 = off. */
    fun shuffleEveryMin(context: Context, appWidgetId: Int): Int =
        SimpleWidgetReceiver.state(context).getInt("gl_every_$appWidgetId", 0)

    /** Saves the shuffle settings and (re)starts or stops the automatic shuffle timer. */
    fun saveShuffle(context: Context, appWidgetId: Int, show: Boolean, everyMin: Int) {
        SimpleWidgetReceiver.state(context).edit {
            putBoolean("gl_btn_$appWidgetId", show)
            putInt("gl_every_$appWidgetId", everyMin)
        }
        scheduleAutoShuffle(context, appWidgetId)
    }

    private fun autoShuffleIntent(context: Context, appWidgetId: Int): PendingIntent =
        SimpleWidgetReceiver.actionIntent(context, GlyphListReceiver::class.java, ACTION_AUTO_SHUFFLE, appWidgetId)

    /** One-shot alarm for the next automatic shuffle; wakes the phone because the Glyph shows with the screen off. */
    fun scheduleAutoShuffle(context: Context, appWidgetId: Int) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val minutes = shuffleEveryMin(context, appWidgetId)
        if (minutes <= 0) {
            alarms.cancel(autoShuffleIntent(context, appWidgetId))
            return
        }
        alarms.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + minutes * 60_000L,
            autoShuffleIntent(context, appWidgetId),
        )
    }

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
    fun chosen(context: Context, appWidgetId: Int): Set<String>? =
        SimpleWidgetReceiver.state(context).getStringSet("gl_ids_$appWidgetId", null)

    fun saveChosen(context: Context, appWidgetId: Int, ids: Set<String>?) {
        SimpleWidgetReceiver.state(context).edit {
            if (ids == null) remove("gl_ids_$appWidgetId") else putStringSet("gl_ids_$appWidgetId", ids)
        }
    }

    /** What this widget cycles through: its chosen Glyphs, or all when nothing (valid) is chosen. */
    fun entries(context: Context, appWidgetId: Int): List<GlyphPatterns.Entry> {
        val all = allEntries(context)
        val picked = chosen(context, appWidgetId) ?: return all
        return all.filter { it.id in picked }.ifEmpty { all }
    }

    /** Re-render every Glyph carousel (call after the selected Glyph changes). */
    fun refresh(context: Context) =
        SimpleWidgetReceiver.renderAll(context, GlyphListReceiver::class.java, this)

    /** Moves the selected Glyph [delta] steps through the list, wrapping around. */
    fun step(context: Context, appWidgetId: Int, delta: Int) {
        val list = entries(context, appWidgetId)
        if (list.isEmpty()) return
        val store = PatternStore(context)
        val current = list.indexOfFirst { it.id == store.selectedId }
        // Selected Glyph not in this list (e.g. a custom one): next goes to the first, previous to the last.
        val target = if (current < 0) (if (delta > 0) 0 else list.size - 1) else (current + delta + list.size) % list.size
        activate(context, store, list[target].id)
    }

    /** Jumps to a random Glyph from the carousel's list (never the one already showing). */
    fun shuffle(context: Context, appWidgetId: Int) {
        val list = entries(context, appWidgetId)
        if (list.size < 2) return
        val store = PatternStore(context)
        activate(context, store, list.filter { it.id != store.selectedId }.random().id)
    }

    /** Makes [id] the Glyph on the back and remembers the carousel did it, so removing the widget can undo it. */
    private fun activate(context: Context, store: PatternStore, id: String) {
        store.selectedId = id
        SimpleWidgetReceiver.state(context).edit { putString(KEY_SET_BY_CAROUSEL, id) }
    }

    /** Last carousel removed: take its Glyph off the back, unless the user has since picked another one. */
    fun onAllRemoved(context: Context) {
        val state = SimpleWidgetReceiver.state(context)
        val mine = state.getString(KEY_SET_BY_CAROUSEL, null) ?: return
        state.edit { remove(KEY_SET_BY_CAROUSEL) }
        val store = PatternStore(context)
        if (store.selectedId == mine) store.selectedId = "custom"
    }

    private const val KEY_SET_BY_CAROUSEL = "gl_set_by_carousel"

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val list = entries(context, appWidgetId)
        val store = PatternStore(context)
        var index = list.indexOfFirst { it.id == store.selectedId }
        // What the widget shows is what is active: if the saved Glyph is not in the carousel, show the
        // first one and make it the active Glyph.
        if (index < 0 && list.isNotEmpty()) {
            index = 0
            activate(context, store, list[0].id)
        }
        val receiver = GlyphListReceiver::class.java
        val prev = SimpleWidgetReceiver.actionIntent(context, receiver, ACTION_PREV, appWidgetId)
        val next = SimpleWidgetReceiver.actionIntent(context, receiver, ACTION_NEXT, appWidgetId)
        val shuffle = SimpleWidgetReceiver.actionIntent(context, receiver, ACTION_SHUFFLE, appWidgetId)
        return RemoteViews(context.packageName, R.layout.widget_glyph_list).apply {
            if (list.isEmpty()) {
                setTextViewText(R.id.glyph_title, "NO GLYPHS")
                setTextViewText(R.id.glyph_state, "")
                return@apply
            }
            val main = list[index]
            val prevEntry = list[(index - 1 + list.size) % list.size]
            val nextEntry = list[(index + 1) % list.size]
            setImageViewBitmap(R.id.glyph_main_image, GlyphPreviewWidget.draw(GlyphPatterns.build(main.id, context), 240))
            setImageViewBitmap(R.id.glyph_prev_image, GlyphPreviewWidget.draw(GlyphPatterns.build(prevEntry.id, context), 120))
            setImageViewBitmap(R.id.glyph_next_image, GlyphPreviewWidget.draw(GlyphPatterns.build(nextEntry.id, context), 120))
            setTextViewText(R.id.glyph_title, main.title.uppercase())
            setTextViewText(R.id.glyph_state, "ACTIVE  ${index + 1}/${list.size}")
            setTextColor(R.id.glyph_state, COLOR_ACCENT)
            setOnClickPendingIntent(R.id.glyph_prev_btn, prev)
            setOnClickPendingIntent(R.id.glyph_prev_image, prev)
            setOnClickPendingIntent(R.id.glyph_next_btn, next)
            setOnClickPendingIntent(R.id.glyph_next_image, next)
            // EDIT (or tapping the big Glyph) opens this widget's screen for choosing its Glyphs.
            val edit = PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, GlyphListEditActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            setOnClickPendingIntent(R.id.glyph_main_image, edit)
            setOnClickPendingIntent(R.id.glyph_edit, edit)
            setOnClickPendingIntent(R.id.glyph_shuffle, shuffle)
            setViewVisibility(R.id.glyph_shuffle, if (showShuffle(context, appWidgetId)) View.VISIBLE else View.GONE)
        }
    }
}

class GlyphListReceiver : SimpleWidgetReceiver() {
    override val widget = GlyphListWidget

    override fun onWidgetAction(context: Context, intent: Intent, appWidgetId: Int): Boolean {
        val delta = when (intent.action) {
            GlyphListWidget.ACTION_PREV -> -1
            GlyphListWidget.ACTION_NEXT -> 1
            GlyphListWidget.ACTION_SHUFFLE, GlyphListWidget.ACTION_AUTO_SHUFFLE -> 0
            else -> return false
        }
        val app = context.applicationContext
        val auto = intent.action == GlyphListWidget.ACTION_AUTO_SHUFFLE
        // Save and re-render in one block so they happen in order.
        runWidgetWork("GlyphListReceiver") {
            if (delta == 0) GlyphListWidget.shuffle(app, appWidgetId) else GlyphListWidget.step(app, appWidgetId, delta)
            GlyphListWidget.refresh(app)
            GlyphStatusWidget.refresh(app)
            if (auto) GlyphListWidget.scheduleAutoShuffle(app, appWidgetId)
        }
        return true
    }

    // Alarms are lost on reboot / app update; those also call onUpdate, so restart the timers there.
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        super.onUpdate(context, manager, ids)
        ids.forEach { GlyphListWidget.scheduleAutoShuffle(context, it) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { GlyphListWidget.cancelAutoShuffle(context, it) }
        super.onDeleted(context, ids)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        GlyphListWidget.onAllRemoved(context.applicationContext)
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