package ie.sumoward.worldclock

import com.intellij.util.xmlb.XmlSerializer
import org.jdom.Element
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

    @Test fun loadsOldXmlWithoutColourAndRoundTripsAnOverride() {
        val oldXml = Element("WorldClockSettings").addContent(
            Element("option").setAttribute("name", "zones").addContent(
                Element("list").addContent(
                    Element("ZoneEntry")
                        .addContent(Element("option").setAttribute("name", "zone").setAttribute("value", "UTC"))
                        .addContent(Element("option").setAttribute("name", "label").setAttribute("value", "Office")),
                ),
            ),
        )
        val settings = WorldClockSettings()
        settings.loadState(XmlSerializer.deserialize(oldXml, WorldClockSettings::class.java))
        assertEquals(listOf(ZoneEntry("UTC", "Office", "")), settings.zones)

        settings.zones.single().color = "#d23e51"
        val newXml = XmlSerializer.serialize(settings)
        val reloaded = WorldClockSettings()
        reloaded.loadState(XmlSerializer.deserialize(newXml, WorldClockSettings::class.java))
        assertEquals(listOf(ZoneEntry("UTC", "Office", "#D23E51")), reloaded.zones)
    }

    @Test fun recoversAutoForAnInvalidSavedColour() {
        val settings = WorldClockSettings()
        val saved = WorldClockSettings().apply {
            zones = mutableListOf(ZoneEntry("UTC", "Office", "bad"))
        }
        settings.loadState(saved)
        assertEquals(listOf(ZoneEntry("UTC", "Office", "")), settings.zones)
    }
}
