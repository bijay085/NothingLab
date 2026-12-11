package dev.personal.glyphlab

object DynamicGlyphPatterns {
    /** Analog clock showing the real time; the selected Glyph is redrawn every minute. */
    fun clock(nowMillis: Long = System.currentTimeMillis()): PixelPattern {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minute = cal.get(java.util.Calendar.MINUTE)
        val hour = cal.get(java.util.Calendar.HOUR) + minute / 60.0
        val on = HashSet<Pair<Int, Int>>()
        fun hand(degrees: Double, length: Double) {
            val rad = Math.toRadians(degrees)
            var t = 0.0
            while (t <= length) {
                on += Math.round(6 + t * Math.sin(rad)).toInt() to Math.round(6 - t * Math.cos(rad)).toInt()
                t += 0.25
            }
        }
        hand(minute * 6.0, 4.2)
        hand(hour * 30.0, 2.6)
        return PixelPattern.fromPixels { x, y ->
            Math.hypot(x - 6.0, y - 6.0) in 5.3..6.3 || (x to y) in on
        }
    }

    private const val LEVEL_ROWS = 9

    /**
     * The charging view (only shown while charging): a battery outline that is always lit, so an
     * empty part reads as empty, with one inner row per ~11% reached from the bottom. The next
     * row blinks every 500 ms while charging.
     */
    fun charging(percent: Int): PixelPattern {
        val filledRows = ((percent * LEVEL_ROWS + 50) / 100).coerceIn(0, LEVEL_ROWS)
        val currentRow = 10 - filledRows
        val currentRowVisible = filledRows < LEVEL_ROWS && (System.currentTimeMillis() / 500L) % 2L == 0L
        return PixelPattern.fromPixels { x, y ->
            val outline = x in 3..9 && y in 1..11 && (x == 3 || x == 9 || y == 1 || y == 11)
            val cap = y == 0 && x in 5..7
            val inside = x in 4..8 && y in 2..10
            outline || cap || (inside && (y > currentRow || (y == currentRow && currentRowVisible)))
        }
    }
}
