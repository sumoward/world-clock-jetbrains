package ie.sumoward.worldclock

import com.intellij.ui.components.JBLabel
import java.awt.Color
import java.awt.event.MouseEvent
import java.time.Instant
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorldClockWidgetTest {
    private val noon = Instant.parse("2026-12-24T12:00:00Z")

    @Test fun tooltipPlacesEachZoneAndHintOnItsOwnLine() {
        assertEquals(
            "<html><span style=\"color:#995000\">Bangalore: 17:30 (Thu 24 Dec, Asia/Kolkata)</span><br>" +
                "<span style=\"color:#087040\">Dublin: 12:00 (Thu 24 Dec, Europe/Dublin)</span><br>" +
                "<span style=\"color:#20478F\">New York: 07:00 (Thu 24 Dec, America/New_York)</span><br>" +
                "Click to configure (Appearance &gt; World Clock)</html>",
            WorldClockWidget.tooltipHtml(noon, ClockLogic.DEFAULT_ZONES, false, false, false),
        )
    }

    @Test fun tooltipEscapesCustomLabelAndZoneText() {
        val zones = listOf(ZoneEntry("Invalid/<Zone>", "<b>Dublin</b> & Paris"))
        assertEquals(
            "<html><span style=\"color:#990F3D\">&lt;b&gt;Dublin&lt;/b&gt; &amp; Paris: 12:00:00 PM " +
                "(Thu 24 Dec, Invalid/&lt;Zone&gt;)</span><br>" +
                "Click to configure (Appearance &gt; World Clock)</html>",
            WorldClockWidget.tooltipHtml(noon, zones, true, true, false),
        )
    }

    @Test fun tooltipWithoutZonesHasOnlyTheHint() {
        assertEquals(
            "<html>Click to configure (Appearance &gt; World Clock)</html>",
            WorldClockWidget.tooltipHtml(noon, emptyList(), false, false, false),
        )
    }

    @Test fun lightStatusBarColoursAreAdjustedForTheIdesDarkTooltip() {
        val background = Color(0x27282E)
        val zone = ZoneEntry("Europe/Dublin", "Dublin")
        val statusColor = RegionColors.resolveColor(zone.zone, zone.color, false)
        val tooltipColor = RegionColors.toHex(RegionColors.ensureContrast(statusColor, background))
        val html = WorldClockWidget.tooltipHtml(noon, listOf(zone), false, false, false, background)
        assertTrue("color:$tooltipColor" in html)
        assertFalse("color:${RegionColors.toHex(statusColor)}" in html)
    }

    @Test fun panelRendersLabelsSeparatorsAndTooltipForBothThemes() {
        SwingUtilities.invokeAndWait {
            var clicks = 0
            val panel = WorldClockPanel { clicks++ }
            val zones = listOf(ZoneEntry("Europe/Dublin", "<html>Dublin"), ZoneEntry("UTC", "UTC", "#112233"))
            assertFalse(panel.isOpaque)
            for (isDark in listOf(false, true)) {
                panel.render(noon, zones, false, false, isDark)
                val labels = panel.components.map { it as JBLabel }
                assertEquals(listOf("<html>Dublin 12:00", "  ·  ", "UTC 12:00"), labels.map { it.text })
                assertEquals(true, labels[0].getClientProperty("html.disable"))
                assertEquals(RegionColors.resolveColor("Europe/Dublin", "", isDark), labels[0].foreground)
                assertEquals(RegionColors.separatorColor(isDark), labels[1].foreground)
                assertEquals(RegionColors.resolveColor("UTC", "#112233", isDark), labels[2].foreground)
                assertEquals(WorldClockWidget.tooltipHtml(noon, zones, false, false, isDark), panel.toolTipText)
                assertEquals(panel.toolTipText, labels[2].toolTipText)
            }
            val child = panel.getComponent(0)
            child.dispatchEvent(MouseEvent(child, MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, 1, false, MouseEvent.BUTTON1))
            assertEquals(1, clicks)
            panel.render(noon, emptyList(), false, false, true)
            assertEquals(0, panel.componentCount)
            assertEquals("<html>Click to configure (Appearance &gt; World Clock)</html>", panel.toolTipText)
        }
    }
}
