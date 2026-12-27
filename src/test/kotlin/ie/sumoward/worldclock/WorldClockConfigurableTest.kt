package ie.sumoward.worldclock

import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.util.text.HtmlChunk
import com.intellij.ui.JBColor
import java.awt.Color
import java.awt.Component
import java.awt.Container
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JComboBox
import javax.swing.JLabel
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

    @Test fun picksAndResetsOnlyTheSelectedRowsColour() = onEdt {
        val pick = button("Pick colour...")
        val reset = button("Reset colour")
        assertEquals("Colour", table.getColumnName(2))
        assertFalse(pick.isEnabled)
        assertFalse(reset.isEnabled)
        assertEquals("Auto", colourCell(0).text)
        assertTrue(colourCell(0).icon != null)

        table.setRowSelectionInterval(0, 0)
        nextColor = Color(0x123ABC)
        pick.doClick(0)
        assertEquals(RegionColors.resolveColor("Asia/Kolkata", "", !JBColor.isBright()), pickerInitial)
        assertEquals("#123ABC", colourCell(0).text)
        assertEquals("Auto", colourCell(1).text)
        assertTrue(configurable.isModified())
        button("Move down").doClick(0)
        configurable.apply()
        assertEquals(ZoneEntry("Asia/Kolkata", "Bangalore", "#123ABC"), settings.zones[1])

        configurable.reset()
        assertEquals("#123ABC", colourCell(1).text)
        table.setRowSelectionInterval(1, 1)
        nextColor = null
        pick.doClick(0)
        assertEquals(Color(0x123ABC), pickerInitial)
        assertEquals("#123ABC", colourCell(1).text)
        reset.doClick(0)
        configurable.apply()
        assertEquals("", settings.zones[1].color)
        assertEquals("Auto", colourCell(1).text)
    }

    @Test fun validatesTypedColourAndResetDefaultsRestoresAuto() = onEdt {
        val original = settings.zones.toList()
        assertTrue(table.editCellAt(1, 2))
        (table.editorComponent as JTextField).text = "#12345z"
        assertTrue(configurable.isModified())
        val error = assertFailsWith<ConfigurationException> { configurable.apply() }
        assertEquals(HtmlChunk.text("Row 2 colour must be #RRGGBB or blank for Auto.").toString(), error.messageHtml.toString())
        assertEquals(original, settings.zones)
        assertEquals("#12345z", colourCell(1).text)
        assertEquals(0, refreshCount)

        table.setValueAt("#aabbcc", 1, 2)
        configurable.apply()
        assertEquals("#AABBCC", settings.zones[1].color)
        assertFalse(configurable.isModified())
        button("Add zone").doClick(0)
        assertEquals("Auto", colourCell(table.rowCount - 1).text)
        button("Reset defaults").doClick(0)
        configurable.apply()
        assertEquals(original, settings.zones)
    }

    private class Fixture {
        val settings = WorldClockSettings()
        var refreshCount = 0
        var nextColor: Color? = null
        var pickerInitial: Color? = null
        val configurable = WorldClockConfigurable({ settings }, { refreshCount++ }) { _, initial ->
            pickerInitial = initial
            nextColor
        }
        private val panel = configurable.createComponent()
        val table = components(panel).filterIsInstance<JTable>().single()

        fun button(text: String) = components(panel).filterIsInstance<JButton>().single { it.text == text }
        fun checkBox(text: String) = components(panel).filterIsInstance<JCheckBox>().single { it.text == text }
        fun colourCell(row: Int) = table.prepareRenderer(table.getCellRenderer(row, 2), row, 2) as JLabel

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
