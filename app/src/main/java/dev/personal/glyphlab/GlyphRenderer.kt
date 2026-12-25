package dev.personal.glyphlab

import com.nothing.ketchum.GlyphMatrixManager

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
    @Volatile
    private var cachedBrightness = -1

    @Volatile
    private var cachedIntensity = 0

    /** Maps the 1..100 brightness setting to the SDK's intensity range (never fully dark). */
    fun intensityFor(brightness: Int): Int =
        (32 + (brightness.coerceIn(1, 100) - 1) * 223 / 99).coerceIn(32, 255) * 16

    /** Cached brightness for callers that resolve settings once per tick. */
    fun intensity(store: PatternStore): Int {
        val brightness = store.brightness
        if (brightness != cachedBrightness) {
            cachedIntensity = intensityFor(brightness)
            cachedBrightness = brightness
        }
        return cachedIntensity
    }

    /** SDK frame data for a static pattern. */
    fun patternFrame(
        pattern: PixelPattern,
        store: PatternStore,
        intensity: Int = intensity(store),
    ): IntArray = forDevice(store, IntArray(SDK_FRAME_PIXELS) { index ->
        if (pattern[index % SDK_FRAME_SIDE, index / SDK_FRAME_SIDE]) intensity else 0
    })

    /**
     * SDK frame data for a JSON animation frame, preserving its per-pixel brightness.
     * The user brightness setting acts as a global multiplier.
     */
    fun animationFrame(
        frame: GlyphFrame,
        store: PatternStore,
        intensity: Int = intensity(store),
    ): IntArray? {
        if (frame.side != GlyphDevice.frameSide(store)) return null
        return IntArray(frame.pixels.size) { index ->
            (frame.pixels[index] * intensity / 255).coerceIn(0, MAX_INTENSITY)
        }
    }

    /** [pattern] is whatever should actually be shown right now - the real selection, or an
     * ad-hoc preview of a different design - decoupled from [store]'s persisted selection. */
    fun sendFromActivity(
        manager: GlyphMatrixManager,
        pattern: PixelPattern,
        store: PatternStore,
        intensity: Int = intensity(store),
    ) {
        manager.setAppMatrixFrame(patternFrame(pattern, store, intensity))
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

    // Native 13×13 grid; the 32 corner cells stay zero.
    private const val SDK_FRAME_SIDE = PixelPattern.SIDE
    private const val SDK_FRAME_PIXELS = SDK_FRAME_SIDE * SDK_FRAME_SIDE
    private const val MAX_INTENSITY = 4095
}
