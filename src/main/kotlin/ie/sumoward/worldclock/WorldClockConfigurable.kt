package ie.sumoward.worldclock

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.FlowLayout
import java.awt.Graphics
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

class WorldClockConfigurable(
    private val settingsProvider: () -> WorldClockSettings = { WorldClockSettings.getInstance() },
    private val onApply: () -> Unit = { WorldClockWidget.refreshAllWidgets() },
    private val chooseColor: (Component, Color) -> Color? = { parent, current ->
        JColorChooser.showDialog(parent, "Pick colour", current)
    },
) : Configurable {
    private data class ZoneRow(val zone: String, val label: String, val color: String = "") {
        fun toEntry() = ZoneEntry(zone, label.ifBlank { ClockLogic.defaultLabel(zone) }, color.uppercase())
    }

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
    private val pickColorButton = JButton("Pick colour...").apply {
        addActionListener {
            stopEditing()
            val row = table.selectedRow
            if (row >= 0) {
                val current = readCell(row, 2)
                val initial = if (current.isNotEmpty() && RegionColors.isValidOverride(current)) {
                    Color.decode(current)
                } else {
                    RegionColors.resolveColor(readCell(row, 1), "", !JBColor.isBright())
                }
                chooseColor(table, initial)?.let { tableModel.setValueAt(RegionColors.toHex(it), row, 2) }
            }
        }
    }
    private val resetColorButton = JButton("Reset colour").apply {
        addActionListener {
            stopEditing()
            val row = table.selectedRow
            if (row >= 0) tableModel.setValueAt("", row, 2)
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
        val colorColumn = table.columnModel.getColumn(table.convertColumnIndexToView(2))
        colorColumn.cellEditor = DefaultCellEditor(JTextField())
        colorColumn.cellRenderer = object : DefaultTableCellRenderer() {
            override fun getTableCellRendererComponent(
                table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int,
            ): Component {
                val color = value?.toString()?.trim().orEmpty()
                super.getTableCellRendererComponent(table, color.ifEmpty { "Auto" }, isSelected, hasFocus, row, column)
                icon = ColorSwatch(RegionColors.resolveColor(readCell(row, 1), color, !JBColor.isBright()))
                return this
            }
        }
        val buttons = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Add zone").apply { addActionListener {
                stopEditing()
                tableModel.addRow(arrayOf("Toronto", "America/Toronto", ""))
            } })
            add(removeButton)
            add(moveUpButton)
            add(moveDownButton)
            add(pickColorButton)
            add(resetColorButton)
            add(JButton("Reset defaults").apply { addActionListener {
                stopEditing()
                tableModel.rowCount = 0
                ClockLogic.DEFAULT_ZONES.forEach { tableModel.addRow(arrayOf(it.label, it.zone, it.color)) }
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
        pickColorButton.isEnabled = row in 0 until rowCount
        resetColorButton.isEnabled = row in 0 until rowCount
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
            readRows().map { it.toEntry() } != s.zones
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

    private fun readRows(): List<ZoneRow> =
        (0 until tableModel.rowCount).map { row ->
            ZoneRow(readCell(row, 1), readCell(row, 0), readCell(row, 2))
        }

    override fun apply() {
        stopEditing()
        val rows = readRows()
        if (rows.isEmpty()) {
            throw ConfigurationException("Please configure at least one valid IANA time zone.")
        }
        rows.forEachIndexed { index, (zone, _, color) ->
            if (!ClockLogic.isValidZone(zone)) {
                throw ConfigurationException("Row ${index + 1} has an invalid IANA time zone: \"$zone\".")
            }
            if (!RegionColors.isValidOverride(color)) {
                throw ConfigurationException("Row ${index + 1} colour must be #RRGGBB or blank for Auto.")
            }
        }
        val s = settingsProvider()
        s.zones = rows.map { it.toEntry() }.toMutableList()
        s.hour12 = hour12Box.isSelected
        s.showSeconds = secondsBox.isSelected
        onApply()
    }

    override fun reset() {
        stopEditing()
        val s = settingsProvider()
        tableModel.rowCount = 0
        s.zones.forEach { tableModel.addRow(arrayOf(it.label, it.zone, it.color)) }
        hour12Box.isSelected = s.hour12
        secondsBox.isSelected = s.showSeconds
    }

    private class ColorSwatch(private val color: Color) : Icon {
        override fun getIconWidth(): Int = JBUI.scale(12)
        override fun getIconHeight(): Int = iconWidth

        override fun paintIcon(component: Component, graphics: Graphics, x: Int, y: Int) {
            graphics.create().let { g ->
                try {
                    g.color = color
                    g.fillRect(x, y, iconWidth, iconHeight)
                    g.color = component.foreground
                    g.drawRect(x, y, iconWidth - 1, iconHeight - 1)
                } finally {
                    g.dispose()
                }
            }
        }
    }
}
