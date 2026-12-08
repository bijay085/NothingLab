package dev.personal.glyphlab

import android.content.Context
import com.nothing.ketchum.GlyphMatrixManager
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renderer for the Phone (4a) Pro DEVICE_25111p only.
 *
 * Important: the SDK input here is the native 13×13/169-cell frame. The JSON compact
 * format is 137 active LEDs, but it must be expanded by GlyphAnimationJson before
 * reaching this class. Never change this back to Phone (3)'s 25×25/625-cell frame.
 */
object GlyphRenderer {
    private fun colors(pattern: PixelPattern, store: PatternStore, orientation: Int = 0): IntArray {
        val intensity = (32 + (store.brightness - 1) * 223 / 99).coerceIn(32, 255) * 16
        val theta = Math.toRadians(orientation.toDouble())
        val cosT = cos(theta)
        val sinT = sin(theta)
        return IntArray(SDK_FRAME_PIXELS) { index ->
            val outputX = index % SDK_FRAME_SIDE
            val outputY = index / SDK_FRAME_SIDE
            val dx = outputX - 6.0
            val dy = outputY - 6.0
            val sourceX = (dx * cosT + dy * sinT + 6.0).roundToInt()
            val sourceY = (-dx * sinT + dy * cosT + 6.0).roundToInt()
            if (sourceX in 0 until PixelPattern.SIDE && sourceY in 0 until PixelPattern.SIDE &&
                pattern[sourceX, sourceY]
            ) intensity else 0
        }
    }

    /**
     * Sends a JSON animation frame while preserving its per-pixel brightness.
     * The user brightness setting acts as a global multiplier.
     */
    fun sendAnimationFrame(
        manager: GlyphMatrixManager,
        frame: GlyphFrame,
        store: PatternStore,
    ) {
        manager.setAppMatrixFrame(animationColors(frame, store))
    }

    /** Sends an animation through the Always-on Glyph Toy channel. */
    fun sendAnimationFrameFromToy(
        manager: GlyphMatrixManager,
        frame: GlyphFrame,
        store: PatternStore,
    ) {
        manager.setMatrixFrame(animationColors(frame, store))
    }

    private fun animationColors(frame: GlyphFrame, store: PatternStore): IntArray {
        val globalIntensity = (32 + (store.brightness - 1) * 223 / 99) * 16
        return IntArray(SDK_FRAME_PIXELS) { index ->
            (frame.pixels[index] * globalIntensity / 255).coerceIn(0, 4095)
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

    fun sendPatternFromToy(
        manager: GlyphMatrixManager,
        pattern: PixelPattern,
        store: PatternStore,
        orientation: Int = 0,
    ) {
        manager.setMatrixFrame(colors(pattern, store, orientation))
    }

    // Phone (4a) Pro accepts native 13×13 data; the 32 corner cells remain zero.
    private const val PHONE_4A_PRO_MATRIX_SIDE = 13
    private const val SDK_FRAME_SIDE = PHONE_4A_PRO_MATRIX_SIDE
    private const val SDK_FRAME_PIXELS = SDK_FRAME_SIDE * SDK_FRAME_SIDE

    init {
        check(PixelPattern.SIDE == PHONE_4A_PRO_MATRIX_SIDE) {
            "Glyph renderer and PixelPattern must stay 13×13 for Phone (4a) Pro"
        }
    }
}
