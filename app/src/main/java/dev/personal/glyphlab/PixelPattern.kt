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

    fun invert(): PixelPattern = PixelPattern(BooleanArray(PIXELS) { !bits[it] })

    fun encode(): String = buildString(PIXELS) { bits.forEach { append(if (it) '1' else '0') } }

    companion object {
        const val SIDE = 13
        const val PIXELS = SIDE * SIDE
        fun blank(): PixelPattern = PixelPattern(BooleanArray(PIXELS))
        fun full(): PixelPattern = PixelPattern(BooleanArray(PIXELS) { true })
        fun fromPixels(test: (x: Int, y: Int) -> Boolean): PixelPattern =
            PixelPattern(BooleanArray(PIXELS) { test(it % SIDE, it / SIDE) })
        fun decode(encoded: String?): PixelPattern? {
            if (encoded == null || encoded.length != PIXELS || encoded.any { it != '0' && it != '1' }) return null
            return PixelPattern(BooleanArray(PIXELS) { encoded[it] == '1' })
        }

        /**
         * Midpoint circle algorithm: the pixels of a crisp, fully 8-connected circle outline.
         * Distance-threshold tests (`dx*dx+dy*dy in a..b`) can leave 1-pixel gaps on a 13x13
         * grid depending on angle; this never does, and never adds pixels off the true circle.
         */
        @Suppress("unused")
        fun circleOutline(cx: Int, cy: Int, radius: Int): Set<Pair<Int, Int>> {
            val points = mutableSetOf<Pair<Int, Int>>()
            var x = radius
            var y = 0
            var d = 1 - radius
            while (x >= y) {
                for ((sx, sy) in listOf(
                    x to y, y to x, -y to x, -x to y,
                    -x to -y, -y to -x, y to -x, x to -y,
                )) {
                    points += (cx + sx) to (cy + sy)
                }
                y++
                if (d < 0) {
                    d += 2 * y + 1
                } else {
                    x--
                    d += 2 * (y - x) + 1
                }
            }
            return points
        }
    }
}
