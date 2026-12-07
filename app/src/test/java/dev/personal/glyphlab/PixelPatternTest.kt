package dev.personal.glyphlab

import org.junit.Assert.*
import org.junit.Test

class PixelPatternTest {
    @Test fun savedPatternRoundTrip() {
        for (entry in GlyphPatterns.entries) {
            val bits = GlyphPatterns.build(entry.id).encode()
            assertEquals(169, bits.length)
            assertEquals(bits, PixelPattern.decode(bits)?.encode())
        }
    }

    @Test fun invalidCustomDataFallsBackSafely() {
        assertNull(PixelPattern.decode(null))
        assertNull(PixelPattern.decode("too short"))
        assertNull(PixelPattern.decode("2".repeat(169)))
    }

    @Test fun paintingDoesNotMutatePreviousPattern() {
        val before = PixelPattern.blank()
        val after = before.change(6, 6, true)
        assertFalse(before[6, 6])
        assertTrue(after[6, 6])
        assertEquals(1, after.encode().count { it == '1' })
        assertFalse(after[-1, 1])
    }

    @Test fun crossIsSymmetric() {
        val p = GlyphPatterns.build("x")
        assertEquals(25, p.encode().count { it == '1' })
        assertTrue(p[6, 6])
        assertTrue(p[0, 0])
        assertTrue(p[12, 0])
    }
}
