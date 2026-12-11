package dev.personal.glyphlab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleWindowTest {
    private val all = 0b1111111
    private val monday = 0b0000001
    private fun m(h: Int, min: Int = 0) = h * 60 + min

    @Test fun insideAndOutsideSameDayWindow() {
        assertTrue(windowsActive("09:00-17:00", all, m(12), 2))
        assertFalse(windowsActive("09:00-17:00", all, m(8, 59), 2))
        assertFalse(windowsActive("09:00-17:00", all, m(17), 2)) // end is exclusive
    }

    @Test fun midnightWindowBelongsToStartDay() {
        // Monday only: active Monday 22:00 and Tuesday 03:00, not Monday 03:00 or Tuesday 22:00.
        assertTrue(windowsActive("21:00-05:00", monday, m(22), 0))
        assertTrue(windowsActive("21:00-05:00", monday, m(3), 1))
        assertFalse(windowsActive("21:00-05:00", monday, m(3), 0))
        assertFalse(windowsActive("21:00-05:00", monday, m(22), 1))
    }

    @Test fun sundayWindowRollsIntoMonday() {
        assertTrue(windowsActive("22:00-07:00", 0b1000000, m(6), 0))
    }

    @Test fun disallowedDayNeverActive() {
        assertFalse(windowsActive("00:00-23:59", monday, m(12), 3))
    }

    @Test fun multipleWindows() {
        assertTrue(windowsActive("08:00-09:00, 18:00-19:00", all, m(18, 30), 4))
        assertFalse(windowsActive("08:00-09:00, 18:00-19:00", all, m(12), 4))
    }

    @Test fun nextEdgeIsTheNearestStartOrEnd() {
        assertEquals(60, minutesUntilNextEdge(listOf(m(7), m(7, 30)), m(6)))
        assertEquals(30, minutesUntilNextEdge(listOf(m(7), m(7, 30)), m(7))) // 07:00 itself has passed
        assertEquals(m(24) - m(7, 30) + m(7), minutesUntilNextEdge(listOf(m(7), m(7, 30)), m(7, 30)))
        assertEquals(m(2), minutesUntilNextEdge(listOf(m(21), m(5)), m(3))) // across midnight
    }

    @Test fun malformedInputIsInactiveNotACrash() {
        for (bad in listOf("", "garbage", "25:00-26:00", "09:00", "09:00-", "a:b-c:d")) {
            assertFalse(bad, windowsActive(bad, all, m(12), 0))
        }
    }
}
