package dev.personal.glyphlab

import org.json.JSONObject

/**
 * A brightness-preserving animation frame for the 13×13 Glyph Matrix.
 *
 * Pixel values are logical brightness values in the JSON format's 0..255 range.
 * The renderer converts them to the SDK's device intensity range.
 */
data class GlyphFrame(
    val pixels: IntArray,
    val durationMs: Long,
) {
    init {
        require(pixels.size == PixelPattern.PIXELS) {
            "Glyph frames must contain exactly ${PixelPattern.PIXELS} pixels"
        }
        require(durationMs > 0L) { "Frame duration must be positive" }
        require(pixels.all { it in 0..255 }) { "Pixel brightness must be between 0 and 255" }
    }

    fun brightnessAt(x: Int, y: Int): Int = pixels[y * PixelPattern.SIDE + x]

    override fun equals(other: Any?): Boolean =
        other is GlyphFrame && durationMs == other.durationMs && pixels.contentEquals(other.pixels)

    override fun hashCode(): Int = 31 * pixels.contentHashCode() + durationMs.hashCode()
}

data class GlyphAnimation(
    val title: String,
    val description: String,
    val author: String?,
    val sourceUrl: String?,
    val frames: List<GlyphFrame>,
) {
    init {
        require(frames.isNotEmpty()) { "Glyph animations must contain at least one frame" }
    }

    /** Representative thumbnail frame; avoids blank intro/outro frames in animated previews. */
    fun representativeFrame(threshold: Int = 24): GlyphFrame =
        frames.maxByOrNull { frame ->
            frame.pixels.count { it >= threshold }.toLong() * 256L +
                frame.pixels.sumOf { it.toLong() }
        } ?: frames.last()
}

/**
 * Parses only Glyph Museum v4 files for the Nothing Phone (4a) Pro.
 *
 * The 4a Pro format stores its circular matrix as 137 LEDs in centered rows.
 * No Phone (3) 489-LED files or full square matrices are accepted.
 */
object GlyphAnimationJson {
    fun parse(json: String, targetSide: Int = PixelPattern.SIDE): GlyphAnimation {
        require(targetSide == PixelPattern.SIDE) { "The 4a Pro matrix is 13×13" }

        val root = JSONObject(json)
        require(root.optInt("v", -1) == 4) {
            "Unsupported Glyph format: expected Phone (4a) Pro format v4"
        }
        val meta = root.optJSONObject("meta")
        val sourceFrames = root.optJSONArray("frames")
            ?: throw IllegalArgumentException("Glyph JSON is missing frames")

        val frames = buildList(sourceFrames.length()) {
            for (index in 0 until sourceFrames.length()) {
                val sourceFrame = sourceFrames.optJSONObject(index)
                    ?: throw IllegalArgumentException("Frame $index is not an object")
                val pixels = sourceFrame.optJSONArray("p")
                    ?: throw IllegalArgumentException("Frame $index is missing pixel data")
                require(pixels.length() == LED_COUNT) {
                    "Frame $index is not a 4a Pro frame: expected $LED_COUNT LEDs"
                }
                val sourcePixels = IntArray(LED_COUNT) { pixelIndex ->
                    val value = pixels.optInt(pixelIndex, Int.MIN_VALUE)
                    require(value in 0..255) {
                        "Frame $index pixel $pixelIndex must be an integer from 0 to 255"
                    }
                    value
                }
                val targetPixels = expand4aProFrame(sourcePixels)
                val durationMs = if (sourceFrame.has("d")) {
                    val value = sourceFrame.optLong("d", Long.MIN_VALUE)
                    require(value in MIN_FRAME_DURATION_MS..MAX_FRAME_DURATION_MS) {
                        "Frame $index duration must be between $MIN_FRAME_DURATION_MS and $MAX_FRAME_DURATION_MS ms"
                    }
                    value
                } else {
                    DEFAULT_FRAME_DURATION_MS
                }

                add(GlyphFrame(targetPixels, durationMs))
            }
        }

        return GlyphAnimation(
            title = meta?.optString("title").orEmpty(),
            description = meta?.optString("description").orEmpty(),
            author = meta?.optString("author")?.takeIf(String::isNotBlank),
            sourceUrl = meta?.optString("url")?.takeIf(String::isNotBlank),
            frames = frames,
        )
    }

    private fun expand4aProFrame(pixels: IntArray): IntArray {
        val grid = IntArray(PixelPattern.PIXELS)
        var index = 0
        ROWS_13.forEachIndexed { row, width ->
            val start = (PixelPattern.SIDE - width) / 2
            repeat(width) { column ->
                grid[row * PixelPattern.SIDE + start + column] = pixels[index++]
            }
        }
        return grid
    }

    private val ROWS_13 = intArrayOf(
        5, 9, 11, 11, 13, 13, 13, 13, 13, 11, 11, 9, 5,
    )
    private const val LED_COUNT = 137

    private const val DEFAULT_FRAME_DURATION_MS = 40L
    private const val MIN_FRAME_DURATION_MS = 16L
    private const val MAX_FRAME_DURATION_MS = 10_000L
}

/** Small state holder for duration-aware playback on a Handler or coroutine. */
class GlyphAnimationPlayer(private val animation: GlyphAnimation) {
    var frameIndex: Int = 0
        private set

    private var frameStartedAtMs: Long = Long.MIN_VALUE
    private val cycleDurationMs = animation.frames.sumOf { it.durationMs }

    fun reset(nowMs: Long) {
        frameIndex = 0
        frameStartedAtMs = nowMs
    }

    fun frameAt(nowMs: Long): GlyphFrame {
        if (frameStartedAtMs == Long.MIN_VALUE || nowMs < frameStartedAtMs) reset(nowMs)

        val elapsedMs = nowMs - frameStartedAtMs
        if (elapsedMs < animation.frames[frameIndex].durationMs) {
            return animation.frames[frameIndex]
        }

        // Jump directly within the animation cycle. A long sleep or screen-off period must not
        // iterate once per frame and block the main thread while catching up.
        val cycleElapsedMs = elapsedMs % cycleDurationMs
        var elapsedBeforeFrameMs = 0L
        for (index in animation.frames.indices) {
            val frameEndMs = elapsedBeforeFrameMs + animation.frames[index].durationMs
            if (cycleElapsedMs < frameEndMs) {
                frameIndex = index
                frameStartedAtMs = nowMs - cycleElapsedMs + elapsedBeforeFrameMs
                return animation.frames[index]
            }
            elapsedBeforeFrameMs = frameEndMs
        }

        // The modulo result is always inside the cycle, so this is unreachable unless the
        // animation data is corrupted after construction.
        frameIndex = 0
        frameStartedAtMs = nowMs
        return animation.frames[0]
    }
}
