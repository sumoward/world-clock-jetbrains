package ie.sumoward.worldclock

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClockLogicTest {
    private val noon = Instant.parse("2026-12-24T12:00:00Z")

    @Test fun defaultsWinter() {
        assertEquals(
            "Bangalore 17:30  ·  Dublin 12:00  ·  New York 07:00",
            ClockLogic.statusLine(noon, ClockLogic.DEFAULT_ZONES, false, false),
        )
    }

    @Test fun torontoAndDst() {
        val july = Instant.parse("2026-07-01T12:00:00Z")
        assertEquals("08:00", ClockLogic.formatTime(july, "America/Toronto", false, false))
        assertEquals("13:00", ClockLogic.formatTime(july, "Europe/Dublin", false, false))
    }

    @Test fun hour12AndSeconds() {
        assertEquals("05:30 PM", ClockLogic.formatTime(noon, "Asia/Kolkata", true, false))
        assertEquals("07:00:00 AM", ClockLogic.formatTime(noon, "America/New_York", true, true))
        assertEquals("12:00:00", ClockLogic.formatTime(noon, "Europe/Dublin", false, true))
    }

    @Test fun dayAndTooltip() {
        assertEquals("Thu 24 Dec", ClockLogic.formatDay(noon, "Europe/Dublin"))
        val tip = ClockLogic.tooltip(noon, listOf(ZoneEntry("Europe/Dublin", "Dublin")), false, false)
        assertEquals("Dublin: 12:00 (Thu 24 Dec, Europe/Dublin)", tip)
    }

    @Test fun validityAndFallback() {
        assertTrue(ClockLogic.isValidZone("Asia/Kolkata"))
        assertFalse(ClockLogic.isValidZone("Mars/Olympus"))
        assertFalse(ClockLogic.isValidZone(""))
        assertEquals("12:00", ClockLogic.formatTime(noon, "Invalid/Zone", false, false))
        assertTrue(ClockLogic.ALL_ZONES.size > ClockLogic.ZONE_CHOICES.size)
    }

    @Test fun derivesLabelsFromZoneIds() {
        assertEquals("Bangalore", ClockLogic.defaultLabel("Asia/Kolkata"))
        assertEquals("Los Angeles", ClockLogic.defaultLabel("America/Los_Angeles"))
        assertEquals("Buenos Aires", ClockLogic.defaultLabel("America/Argentina/Buenos_Aires"))
        assertEquals("UTC", ClockLogic.defaultLabel("UTC"))
        assertEquals("Zone", ClockLogic.defaultLabel(""))
    }

    @Test fun nextTickIsStrictlyAfterTheCurrentBoundary() {
        assertEquals(1000L, ClockLogic.millisUntilNextTick(noon, true))
        assertEquals(60_000L, ClockLogic.millisUntilNextTick(noon, false))
    }

    @Test fun nextTickAlignsToTheSecondOrMinute() {
        val betweenTicks = noon.plusMillis(30_250)
        assertEquals(750L, ClockLogic.millisUntilNextTick(betweenTicks, true))
        assertEquals(29_750L, ClockLogic.millisUntilNextTick(betweenTicks, false))

        val beforeEpoch = Instant.ofEpochMilli(-1)
        assertEquals(1L, ClockLogic.millisUntilNextTick(beforeEpoch, true))
        assertEquals(1L, ClockLogic.millisUntilNextTick(beforeEpoch, false))
    }
}
