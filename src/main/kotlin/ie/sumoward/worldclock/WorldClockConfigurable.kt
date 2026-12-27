package ie.sumoward.worldclock

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.JBColor
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.FlowLayout
import java.awt.Graphics
import java.util.Locale
import javax.swing.DefaultCellEditor
import javax.swing.Icon
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JColorChooser
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTable
import javax.swing.JTextField
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.DefaultTableModel

/** Settings > Appearance > World Clock: add/remove/reorder zones,
 *  edit labels, optional per-region colours (national defaults when Auto), 12/24h, seconds. */
class WorldClockConfigurable(
    private val settingsProvider: () -> WorldClockSettings = { WorldClockSettings.getInstance() },
    private val onApply: () -> Unit = { WorldClockWidget.refreshAllWidgets() },
) : Configurable {
    private val tableModel = object : DefaultTableModel(arrayOf("Label", "Time zone", "Colour"), 0) {
        override fun setValueAt(value: Any?, row: Int, column: Int) {
            if (column == 1) {
                val oldZone = getValueAt(row, column)?.toString()?.trim().orEmpty()
                val newZone = value?.toString()?.trim().orEmpty()
                val label = getValueAt(row, 0)?.toString().orEmpty()
                if (newZone != oldZone && (label.isBlank() || label == ClockLogic.defaultLabel(oldZone))) {
                    super.setValueAt(ClockLogic.defaultLabel(newZone), row, 0)
                }
            }
            super.setValueAt(value, row, column)
        }
    }
    private val table = JTable(tableModel).apply {
        putClientProperty("terminateEditOnFocusLost", true)
    }
    private val removeButton = JButton("Remove").apply {
        addActionListener {
            stopEditing()
            val row = table.selectedRow
            if (row >= 0 && tableModel.rowCount > 1) tableModel.removeRow(row)
        }
    }
    private val moveUpButton = JButton("Move up").apply { addActionListener { move(-1) } }
    private val moveDownButton = JButton("Move down").apply { addActionListener { move(1) } }
    private val setColourButton = JButton("Set colour…").apply {
        addActionListener {
            stopEditing()
            val row = table.selectedRow
            if (row < 0) return@addActionListener
            val zone = tableModel.getValueAt(row, 1)?.toString()?.trim().orEmpty()
            val rawColor = parseColourCell(tableModel.getValueAt(row, 2)?.toString())
            val initial = if (rawColor.isNotEmpty()) {
                Color.decode(rawColor)
            } else {
                val pair = ClockLogic.defaultZoneColorPair(zone)
                JBColor(Color.decode(pair.light), Color.decode(pair.dark))
            }
            val chosen = JColorChooser.showDialog(table, "Choose region colour", initial)
            if (chosen != null) {
                val hex = String.format(Locale.ENGLISH, "#%02X%02X%02X", chosen.red, chosen.green, chosen.blue)
                tableModel.setValueAt(hex, row, 2)
            }
        }
    }
    private val resetColourButton = JButton("Auto colour").apply {
        addActionListener {
            stopEditing()
            val row = table.selectedRow
            if (row >= 0) tableModel.setValueAt(AUTO_COLOUR_LABEL, row, 2)
        }
    }
    private val hour12Box = JCheckBox("12-hour clock")
    private val secondsBox = JCheckBox("Show seconds")

    init {
        table.selectionModel.addListSelectionListener { updateRowButtons() }
        tableModel.addTableModelListener { updateRowButtons() }
    }

    override fun getDisplayName(): String = "World Clock"

    override fun createComponent(): JComponent {
        val zoneCombo = ComboBox(ClockLogic.ALL_ZONES.toTypedArray()).apply {
            isEditable = true
        }
        table.columnModel.getColumn(table.convertColumnIndexToView(0)).cellEditor = DefaultCellEditor(JTextField())
        table.columnModel.getColumn(table.convertColumnIndexToView(1)).cellEditor = object : DefaultCellEditor(zoneCombo) {
            override fun getCellEditorValue(): Any? = zoneCombo.editor.item
        }
        val colourCol = table.columnModel.getColumn(table.convertColumnIndexToView(2))
        colourCol.cellEditor = DefaultCellEditor(JTextField())
        colourCol.cellRenderer = object : DefaultTableCellRenderer() {
            override fun getTableCellRendererComponent(
                tbl: JTable,
                value: Any?,
                isSelected: Boolean,
                hasFocus: Boolean,
                row: Int,
                column: Int,
            ): Component {
                val comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column)
                val zone = tableModel.getValueAt(row, 1)?.toString()?.trim().orEmpty()
                val rawColor = parseColourCell(value?.toString())
                val pair = ClockLogic.resolveZoneColorPair(ZoneEntry(zone, "", rawColor))
                val swatch = JBColor(Color.decode(pair.light), Color.decode(pair.dark))
                text = if (rawColor.isEmpty()) AUTO_COLOUR_LABEL else rawColor
                icon = SwatchIcon(swatch)
                return comp
            }
        }
        val buttons = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Add zone").apply { addActionListener {
                stopEditing()
                tableModel.addRow(arrayOf("Toronto", "America/Toronto", AUTO_COLOUR_LABEL))
            } })
            add(removeButton)
            add(moveUpButton)
            add(moveDownButton)
            add(setColourButton)
            add(resetColourButton)
            add(JButton("Reset defaults").apply { addActionListener {
                stopEditing()
                tableModel.rowCount = 0
                ClockLogic.DEFAULT_ZONES.forEach {
                    tableModel.addRow(arrayOf(it.label, it.zone, displayColourCell(it.color)))
                }
                hour12Box.isSelected = false
                secondsBox.isSelected = false
            } })
        }
        val checks = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(hour12Box)
            add(secondsBox)
        }
        val panel = JPanel(BorderLayout()).apply {
            add(JScrollPane(table), BorderLayout.CENTER)
            add(JPanel(BorderLayout()).apply {
                add(buttons, BorderLayout.NORTH)
                add(checks, BorderLayout.SOUTH)
            }, BorderLayout.SOUTH)
        }
        reset()
        return panel
    }

    private fun updateRowButtons() {
        val row = table.selectedRow
        val rowCount = tableModel.rowCount
        removeButton.isEnabled = row in 0 until rowCount && rowCount > 1
        moveUpButton.isEnabled = row in 1 until rowCount
        moveDownButton.isEnabled = row in 0 until rowCount - 1
        setColourButton.isEnabled = row in 0 until rowCount
        resetColourButton.isEnabled = row in 0 until rowCount
    }

    private fun stopEditing() {
        if (table.isEditing) table.cellEditor?.stopCellEditing()
    }

    private fun move(delta: Int) {
        stopEditing()
        val r = table.selectedRow
        val target = r + delta
        if (r < 0 || target < 0 || target >= tableModel.rowCount) return
        tableModel.moveRow(r, r, target)
        table.setRowSelectionInterval(target, target)
    }

    override fun isModified(): Boolean {
        val s = settingsProvider()
        return hour12Box.isSelected != s.hour12 ||
            secondsBox.isSelected != s.showSeconds ||
            readRawRows() != s.zones.map { Triple(it.zone, it.label, it.color) }
    }

    private fun readCell(row: Int, column: Int): String {
        val value = if (
            table.isEditing && row == table.editingRow && column == table.convertColumnIndexToModel(table.editingColumn)
        ) {
            table.cellEditor?.cellEditorValue
        } else {
            tableModel.getValueAt(row, column)
        }
        return value?.toString()?.trim().orEmpty()
    }

    private fun readRawRows(): List<Triple<String, String, String>> =
        (0 until tableModel.rowCount).map { row ->
            val zone = readCell(row, 1)
            val label = readCell(row, 0).ifBlank { ClockLogic.defaultLabel(zone) }
            val rawCol = readCell(row, 2)
            val normalized = if (rawCol.isBlank() || rawCol.equals(AUTO_COLOUR_LABEL, ignoreCase = true)) {
                ""
            } else {
                ClockLogic.normalizeHexColor(rawCol).ifEmpty { rawCol }
            }
            Triple(zone, label, normalized)
        }

    override fun apply() {
        stopEditing()
        val rows = readRawRows()
        if (rows.isEmpty()) {
            throw ConfigurationException("Please configure at least one valid IANA time zone.")
        }
        val validated = rows.mapIndexed { index, (zone, label, color) ->
            if (!ClockLogic.isValidZone(zone)) {
                throw ConfigurationException("Row ${index + 1} has an invalid IANA time zone: \"$zone\".")
            }
            if (color.isNotEmpty() && ClockLogic.normalizeHexColor(color).isEmpty()) {
                throw ConfigurationException("Row ${index + 1} has an invalid hex colour: \"$color\" (use #RRGGBB or Auto).")
            }
            ZoneEntry(zone, label, ClockLogic.normalizeHexColor(color))
        }
        val s = settingsProvider()
        s.zones = validated.toMutableList()
        s.hour12 = hour12Box.isSelected
        s.showSeconds = secondsBox.isSelected
        onApply()
    }

    override fun reset() {
        stopEditing()
        val s = settingsProvider()
        tableModel.rowCount = 0
        s.zones.forEach {
            tableModel.addRow(arrayOf(it.label, it.zone, displayColourCell(it.color)))
        }
        hour12Box.isSelected = s.hour12
        secondsBox.isSelected = s.showSeconds
    }

    private class SwatchIcon(private val color: Color) : Icon {
        override fun getIconWidth(): Int = 12
        override fun getIconHeight(): Int = 12
        override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
            g.color = color
            g.fillRect(x, y + 1, 10, 10)
            g.color = JBColor.border()
            g.drawRect(x, y + 1, 10, 10)
        }
    }

    companion object {
        internal const val AUTO_COLOUR_LABEL = "Auto"

        private fun displayColourCell(color: String): String =
            ClockLogic.normalizeHexColor(color).ifEmpty { AUTO_COLOUR_LABEL }

        private fun parseColourCell(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty() || trimmed.equals(AUTO_COLOUR_LABEL, ignoreCase = true)) return ""
            return ClockLogic.normalizeHexColor(trimmed)
        }
    }
}
