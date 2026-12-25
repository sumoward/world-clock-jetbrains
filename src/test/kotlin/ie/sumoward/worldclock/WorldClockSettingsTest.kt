package ie.sumoward.worldclock

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WorldClockSettingsTest {
    @Test fun keepsValidRowsAndDropsInvalidOnes() {
        val saved = WorldClockSettings().apply {
            zones = mutableListOf(ZoneEntry("Mars/Olympus", "Mars"), ZoneEntry("UTC", "Universal"))
            hour12 = true
            showSeconds = true
        }
        val settings = WorldClockSettings()

        settings.loadState(saved)

        assertEquals(listOf(ZoneEntry("UTC", "Universal")), settings.zones)
        assertTrue(settings.hour12)
        assertTrue(settings.showSeconds)
    }

    @Test fun restoresDefaultsWhenNoValidRowsRemain() {
        val settings = WorldClockSettings()
        val saved = WorldClockSettings().apply {
            zones = mutableListOf(ZoneEntry("", "Blank"), ZoneEntry("Mars/Olympus", "Mars"))
        }

        settings.loadState(saved)
        assertEquals(ClockLogic.DEFAULT_ZONES, settings.zones)

        saved.zones.clear()
        settings.loadState(saved)
        assertEquals(ClockLogic.DEFAULT_ZONES, settings.zones)
    }
}
