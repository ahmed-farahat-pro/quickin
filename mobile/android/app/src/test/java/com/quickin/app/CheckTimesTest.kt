package com.quickin.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Mirror of the backend's `test/unit/check-times-core.test.mjs` and iOS `CheckTimesTests`. */
class CheckTimesTest {
    @Test fun defaults() {
        assertEquals("14:00", CheckTimes.DEFAULT_CHECK_IN)
        assertEquals("12:00", CheckTimes.DEFAULT_CHECK_OUT)
    }

    @Test fun normalizeAcceptsAndPads() {
        assertEquals("14:00", CheckTimes.normalize("14:00"))
        assertEquals("09:05", CheckTimes.normalize("9:05"))
        assertEquals("23:59", CheckTimes.normalize("23:59:00"))
        assertEquals("00:00", CheckTimes.normalize(" 00:00 "))
    }

    @Test fun normalizeRefusesInvalid() {
        listOf("24:00", "12:60", "", "noon", "1200", "12:5", "2:00 PM", "-1:00", null).forEach {
            assertNull("$it", CheckTimes.normalize(it))
        }
    }

    @Test fun componentsFallBack() {
        assertEquals(15 to 30, CheckTimes.components("15:30", "14:00"))
        assertEquals(12 to 0, CheckTimes.components("garbage", "12:00"))
        assertEquals("07:05", CheckTimes.value(7, 5))
    }

    @Test fun displayFollowsLocale() {
        val en = CheckTimes.display("14:00", "14:00", Locale.US)
        assertTrue(en, en.contains("2:00") && en.uppercase().contains("PM"))
        val fr = CheckTimes.display("14:00", "14:00", Locale.FRANCE)
        assertTrue(fr, fr.contains("14"))
        val fb = CheckTimes.display(null, "12:00", Locale.US)
        assertTrue(fb, fb.contains("12:00"))
    }
}
