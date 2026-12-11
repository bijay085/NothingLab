package dev.personal.glyphlab

import android.graphics.Bitmap
import android.media.FaceDetector
import kotlin.math.abs

/**
 * Finds the part of a picture worth keeping when Fill has to cut off an edge: faces first
 * (platform FaceDetector, no extra library), otherwise the busiest area (edge-energy centre).
 * Returns the focus as 0..1 of the picture's width and height; 0.5/0.5 means the centre.
 */
object WallpaperFocus {
    private const val SIDE = 192

    fun find(source: Bitmap): Pair<Float, Float> {
        if (source.width < 2 || source.height < 2) return 0.5f to 0.5f
        val scale = SIDE.toFloat() / maxOf(source.width, source.height)
        val w = ((source.width * scale).toInt() and 1.inv()).coerceAtLeast(2)
        val h = (source.height * scale).toInt().coerceAtLeast(2)
        val small = Bitmap.createScaledBitmap(source, w, h, true)
        return try {
            faceFocus(small, w, h) ?: busyFocus(small, w, h)
        } catch (_: Exception) {
            0.5f to 0.5f
        } finally {
            if (small !== source) small.recycle()
        }
    }

    private fun faceFocus(small: Bitmap, w: Int, h: Int): Pair<Float, Float>? {
        // FaceDetector only accepts RGB_565 with an even width.
        val rgb = small.copy(Bitmap.Config.RGB_565, false) ?: return null
        val faces = arrayOfNulls<FaceDetector.Face>(4)
        val found = FaceDetector(w, h, faces.size).findFaces(rgb, faces)
        rgb.recycle()
        var sum = 0f
        var x = 0f
        var y = 0f
        val mid = android.graphics.PointF()
        for (i in 0 until found) {
            val face = faces[i] ?: continue
            face.getMidPoint(mid)
            val weight = face.eyesDistance() * face.confidence()
            sum += weight
            x += mid.x * weight
            y += mid.y * weight
        }
        if (sum <= 0f) return null
        return (x / sum / w).coerceIn(0f, 1f) to (y / sum / h).coerceIn(0f, 1f)
    }

    /** Centre of mass of local contrast; a flat picture falls back to the centre. */
    private fun busyFocus(small: Bitmap, w: Int, h: Int): Pair<Float, Float> {
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        fun luma(i: Int): Int {
            val c = px[i]
            return ((c shr 16 and 0xFF) * 3 + (c shr 8 and 0xFF) * 6 + (c and 0xFF)) / 10
        }
        var total = 0.0
        var sx = 0.0
        var sy = 0.0
        for (yy in 0 until h - 1) {
            for (xx in 0 until w - 1) {
                val i = yy * w + xx
                val e = (abs(luma(i) - luma(i + 1)) + abs(luma(i) - luma(i + w))).toDouble()
                total += e
                sx += e * xx
                sy += e * yy
            }
        }
        if (total < w * h * 1.0) return 0.5f to 0.5f
        return (sx / total / w).toFloat().coerceIn(0f, 1f) to (sy / total / h).toFloat().coerceIn(0f, 1f)
    }
}
