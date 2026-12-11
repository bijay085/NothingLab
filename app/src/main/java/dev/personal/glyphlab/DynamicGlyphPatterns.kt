package dev.personal.glyphlab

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
     * The charging view (only shown while charging): a battery with one row per 10% reached, the
     * row being filled blinking every 500 ms, and a bolt.
     */
    fun charging(percent: Int): PixelPattern {
        val filledRows = (percent / 10).coerceIn(0, 10)
        val currentRow = 11 - filledRows
        val currentRowVisible = filledRows < 10 && (System.currentTimeMillis() / 500L) % 2L == 0L
        return PixelPattern.fromPixels { x, y ->
            val batteryBody = x in 2..10 && y in 2..11
            val completed = batteryBody && y >= 12 - filledRows
            val filling = batteryBody && y == currentRow && currentRowVisible
            completed || filling || (x to y) in boltPixels
        }
    }
}
