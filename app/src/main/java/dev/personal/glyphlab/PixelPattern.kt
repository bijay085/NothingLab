package dev.personal.glyphlab

/** A logical 13×13 monochrome frame, stored in row-major order. */
class PixelPattern private constructor(private val bits: BooleanArray) {
    operator fun get(x: Int, y: Int): Boolean =
        x in 0 until SIDE && y in 0 until SIDE && bits[(y * SIDE) + x]

    fun change(x: Int, y: Int, on: Boolean): PixelPattern {
        if (x !in 0 until SIDE || y !in 0 until SIDE) return this
        val next = bits.copyOf()
        next[y * SIDE + x] = on
        return PixelPattern(next)
    }

    fun encode(): String = buildString(PIXELS) { bits.forEach { append(if (it) '1' else '0') } }

    companion object {
        const val SIDE = 13
        const val PIXELS = SIDE * SIDE

        /**
         * LEDs per row of the Phone (4a) Pro's circular 137-LED Glyph Matrix (centered in each
         * 13-cell row). Single source of truth for JSON expansion and previews.
         */
        val MATRIX_ROW_WIDTHS = intArrayOf(5, 9, 11, 11, 13, 13, 13, 13, 13, 11, 11, 9, 5)

        /** Whether (x, y) is a physical LED (the 32 corner cells of the 13×13 grid are not). */
        fun isLed(x: Int, y: Int): Boolean {
            if (y !in 0 until SIDE) return false
            val width = MATRIX_ROW_WIDTHS[y]
            val start = (SIDE - width) / 2
            return x in start until start + width
        }

        fun blank(): PixelPattern = PixelPattern(BooleanArray(PIXELS))
        fun fromPixels(test: (x: Int, y: Int) -> Boolean): PixelPattern =
            PixelPattern(BooleanArray(PIXELS) { test(it % SIDE, it / SIDE) })
        fun decode(encoded: String?): PixelPattern? {
            if (encoded == null || encoded.length != PIXELS || encoded.any { it != '0' && it != '1' }) return null
            return PixelPattern(BooleanArray(PIXELS) { encoded[it] == '1' })
        }
    }
}
