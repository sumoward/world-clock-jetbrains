package ie.sumoward.worldclock

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.ui.ComboBox
import java.awt.BorderLayout
import java.awt.FlowLayout
import javax.swing.DefaultCellEditor
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTable
import javax.swing.JTextField
import javax.swing.table.DefaultTableModel

/** Settings > Appearance > World Clock: add/remove/reorder zones,
 *  edit labels, 12/24h, seconds. The status bar widget inherits the active IDE theme. */
class WorldClockConfigurable(
    private val settingsProvider: () -> WorldClockSettings = { WorldClockSettings.getInstance() },
    private val onApply: () -> Unit = { WorldClockWidget.refreshAllWidgets() },
) : Configurable {
    private val tableModel = object : DefaultTableModel(arrayOf("Label", "Time zone"), 0) {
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
        val buttons = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Add zone").apply { addActionListener {
                stopEditing()
                tableModel.addRow(arrayOf("Toronto", "America/Toronto"))
            } })
            add(removeButton)
            add(moveUpButton)
            add(moveDownButton)
            add(JButton("Reset defaults").apply { addActionListener {
                stopEditing()
                tableModel.rowCount = 0
                ClockLogic.DEFAULT_ZONES.forEach { tableModel.addRow(arrayOf(it.label, it.zone)) }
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
            readRows() != s.zones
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

    private fun readRows(): List<ZoneEntry> =
        (0 until tableModel.rowCount).map { row ->
            val zone = readCell(row, 1)
            ZoneEntry(zone, readCell(row, 0).ifBlank { ClockLogic.defaultLabel(zone) })
        }

    override fun apply() {
        stopEditing()
        val rows = readRows()
        if (rows.isEmpty()) {
            throw ConfigurationException("Please configure at least one valid IANA time zone.")
        }
        rows.forEachIndexed { index, (zone) ->
            if (!ClockLogic.isValidZone(zone)) {
                throw ConfigurationException("Row ${index + 1} has an invalid IANA time zone: \"$zone\".")
            }
        }
        val s = settingsProvider()
        s.zones = rows.toMutableList()
        s.hour12 = hour12Box.isSelected
        s.showSeconds = secondsBox.isSelected
        onApply()
    }

    override fun reset() {
        stopEditing()
        val s = settingsProvider()
        tableModel.rowCount = 0
        s.zones.forEach { tableModel.addRow(arrayOf(it.label, it.zone)) }
        hour12Box.isSelected = s.hour12
        secondsBox.isSelected = s.showSeconds
    }
}
