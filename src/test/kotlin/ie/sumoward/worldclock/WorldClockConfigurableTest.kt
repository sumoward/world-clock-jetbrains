package ie.sumoward.worldclock

import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.util.text.HtmlChunk
import java.awt.Component
import java.awt.Container
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JTable
import javax.swing.JTextField
import javax.swing.SwingUtilities
import javax.swing.table.DefaultTableModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorldClockConfigurableTest {
    @Test fun appliesValidRowsAndOptions() = onEdt {
        table.setValueAt("Home", 0, 0)
        table.setValueAt(" Europe/Paris ", 0, 1)
        checkBox("12-hour clock").isSelected = true
        checkBox("Show seconds").isSelected = true

        assertTrue(configurable.isModified())
        configurable.apply()

        assertEquals(ZoneEntry("Europe/Paris", "Home"), settings.zones.first())
        assertTrue(settings.hour12)
        assertTrue(settings.showSeconds)
        assertEquals(1, refreshCount)
        assertFalse(configurable.isModified())
    }

    @Test fun invalidRowPreservesEveryEditAndDoesNotApplySettings() = onEdt {
        val originalZones = settings.zones.toList()
        table.setValueAt("Home", 0, 0)
        assertTrue(table.editCellAt(1, 1))
        ((table.editorComponent as JComboBox<*>).editor.editorComponent as JTextField).text = "Mars/Olympus"
        checkBox("Show seconds").isSelected = true

        val error = assertFailsWith<ConfigurationException> { configurable.apply() }

        assertEquals(HtmlChunk.text("Row 2 has an invalid IANA time zone: \"Mars/Olympus\".").toString(), error.messageHtml.toString())
        assertEquals(originalZones, settings.zones)
        assertFalse(settings.showSeconds)
        assertEquals(0, refreshCount)
        assertEquals(3, table.rowCount)
        assertEquals("Home", table.getValueAt(0, 0))
        assertEquals("Mars/Olympus", table.getValueAt(1, 1))
        assertTrue(configurable.isModified())
    }

    @Test fun blankZoneReportsItsRow() = onEdt {
        table.setValueAt("  ", 0, 1)

        val error = assertFailsWith<ConfigurationException> { configurable.apply() }

        assertEquals(HtmlChunk.text("Row 1 has an invalid IANA time zone: \"\".").toString(), error.messageHtml.toString())
    }

    @Test fun emptyTableCannotBeApplied() = onEdt {
        val originalZones = settings.zones.toList()
        (table.model as DefaultTableModel).rowCount = 0

        val error = assertFailsWith<ConfigurationException> { configurable.apply() }

        assertEquals(HtmlChunk.text("Please configure at least one valid IANA time zone.").toString(), error.messageHtml.toString())
        assertEquals(originalZones, settings.zones)
    }

    @Test fun detectsUncommittedLabelAndZoneEdits() = onEdt {
        assertFalse(configurable.isModified())
        assertTrue(table.editCellAt(0, 0))
        assertFalse(configurable.isModified())
        (table.editorComponent as JTextField).text = "Home"
        assertEquals("Bangalore", table.getValueAt(0, 0))
        assertTrue(configurable.isModified())
        table.cellEditor.cancelCellEditing()

        assertFalse(configurable.isModified())
        table.moveColumn(1, 0)
        assertTrue(table.editCellAt(0, 0))
        assertFalse(configurable.isModified())
        ((table.editorComponent as JComboBox<*>).editor.editorComponent as JTextField).text = "Asia/Tokyo"
        assertEquals("Asia/Kolkata", table.model.getValueAt(0, 1))
        assertTrue(configurable.isModified())
        configurable.apply()
        assertEquals(ZoneEntry("Asia/Tokyo", "Tokyo"), settings.zones.first())
    }

    @Test fun renamesDefaultAndBlankLabelsButPreservesCustomLabels() = onEdt {
        button("Add zone").doClick(0)
        val addedRow = table.rowCount - 1
        assertEquals("Toronto", table.getValueAt(addedRow, 0))
        assertTrue(table.editCellAt(addedRow, 1))
        (table.editorComponent as JComboBox<*>).selectedItem = "America/Los_Angeles"
        assertEquals("Los Angeles", table.getValueAt(addedRow, 0))

        table.setValueAt(" ", 1, 0)
        table.setValueAt("Europe/London", 1, 1)
        assertEquals("London", table.getValueAt(1, 0))

        table.setValueAt("Home", 2, 0)
        table.setValueAt("UTC", 2, 1)
        assertEquals("Home", table.getValueAt(2, 0))
    }

    @Test fun rowActionsFollowSelectionAndRowCount() = onEdt {
        val remove = button("Remove")
        val up = button("Move up")
        val down = button("Move down")
        assertFalse(remove.isEnabled)
        assertFalse(up.isEnabled)
        assertFalse(down.isEnabled)

        table.setRowSelectionInterval(0, 0)
        assertTrue(remove.isEnabled)
        assertFalse(up.isEnabled)
        assertTrue(down.isEnabled)

        table.setRowSelectionInterval(2, 2)
        assertTrue(up.isEnabled)
        assertFalse(down.isEnabled)
        remove.doClick(0)
        table.setRowSelectionInterval(1, 1)
        remove.doClick(0)
        table.setRowSelectionInterval(0, 0)
        assertFalse(remove.isEnabled)
        assertFalse(up.isEnabled)
        assertFalse(down.isEnabled)
    }

    @Test fun appliesCustomColourValidatesInvalidHexAndResetsToAuto() = onEdt {
        table.setValueAt("#6d28d9", 1, 2)
        assertTrue(configurable.isModified())
        configurable.apply()
        assertEquals("#6D28D9", settings.zones[1].color)
        assertFalse(configurable.isModified())

        table.setValueAt("not-a-hex", 1, 2)
        assertFailsWith<ConfigurationException> { configurable.apply() }
        assertEquals("#6D28D9", settings.zones[1].color)

        table.setRowSelectionInterval(1, 1)
        button("Auto colour").doClick(0)
        configurable.apply()
        assertEquals("", settings.zones[1].color)
    }

    private class Fixture {
        val settings = WorldClockSettings()
        var refreshCount = 0
        val configurable = WorldClockConfigurable({ settings }, { refreshCount++ })
        private val panel = configurable.createComponent()
        val table = components(panel).filterIsInstance<JTable>().single()

        fun button(text: String) = components(panel).filterIsInstance<JButton>().single { it.text == text }
        fun checkBox(text: String) = components(panel).filterIsInstance<JCheckBox>().single { it.text == text }

        private fun components(component: Component): Sequence<Component> = sequence {
            yield(component)
            if (component is Container) {
                component.components.forEach { yieldAll(components(it)) }
            }
        }
    }

    private fun onEdt(block: Fixture.() -> Unit) {
        var result: Result<Unit>? = null
        SwingUtilities.invokeAndWait { result = runCatching { Fixture().block() } }
        result!!.getOrThrow()
    }
}
