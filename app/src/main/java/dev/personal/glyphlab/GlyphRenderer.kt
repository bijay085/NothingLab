package dev.personal.glyphlab

import android.content.Context
import com.nothing.ketchum.GlyphMatrixManager
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Direct 13×13 output for the Phone (4a) Pro Glyph Matrix. */
object GlyphRenderer {
    private fun colors(pattern: PixelPattern, store: PatternStore, orientation: Int = 0): IntArray {
        val intensity = (32 + (store.brightness - 1) * 223 / 99).coerceIn(32, 255) * 16
        val theta = Math.toRadians(orientation.toDouble())
        val cosT = cos(theta)
        val sinT = sin(theta)
        return IntArray(PixelPattern.SIDE * PixelPattern.SIDE) { index ->
            val outputX = index % PixelPattern.SIDE
            val outputY = index / PixelPattern.SIDE
            val dx = outputX - 6.0
            val dy = outputY - 6.0
            val sourceX = (dx * cosT + dy * sinT + 6.0).roundToInt()
            val sourceY = (-dx * sinT + dy * cosT + 6.0).roundToInt()
            if (pattern[sourceX, sourceY]) intensity else 0
        }
    }

    /** [pattern] is whatever should actually be shown right now - the real selection, or an
     * ad-hoc preview of a different design - decoupled from [store]'s persisted selection. */
    fun sendFromActivity(
        context: Context,
        manager: GlyphMatrixManager,
        pattern: PixelPattern,
        store: PatternStore,
        orientation: Int = 0,
    ) {
        manager.setAppMatrixFrame(colors(pattern, store, orientation))
    }

    fun sendFromToy(
        context: Context,
        manager: GlyphMatrixManager,
        store: PatternStore,
        orientation: Int = 0,
    ) {
        manager.setMatrixFrame(colors(store.current(), store, orientation))
    }
}
