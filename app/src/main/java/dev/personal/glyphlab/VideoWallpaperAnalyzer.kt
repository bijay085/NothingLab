package dev.personal.glyphlab

import android.content.Context
import android.media.MediaMetadataRetriever
import java.io.File

/** What we actually know about a candidate video, and whether it's a decent wallpaper fit. */
data class VideoSuitability(
    val widthPx: Int,
    val heightPx: Int,
    val durationMs: Long,
    val verdict: Verdict,
    val detail: String,
) {
    enum class Verdict { GOOD, LOW_RESOLUTION, WRONG_ASPECT, UNREADABLE }
}

object VideoWallpaperAnalyzer {
    /** How far a video's aspect ratio can drift from the screen's before it's flagged. */
    private const val ASPECT_TOLERANCE = 0.15

    fun analyze(context: Context, file: File): VideoSuitability {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            var width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            var height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            // A 90/270 rotation swaps which dimension is actually "up" on screen.
            if (rotation == 90 || (rotation == 270)) {
                val swap = width; width = height; height = swap
            }
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            if (width <= 0 || height <= 0) {
                return VideoSuitability(width, height, duration, VideoSuitability.Verdict.UNREADABLE, "Couldn't read this video's resolution.")
            }
            val screen = screenSize(context)
            val verdict = verdict(width, height, screen)
            return VideoSuitability(width, height, duration, verdict, detail(width, height, screen, verdict))
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
                // Nothing more we can do if release itself fails.
            }
        }
    }

    /** Plain-language statement of what a video needs to fill the screen without cropping,
     * stretching, or softening - shown once, up front, instead of only per-video verdicts. */
    fun requirement(context: Context): String {
        val (screenW, screenH) = screenSize(context)
        val gcd = run {
            var a = screenW; var b = screenH
            while (b != 0) { val t = b; b = a % b; a = t }
            a.coerceAtLeast(1)
        }
        return "Needs at least ${screenW}x$screenH (your screen), " +
            "roughly a ${screenW / gcd}:${screenH / gcd} portrait shape. " +
            "Duration doesn't matter - it loops automatically."
    }

    /** Lightweight version for list rows: works straight off MediaStore's reported width/height,
     * no need to open the file. */
    fun describe(context: Context, width: Int, height: Int): Pair<VideoSuitability.Verdict, String> =
        if (width <= 0 || height <= 0) {
            VideoSuitability.Verdict.UNREADABLE to "Resolution unknown"
        } else {
            val screen = screenSize(context)
            val verdict = verdict(width, height, screen)
            verdict to detail(width, height, screen, verdict)
        }

    private fun screenSize(context: Context): Pair<Int, Int> {
        val bounds = context.getSystemService(android.view.WindowManager::class.java)
            .currentWindowMetrics.bounds
        return bounds.width() to bounds.height()
    }

    private fun verdict(
        width: Int,
        height: Int,
        screen: Pair<Int, Int>,
    ): VideoSuitability.Verdict {
        val (screenW, screenH) = screen
        val videoAspect = width.toDouble() / height
        val screenAspect = screenW.toDouble() / screenH
        if (kotlin.math.abs(videoAspect - screenAspect) / screenAspect > ASPECT_TOLERANCE) {
            return VideoSuitability.Verdict.WRONG_ASPECT
        }
        if (height < screenH || width < screenW) return VideoSuitability.Verdict.LOW_RESOLUTION
        return VideoSuitability.Verdict.GOOD
    }

    private fun detail(
        width: Int,
        height: Int,
        screen: Pair<Int, Int>,
        verdict: VideoSuitability.Verdict,
    ): String {
        val (screenW, screenH) = screen
        return when (verdict) {
            VideoSuitability.Verdict.GOOD ->
                "${width}x$height - matches your ${screenW}x$screenH screen well."
            VideoSuitability.Verdict.LOW_RESOLUTION ->
                "${width}x$height is lower than your ${screenW}x$screenH screen - it'll be upscaled and may look soft."
            VideoSuitability.Verdict.WRONG_ASPECT ->
                "${width}x$height is a different shape than your ${screenW}x$screenH screen - expect cropping or letterboxing."
            VideoSuitability.Verdict.UNREADABLE -> "Couldn't read this video's resolution."
        }
    }
}
