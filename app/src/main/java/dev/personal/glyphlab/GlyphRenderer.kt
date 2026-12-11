package dev.personal.glyphlab

import com.nothing.ketchum.GlyphMatrixManager
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renderer for the Glyph Matrix.
 *
 * Designs are built as native Phone (4a) Pro 13×13/169-cell frames (the JSON compact
 * format is 137 active LEDs, expanded by GlyphAnimationJson before reaching this class).
 * On Phone (3) the finished frame is scaled up to its 25×25/625-cell matrix by [forDevice].
 *
 * The Always-on service builds frames with [patternFrame] / [animationFrame] and sends them
 * itself (so it can skip duplicates); the in-app live preview uses the `send*` helpers.
 */
object GlyphRenderer {
    /** SDK frame data for a static pattern, optionally rotated by [orientation] degrees. */
    fun patternFrame(pattern: PixelPattern, store: PatternStore, orientation: Int = 0): IntArray {
        val intensity = globalIntensity(store)
        val theta = Math.toRadians(orientation.toDouble())
        val cosT = cos(theta)
        val sinT = sin(theta)
        return forDevice(store, IntArray(SDK_FRAME_PIXELS) { index ->
            val dx = index % SDK_FRAME_SIDE - CENTER
            val dy = index / SDK_FRAME_SIDE - CENTER
            val sourceX = (dx * cosT + dy * sinT + CENTER).roundToInt()
            val sourceY = (-dx * sinT + dy * cosT + CENTER).roundToInt()
            if (pattern[sourceX, sourceY]) intensity else 0
        })
    }

    /**
     * SDK frame data for a JSON animation frame, preserving its per-pixel brightness.
     * The user brightness setting acts as a global multiplier.
     */
    fun animationFrame(frame: GlyphFrame, store: PatternStore): IntArray {
        val intensity = globalIntensity(store)
        val scaled = IntArray(frame.pixels.size) { index ->
            (frame.pixels[index] * intensity / 255).coerceIn(0, MAX_INTENSITY)
        }
        return when {
            // Native Phone (3) frame on a Phone (3): send as is.
            frame.side == GlyphFrame.PHONE3_SIDE && GlyphDevice.isPhone3(store) -> scaled
            // A Phone (3) frame can only reach a 4a Pro if the model setting changed mid-play.
            frame.side == GlyphFrame.PHONE3_SIDE -> IntArray(SDK_FRAME_PIXELS) { index ->
                frame.brightnessAt(index % SDK_FRAME_SIDE, index / SDK_FRAME_SIDE) * intensity / 255
            }
            else -> forDevice(store, scaled)
        }
    }

    /** In-app live preview of an animation frame. */
    fun sendAnimationFrame(manager: GlyphMatrixManager, frame: GlyphFrame, store: PatternStore) {
        manager.setAppMatrixFrame(animationFrame(frame, store))
    }

    /** [pattern] is whatever should actually be shown right now - the real selection, or an
     * ad-hoc preview of a different design - decoupled from [store]'s persisted selection. */
    fun sendFromActivity(
        manager: GlyphMatrixManager,
        pattern: PixelPattern,
        store: PatternStore,
        orientation: Int = 0,
    ) {
        manager.setAppMatrixFrame(patternFrame(pattern, store, orientation))
    }

    /** Nearest-neighbour upscale of a 13×13 frame for Phone (3); unchanged on the 4a Pro. */
    private fun forDevice(store: PatternStore, frame: IntArray): IntArray {
        if (!GlyphDevice.isPhone3(store)) return frame
        val side = GlyphDevice.frameSide(store)
        return IntArray(side * side) { index ->
            val x = (index % side + 0.5) * SDK_FRAME_SIDE / side
            val y = (index / side + 0.5) * SDK_FRAME_SIDE / side
            frame[y.toInt() * SDK_FRAME_SIDE + x.toInt()]
        }
    }

    /** Maps the 1..100 brightness setting to the SDK's intensity range (never fully dark). */
    private fun globalIntensity(store: PatternStore): Int =
        (32 + (store.brightness - 1) * 223 / 99).coerceIn(32, 255) * 16

    // Native 13×13 grid; the 32 corner cells stay zero.
    private const val SDK_FRAME_SIDE = PixelPattern.SIDE
    private const val SDK_FRAME_PIXELS = SDK_FRAME_SIDE * SDK_FRAME_SIDE
    private const val CENTER = (SDK_FRAME_SIDE - 1) / 2.0
    private const val MAX_INTENSITY = 4095
}
