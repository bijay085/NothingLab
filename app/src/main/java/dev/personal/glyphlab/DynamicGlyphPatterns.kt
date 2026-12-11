package dev.personal.glyphlab

import android.content.Intent
import android.os.BatteryManager

object DynamicGlyphPatterns {
    private val boltPixels = setOf(
        6 to 2,
        5 to 3, 6 to 3,
        4 to 4, 5 to 4, 6 to 4,
        3 to 5, 4 to 5, 5 to 5, 6 to 5, 7 to 5,
        5 to 6, 6 to 6, 7 to 6,
        6 to 7, 7 to 7,
        7 to 8,
    )

    /**
     * Charging-only frame: ten battery rows, one new row per 10% reached. [state] is the latest
     * ACTION_BATTERY_CHANGED broadcast, and [limit] the configured charge limit.
     */
    fun charging(state: Intent?, limit: Int): PixelPattern {
        val level = state?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = state?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val percent = (level * 100 / scale).coerceIn(0, 100)
        val charging = state?.let {
            it.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 &&
                it.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN) ==
                    BatteryManager.BATTERY_STATUS_CHARGING && percent < limit
        } == true
        val filledRows = (percent / 10).coerceIn(0, 10)
        val currentRow = 11 - filledRows
        val currentRowVisible = charging && filledRows < 10 &&
            (System.currentTimeMillis() / 500L) % 2L == 0L
        return PixelPattern.fromPixels { x, y ->
            val batteryBody = x in 2..10 && y in 2..11
            val completed = batteryBody && y >= 12 - filledRows
            val filling = batteryBody && y == currentRow && currentRowVisible
            val bolt = charging && (x to y) in boltPixels
            completed || filling || bolt
        }
    }
}
