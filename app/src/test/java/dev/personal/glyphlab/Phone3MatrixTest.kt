package dev.personal.glyphlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phone3MatrixTest {
    @Test
    fun phone3RowsHold489Leds() {
        assertEquals(489, GlyphAnimationJson.PHONE3_ROW_WIDTHS.sum())
    }

    @Test
    fun phone3RowsAreSymmetricAndCentred() {
        val widths = GlyphAnimationJson.PHONE3_ROW_WIDTHS
        assertEquals(25, widths.size)
        for (row in 0 until 12) assertEquals(widths[row], widths[24 - row])
        assertEquals(25, widths[12])
        assertTrue(widths.all { it % 2 == 1 })
    }

    @Test
    fun phone3FrameIsSampledDownTo13x13() {
        val pixels = IntArray(GlyphFrame.PHONE3_PIXELS)
        pixels[12 * 25 + 12] = 200 // centre LED
        val frame = GlyphFrame(pixels, 40L)
        assertEquals(25, frame.side)
        assertEquals(200, frame.brightnessAt(6, 6))
        assertEquals(0, frame.brightnessAt(0, 0))
    }

    @Test
    fun fourAProFrameKeeps13x13() {
        val frame = GlyphFrame(IntArray(PixelPattern.PIXELS) { 7 }, 40L)
        assertEquals(PixelPattern.SIDE, frame.side)
        assertEquals(7, frame.brightnessAt(3, 4))
    }
}
