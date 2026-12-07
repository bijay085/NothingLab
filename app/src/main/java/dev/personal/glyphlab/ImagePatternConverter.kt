package dev.personal.glyphlab

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.min

object ImagePatternConverter {
    private const val SAMPLE_SCALE = 4

    fun convert(source: Bitmap): PixelPattern {
        require(source.width > 0 && source.height > 0)

        val cropSize = min(source.width, source.height)
        val left = (source.width - cropSize) / 2
        val top = (source.height - cropSize) / 2
        val cropped = Bitmap.createBitmap(source, left, top, cropSize, cropSize)
        val sampleSide = PixelPattern.SIDE * SAMPLE_SCALE
        val scaled = Bitmap.createScaledBitmap(
            cropped,
            sampleSide,
            sampleSide,
            true,
        )

        val luminance = FloatArray(PixelPattern.PIXELS)
        val alphaCoverage = FloatArray(PixelPattern.PIXELS)
        var transparentSamples = 0

        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                var weightedLuminance = 0f
                var alphaTotal = 0f
                for (sampleY in 0 until SAMPLE_SCALE) {
                    for (sampleX in 0 until SAMPLE_SCALE) {
                        val color = scaled.getPixel(
                            x * SAMPLE_SCALE + sampleX,
                            y * SAMPLE_SCALE + sampleY,
                        )
                        val alpha = Color.alpha(color) / 255f
                        if (alpha < 0.9f) transparentSamples++
                        val value = 0.2126f * Color.red(color) +
                            0.7152f * Color.green(color) +
                            0.0722f * Color.blue(color)
                        weightedLuminance += value * alpha
                        alphaTotal += alpha
                    }
                }

                val index = y * PixelPattern.SIDE + x
                alphaCoverage[index] = alphaTotal / (SAMPLE_SCALE * SAMPLE_SCALE)
                luminance[index] = if (alphaTotal > 0f) weightedLuminance / alphaTotal else 255f
            }
        }

        val hasTransparentBackground = transparentSamples > sampleSide * sampleSide * 0.05f
        val extracted = if (hasTransparentBackground) {
            BooleanArray(PixelPattern.PIXELS) { alphaCoverage[it] >= 0.28f }
        } else {
            extractOpaqueImage(luminance)
        }

        removeIsolatedPixels(extracted)
        return PixelPattern.fromPixels { x, y -> extracted[y * PixelPattern.SIDE + x] }
    }

    private fun extractOpaqueImage(values: FloatArray): BooleanArray {
        val sorted = values.sorted()
        val low = sorted[(sorted.lastIndex * 0.05f).toInt()]
        val high = sorted[(sorted.lastIndex * 0.95f).toInt()]
        val range = (high - low).coerceAtLeast(1f)
        val normalized = IntArray(values.size) {
            (((values[it] - low) / range) * 255f).toInt().coerceIn(0, 255)
        }
        val threshold = otsuThreshold(normalized)
        val borderMean = borderMean(normalized)
        val imageMean = normalized.average()
        val darkForeground = borderMean >= imageMean
        val result = BooleanArray(normalized.size) {
            if (darkForeground) normalized[it] <= threshold else normalized[it] >= threshold
        }

        // A background-detection miss usually lights almost the entire matrix.
        if (result.count { it } > PixelPattern.PIXELS * 0.72f) {
            for (index in result.indices) result[index] = !result[index]
        }
        return result
    }

    private fun otsuThreshold(values: IntArray): Int {
        val histogram = IntArray(256)
        values.forEach { histogram[it]++ }
        val total = values.size
        var weightedTotal = 0.0
        for (level in histogram.indices) weightedTotal += level * histogram[level]

        var backgroundWeight = 0
        var backgroundTotal = 0.0
        var bestVariance = -1.0
        var bestThreshold = 127
        for (level in histogram.indices) {
            backgroundWeight += histogram[level]
            if (backgroundWeight == 0) continue
            val foregroundWeight = total - backgroundWeight
            if (foregroundWeight == 0) break
            backgroundTotal += level * histogram[level]
            val backgroundMean = backgroundTotal / backgroundWeight
            val foregroundMean = (weightedTotal - backgroundTotal) / foregroundWeight
            val difference = backgroundMean - foregroundMean
            val variance = backgroundWeight.toDouble() * foregroundWeight * difference * difference
            if (variance > bestVariance) {
                bestVariance = variance
                bestThreshold = level
            }
        }
        return bestThreshold
    }

    private fun borderMean(values: IntArray): Double {
        var total = 0
        var count = 0
        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                if (x == 0 || y == 0 || x == PixelPattern.SIDE - 1 || y == PixelPattern.SIDE - 1) {
                    total += values[y * PixelPattern.SIDE + x]
                    count++
                }
            }
        }
        return total.toDouble() / count
    }

    private fun removeIsolatedPixels(bits: BooleanArray) {
        val original = bits.copyOf()
        for (y in 0 until PixelPattern.SIDE) {
            for (x in 0 until PixelPattern.SIDE) {
                val index = y * PixelPattern.SIDE + x
                if (!original[index]) continue
                var neighbors = 0
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx
                        val ny = y + dy
                        if (nx in 0 until PixelPattern.SIDE && ny in 0 until PixelPattern.SIDE &&
                            original[ny * PixelPattern.SIDE + nx]
                        ) {
                            neighbors++
                        }
                    }
                }
                if (neighbors == 0) bits[index] = false
            }
        }
    }
}
