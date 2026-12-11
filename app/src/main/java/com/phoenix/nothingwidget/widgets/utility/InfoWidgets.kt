package com.phoenix.nothingwidget.widgets.utility

import android.Manifest
import android.app.ActivityManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import android.text.format.DateFormat
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.phoenix.nothingwidget.R
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import dev.personal.glyphlab.GlyphPatterns
import dev.personal.glyphlab.PatternStore
import dev.personal.glyphlab.PixelPattern
import java.util.Date

// -------------------------------------------------------------- Storage / RAM

object StorageWidget : SimpleWidget {
    private const val GB = 1_000_000_000.0
    private const val BAR_DOTS = 12

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val dataDir = StatFs(Environment.getDataDirectory().path)
        val storageTotal = dataDir.blockCountLong * dataDir.blockSizeLong
        val storageUsed = storageTotal - dataDir.availableBlocksLong * dataDir.blockSizeLong
        val memory = ActivityManager.MemoryInfo().also {
            context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(it)
        }
        val ramUsed = memory.totalMem - memory.availMem
        return RemoteViews(context.packageName, R.layout.widget_storage).apply {
            setTextViewText(R.id.st_storage_title, "STORAGE  ${gb(storageUsed)} / ${gb(storageTotal)} GB")
            setTextViewText(R.id.st_storage_bar, usageBar(storageUsed, storageTotal))
            setTextViewText(R.id.st_ram_title, "RAM  ${gb(ramUsed)} / ${gb(memory.totalMem)} GB")
            setTextViewText(R.id.st_ram_bar, usageBar(ramUsed, memory.totalMem))
        }
    }

    private fun gb(bytes: Long) = "%.1f".format(bytes / GB)

    private fun usageBar(used: Long, total: Long): CharSequence {
        val filled = if (total <= 0) 0 else (used.toDouble() / total * BAR_DOTS).toInt().coerceIn(0, BAR_DOTS)
        val high = total > 0 && used.toDouble() / total > 0.9
        return dotBar(filled, BAR_DOTS, onColor = if (high) COLOR_ACCENT else COLOR_ON)
    }
}

class StorageReceiver : SimpleWidgetReceiver() {
    override val widget = StorageWidget
    override val refreshIntervalMs = 10L * 60_000L
}

// ----------------------------------------------------------------- Next event

object NextEventWidget : SimpleWidget {
    private const val LOOKAHEAD_MS = 24L * 3_600_000L

    private class Event(val title: String, val begin: Long)

    override fun build(context: Context, appWidgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_next_event)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            views.setTextViewText(R.id.ne_title, "Allow calendar access")
            views.setTextViewText(R.id.ne_time, "Tap to show your next event")
            views.setTextViewText(R.id.ne_in, "")
            views.setOnClickPendingIntent(
                R.id.widget_next_event_root,
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, CalendarPermissionActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            return views
        }
        val now = System.currentTimeMillis()
        val event = next(context, now)
        views.setTextViewText(R.id.ne_title, event?.title ?: "No events")
        views.setTextViewText(
            R.id.ne_time,
            if (event == null) "Nothing in the next 24 hours" else DateFormat.getTimeFormat(context).format(Date(event.begin)),
        )
        views.setTextViewText(R.id.ne_in, event?.let { countdown(it, now) }.orEmpty())
        SimpleWidgetReceiver.openAppIntent(context)?.let {
            // Opens the calendar app when there is one, otherwise this app.
            val calendar = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val target = if (calendar.resolveActivity(context.packageManager) != null) {
                PendingIntent.getActivity(context, 1, calendar, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            } else {
                it
            }
            views.setOnClickPendingIntent(R.id.widget_next_event_root, target)
        }
        return views
    }

    private fun countdown(event: Event, now: Long): String {
        if (event.begin <= now) return "NOW"
        val minutes = ((event.begin - now) / 60_000).toInt().coerceAtLeast(1)
        return if (minutes >= 60) "IN ${minutes / 60}H ${minutes % 60}M" else "IN ${minutes}M"
    }

    private fun next(context: Context, now: Long): Event? {
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now)
            ContentUris.appendId(it, now + LOOKAHEAD_MS)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        return try {
            context.contentResolver.query(uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC")
                ?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val allDay = cursor.getInt(3) == 1
                        val end = cursor.getLong(2)
                        // Skip all-day events (they would always read as "now") and finished ones.
                        if (!allDay && end > now) {
                            return Event(
                                cursor.getString(0).orEmpty().ifBlank { "(No title)" },
                                cursor.getLong(1),
                            )
                        }
                    }
                    null
                }
        } catch (_: SecurityException) {
            null
        }
    }
}

class NextEventReceiver : SimpleWidgetReceiver() {
    override val widget = NextEventWidget
    override val refreshIntervalMs = 15L * 60_000L
}

/** One-shot screen that asks for calendar access, then refreshes the widget. */
class CalendarPermissionActivity : ComponentActivity() {
    private val request = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        val app = applicationContext
        launchWidgetWork("CalendarPermission") {
            SimpleWidgetReceiver.renderAll(app, NextEventReceiver::class.java, NextEventWidget)
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        request.launch(Manifest.permission.READ_CALENDAR)
    }
}

// --------------------------------------------------------------- Glyph preview

/** Draws a Glyph as the 137-LED matrix bitmap used by the Glyph Slider widget. */
object GlyphPreviewWidget {
    private const val SIZE_PX = 260

    /** The real 137-LED circular layout: lit LEDs white with a soft glow, unlit ones faint. */
    internal fun draw(pattern: PixelPattern, sizePx: Int = SIZE_PX): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pitch = sizePx / PixelPattern.SIDE.toFloat()
        val radius = pitch * 0.34f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                if (!PixelPattern.isLed(x, y)) continue
                val cx = (x + 0.5f) * pitch
                val cy = (y + 0.5f) * pitch
                if (pattern[x, y]) {
                    paint.color = Color.argb(46, 255, 255, 255)
                    canvas.drawCircle(cx, cy, radius * 1.8f, paint)
                    paint.color = Color.WHITE
                } else {
                    paint.color = Color.argb(40, 255, 255, 255)
                }
                canvas.drawCircle(cx, cy, radius, paint)
            }
        }
        return bitmap
    }
}
