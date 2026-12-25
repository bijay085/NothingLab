package dev.personal.glyphlab

import org.json.JSONObject

/**
 * A brightness-preserving animation frame: 13×13 for the Phone (4a) Pro, or 25×25 for Phone (3).
 *
 * Pixel values are logical brightness values in the JSON format's 0..255 range.
 * The renderer converts them to the SDK's device intensity range.
 */
data class GlyphFrame(
    val pixels: IntArray,
    val durationMs: Long,
) {
    init {
        require(pixels.size == PixelPattern.PIXELS || pixels.size == PHONE3_PIXELS) {
            "Glyph frames must contain ${PixelPattern.PIXELS} (4a Pro) or $PHONE3_PIXELS (Phone 3) pixels"
        }
        require(durationMs > 0L) { "Frame duration must be positive" }
        require(pixels.all { it in 0..255 }) { "Pixel brightness must be between 0 and 255" }
    }

    /** Side of this frame's grid: 13 for the 4a Pro, 25 for Phone (3). */
    val side: Int get() = if (pixels.size == PHONE3_PIXELS) PHONE3_SIDE else PixelPattern.SIDE

    /** Brightness at (x, y) of the 13×13 grid; a Phone (3) frame is sampled down (brightest cell wins). */
    fun brightnessAt(x: Int, y: Int): Int {
        if (side == PixelPattern.SIDE) return pixels[y * PixelPattern.SIDE + x]
        val x0 = x * side / PixelPattern.SIDE
        val x1 = ((x + 1) * side + PixelPattern.SIDE - 1) / PixelPattern.SIDE
        val y0 = y * side / PixelPattern.SIDE
        val y1 = ((y + 1) * side + PixelPattern.SIDE - 1) / PixelPattern.SIDE
        var best = 0
        for (sy in y0 until minOf(y1, side)) for (sx in x0 until minOf(x1, side)) {
            best = maxOf(best, pixels[sy * side + sx])
        }
        return best
    }

    override fun equals(other: Any?): Boolean =
        other is GlyphFrame && durationMs == other.durationMs && pixels.contentEquals(other.pixels)

    override fun hashCode(): Int = 31 * pixels.contentHashCode() + durationMs.hashCode()

    companion object {
        const val PHONE3_SIDE = 25
        const val PHONE3_PIXELS = PHONE3_SIDE * PHONE3_SIDE
    }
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
 * Parses Glyph Museum files. Two formats exist and they are never mixed:
 * - [parse]: v4, 137 LEDs, Nothing Phone (4a) Pro (13×13 circular matrix).
 * - [parsePhone3]: v1, 489 LEDs, Nothing Phone (3) (25×25 circular matrix).
 * Each stores only the real LEDs, row by row, centred; the parser puts them back on the grid.
 */
object GlyphAnimationJson {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024

    fun parseImport(json: String, phone3: Boolean? = null): GlyphAnimation {
        require(json.isNotBlank()) { "JSON is empty" }
        require(json.length <= MAX_IMPORT_BYTES && json.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
            "The JSON file is too large"
        }
        val root = JSONObject(json.trim())
        return parse(root, phone3 ?: (root.opt("v") == 1))
    }

    fun parse(json: String, targetSide: Int = PixelPattern.SIDE): GlyphAnimation {
        require(targetSide == PixelPattern.SIDE) { "The 4a Pro matrix is 13?13" }
        return parse(JSONObject(json), phone3 = false)
    }

    fun parsePhone3(json: String): GlyphAnimation = parse(JSONObject(json), phone3 = true)

    fun parseFor(json: String, phone3: Boolean): GlyphAnimation =
        if (phone3) parsePhone3(json) else parse(json)

    private fun parse(root: JSONObject, phone3: Boolean): GlyphAnimation = if (phone3) {
        parseFrames(root, version = 1, device = "Phone (3)", ledCount = PHONE3_LED_COUNT, expand = ::expandPhone3Frame)
    } else {
        parseFrames(root, version = 4, device = "Phone (4a) Pro", ledCount = LED_COUNT, expand = ::expand4aProFrame)
    }

    private fun parseFrames(
        root: JSONObject,
        version: Int,
        device: String,
        ledCount: Int,
        expand: (IntArray) -> IntArray,
    ): GlyphAnimation {
        require(root.opt("v") == version) {
            "Unsupported Glyph format: expected $device format v$version"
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
                require(pixels.length() == ledCount) {
                    "Frame $index is not a $device frame: expected $ledCount LEDs"
                }
                val sourcePixels = IntArray(ledCount) { pixelIndex ->
                    val value = pixels.opt(pixelIndex)
                    require(value is Int && value in 0..255) {
                        "Frame $index pixel $pixelIndex must be an integer from 0 to 255"
                    }
                    value
                }
                val targetPixels = expand(sourcePixels)
                val durationMs = if (sourceFrame.has("d")) {
                    val value = sourceFrame.opt("d")
                    require(value is Int && value.toLong() in MIN_FRAME_DURATION_MS..MAX_FRAME_DURATION_MS) {
                        "Frame $index duration must be between $MIN_FRAME_DURATION_MS and $MAX_FRAME_DURATION_MS ms"
                    }
                    value.toLong()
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

    /**
     * Parses only enough of a bundled file to build a thumbnail: validates every frame's pixel
     * rows, keeps the single best-scoring row set, and expands just that one frame to the grid.
     * Returns the representative frame and the total frame count.
     */
    fun parsePreview(json: String, phone3: Boolean, threshold: Int): Pair<GlyphFrame, Int> {
        val root = JSONObject(json.trim())
        val version = if (phone3) 1 else 4
        val device = if (phone3) "Phone (3)" else "Phone (4a) Pro"
        val ledCount = if (phone3) PHONE3_LED_COUNT else LED_COUNT
        val expand = if (phone3) ::expandPhone3Frame else ::expand4aProFrame
        require(root.opt("v") == version) {
            "Unsupported Glyph format: expected $device format v$version"
        }
        val sourceFrames = root.optJSONArray("frames")
            ?: throw IllegalArgumentException("Glyph JSON is missing frames")
        require(sourceFrames.length() > 0) { "Glyph animations must contain at least one frame" }
        var bestScore = -1L
        var bestPixels: IntArray? = null
        for (index in 0 until sourceFrames.length()) {
            val sourceFrame = sourceFrames.optJSONObject(index)
                ?: throw IllegalArgumentException("Frame $index is not an object")
            val pixels = sourceFrame.optJSONArray("p")
                ?: throw IllegalArgumentException("Frame $index is missing pixel data")
            require(pixels.length() == ledCount) {
                "Frame $index is not a $device frame: expected $ledCount LEDs"
            }
            val sourcePixels = IntArray(ledCount) { pixelIndex ->
                val value = pixels.opt(pixelIndex)
                require(value is Int && value in 0..255) {
                    "Frame $index pixel $pixelIndex must be an integer from 0 to 255"
                }
                value
            }
            val score = sourcePixels.count { it >= threshold }.toLong() * 256L +
                sourcePixels.sumOf { it.toLong() }
            if (score > bestScore) {
                bestScore = score
                bestPixels = sourcePixels
            }
        }
        return GlyphFrame(expand(bestPixels!!), DEFAULT_FRAME_DURATION_MS) to sourceFrames.length()
    }

    private fun expand4aProFrame(pixels: IntArray): IntArray {
        val grid = IntArray(PixelPattern.PIXELS)
        var index = 0
        PixelPattern.MATRIX_ROW_WIDTHS.forEachIndexed { row, width ->
            val start = (PixelPattern.SIDE - width) / 2
            repeat(width) { column ->
                grid[row * PixelPattern.SIDE + start + column] = pixels[index++]
            }
        }
        return grid
    }

    /** Widths of Phone (3)'s 25 rows: cells inside a circle of radius² 153 (sums to 489). */
    internal val PHONE3_ROW_WIDTHS: IntArray = IntArray(GlyphFrame.PHONE3_SIDE) { y ->
        val dy = y - 12
        (0 until GlyphFrame.PHONE3_SIDE).count { x -> (x - 12) * (x - 12) + dy * dy <= 153 }
    }

    private fun expandPhone3Frame(pixels: IntArray): IntArray {
        val side = GlyphFrame.PHONE3_SIDE
        val grid = IntArray(GlyphFrame.PHONE3_PIXELS)
        var index = 0
        PHONE3_ROW_WIDTHS.forEachIndexed { row, width ->
            val start = (side - width) / 2
            repeat(width) { column -> grid[row * side + start + column] = pixels[index++] }
        }
        return grid
    }

    private const val LED_COUNT = 137
    private const val PHONE3_LED_COUNT = 489

    private const val DEFAULT_FRAME_DURATION_MS = 40L
    private const val MIN_FRAME_DURATION_MS = 16L
    private const val MAX_FRAME_DURATION_MS = 10_000L
}
/** Small state holder for duration-aware playback on a Handler or coroutine. */
class GlyphAnimationPlayer(private val animation: GlyphAnimation) {
    private var animationStartedAtMs: Long = Long.MIN_VALUE

    /** Cumulative end time of each frame within one cycle, for O(log n) frame lookup. */
    private val frameEndsMs = LongArray(animation.frames.size).also { ends ->
        var total = 0L
        animation.frames.forEachIndexed { index, frame ->
            total += frame.durationMs
            ends[index] = total
        }
    }
    private val cycleDurationMs = frameEndsMs.last()

    /** A single-frame design never changes, so callers needn't wake for it. */
    val isStatic: Boolean get() = animation.frames.size == 1

    fun reset(nowMs: Long) {
        animationStartedAtMs = nowMs
    }

    /** Position within the current cycle, to pause on and later [seek] back to. */
    fun position(nowMs: Long): Long =
        if (animationStartedAtMs == Long.MIN_VALUE) 0L else cycleElapsed(nowMs)

    fun seek(nowMs: Long, positionMs: Long) {
        animationStartedAtMs = nowMs - positionMs
    }

    fun frameAt(nowMs: Long): GlyphFrame {
        if (animationStartedAtMs == Long.MIN_VALUE || nowMs < animationStartedAtMs) reset(nowMs)
        return animation.frames[indexAt(cycleElapsed(nowMs))]
    }

    /**
     * Time until the visible frame changes, so callers can sleep exactly that long instead of
     * polling. Single-frame animations return the whole (static) cycle length.
     */
    fun millisUntilNextFrame(nowMs: Long): Long {
        if (animationStartedAtMs == Long.MIN_VALUE || nowMs < animationStartedAtMs) reset(nowMs)
        val elapsed = cycleElapsed(nowMs)
        return (frameEndsMs[indexAt(elapsed)] - elapsed).coerceAtLeast(1L)
    }

    // Keep one fixed cycle origin so short animations loop back to frame 0 correctly.
    private fun cycleElapsed(nowMs: Long): Long = (nowMs - animationStartedAtMs) % cycleDurationMs

    /** First frame whose end time is strictly after [cycleElapsedMs]. */
    private fun indexAt(cycleElapsedMs: Long): Int {
        var low = 0
        var high = frameEndsMs.size - 1
        while (low < high) {
            val mid = (low + high) ushr 1
            if (frameEndsMs[mid] > cycleElapsedMs) high = mid else low = mid + 1
        }
        return low
    }
}
