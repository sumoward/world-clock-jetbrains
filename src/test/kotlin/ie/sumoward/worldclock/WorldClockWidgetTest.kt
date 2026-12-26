package ie.sumoward.worldclock

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class WorldClockWidgetTest {
    private val noon = Instant.parse("2026-12-24T12:00:00Z")

    @Test fun tooltipPlacesEachZoneAndHintOnItsOwnLine() {
        assertEquals(
            "<html>Bangalore: 17:30 (Thu 24 Dec, Asia/Kolkata)<br>" +
                "Dublin: 12:00 (Thu 24 Dec, Europe/Dublin)<br>" +
                "New York: 07:00 (Thu 24 Dec, America/New_York)<br>" +
                "Click to configure (Appearance &gt; World Clock)</html>",
            WorldClockWidget.tooltipHtml(noon, ClockLogic.DEFAULT_ZONES, false, false),
        )
    }

    @Test fun tooltipEscapesCustomLabelAndZoneText() {
        val zones = listOf(ZoneEntry("Invalid/<Zone>", "<b>Dublin</b> & Paris"))
        assertEquals(
            "<html>&lt;b&gt;Dublin&lt;/b&gt; &amp; Paris: 12:00:00 PM " +
                "(Thu 24 Dec, Invalid/&lt;Zone&gt;)<br>" +
                "Click to configure (Appearance &gt; World Clock)</html>",
            WorldClockWidget.tooltipHtml(noon, zones, true, true),
        )
    }

    @Test fun tooltipWithoutZonesHasOnlyTheHint() {
        assertEquals(
            "<html>Click to configure (Appearance &gt; World Clock)</html>",
            WorldClockWidget.tooltipHtml(noon, emptyList(), false, false),
        )
    }
}
