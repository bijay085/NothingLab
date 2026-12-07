package dev.personal.glyphlab

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import java.util.Calendar
import kotlin.math.ceil

object DynamicGlyphPatterns {
    private const val LOW_BATTERY_PERCENT = 17

    fun batteryPercent(context: Context): Int {
        val state = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = state?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = state?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        return (level * 100 / scale).coerceIn(0, 100)
    }

    private val boltPixels = setOf(
        6 to 2,
        5 to 3, 6 to 3,
        4 to 4, 5 to 4, 6 to 4,
        3 to 5, 4 to 5, 5 to 5, 6 to 5, 7 to 5,
        5 to 6, 6 to 6, 7 to 6,
        6 to 7, 7 to 7,
        7 to 8,
    )

    fun battery(context: Context): PixelPattern {
        val percent = batteryPercent(context)
        val filledLevels = ceil(percent * 8 / 100.0).toInt().coerceIn(0, 8)
        val state = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        // Charging stays true right up to 100% (or wherever a charge limit kicks in and the
        // phone stops actively charging), so the bolt naturally disappears once charging stops.
        val charging = state?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ==
            BatteryManager.BATTERY_STATUS_CHARGING
        // The bolt stays solid, but briefly blinks off once per configured interval as a
        // "still charging" pulse, until charging stops (full, or a charge limit is reached).
        val blinkIntervalMs = PatternStore(context).chargingBlinkIntervalSec * 1000L
        val blinkOffMs = (blinkIntervalMs / 12).coerceAtLeast(400L)
        val showBolt = charging && System.currentTimeMillis() % blinkIntervalMs >= blinkOffMs
        // Glyph Matrix LEDs are monochrome (intensity only, no RGB), so "low battery color"
        // becomes a blink of the fill bar instead.
        val lowBatteryBlink = !charging && percent <= LOW_BATTERY_PERCENT &&
            (System.currentTimeMillis() / 600) % 2 == 0L

        return PixelPattern.fromPixels { x, y ->
            (showBolt && (x to y) in boltPixels) ||
                (
                    filledLevels > 0 && x in 2..10 && y in (11 - filledLevels)..10 &&
                        !lowBatteryBlink
                    )
        }
    }

    fun volume(context: Context): PixelPattern {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val current = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
        val percent = (current * 100 / max).coerceIn(0, 100)
        val filledLevels = ceil(percent * 8 / 100.0).toInt().coerceIn(0, 8)
        return PixelPattern.fromPixels { x, y ->
            filledLevels > 0 && x in 2..10 && y in (11 - filledLevels)..10
        }
    }

    fun dayProgress(now: Calendar = Calendar.getInstance()): PixelPattern {
        val minutesOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val filledWidth = (minutesOfDay * 11 / 1440).coerceIn(0, 11)
        return PixelPattern.fromPixels { x, y -> y in 5..7 && x in 1..(1 + filledWidth) }
    }
}
