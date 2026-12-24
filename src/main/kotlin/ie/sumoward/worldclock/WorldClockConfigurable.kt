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
import javax.swing.table.DefaultTableModel

/** Settings > Appearance > World Clock: add/remove/reorder zones,
 *  edit labels, 12/24h, seconds. The status bar widget inherits the active IDE theme. */
class WorldClockConfigurable : Configurable {
    private val tableModel = DefaultTableModel(arrayOf("Label", "Time zone"), 0)
    private val table = JTable(tableModel)
    private val hour12Box = JCheckBox("12-hour clock")
    private val secondsBox = JCheckBox("Show seconds")
    private var panel: JPanel? = null

    override fun getDisplayName(): String = "World Clock"

    override fun createComponent(): JComponent {
        val zoneCombo = ComboBox(ClockLogic.ALL_ZONES.toTypedArray()).apply {
            isEditable = true
        }
        table.columnModel.getColumn(1).cellEditor = DefaultCellEditor(zoneCombo)
        val buttons = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Add zone").apply { addActionListener {
                stopEditing()
                tableModel.addRow(arrayOf("Toronto", "America/Toronto"))
            } })
            add(JButton("Remove").apply { addActionListener {
                stopEditing()
                val r = table.selectedRow
                if (r >= 0 && tableModel.rowCount > 1) tableModel.removeRow(r)
            } })
            add(JButton("Move up").apply { addActionListener { move(-1) } })
            add(JButton("Move down").apply { addActionListener { move(1) } })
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
        panel = JPanel(BorderLayout()).apply {
            add(JScrollPane(table), BorderLayout.CENTER)
            add(JPanel(BorderLayout()).apply {
                add(buttons, BorderLayout.NORTH)
                add(checks, BorderLayout.SOUTH)
            }, BorderLayout.SOUTH)
        }
        reset()
        return panel!!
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
        val s = WorldClockSettings.getInstance()
        return hour12Box.isSelected != s.hour12 ||
            secondsBox.isSelected != s.showSeconds ||
            readRows() != s.zones
    }

    private fun readRows(): List<ZoneEntry> =
        (0 until tableModel.rowCount).map {
            val zone = tableModel.getValueAt(it, 1)?.toString()?.trim().orEmpty()
            val label = tableModel.getValueAt(it, 0)?.toString()?.trim().orEmpty()
            ZoneEntry(zone, label.ifBlank { zone.substringAfterLast('/').replace('_', ' ').ifBlank { "Zone" } })
        }.filter { ClockLogic.isValidZone(it.zone) }

    override fun apply() {
        stopEditing()
        val rows = readRows()
        if (rows.isEmpty()) {
            throw ConfigurationException("Please configure at least one valid IANA time zone.")
        }
        val s = WorldClockSettings.getInstance()
        s.zones = rows.toMutableList()
        s.hour12 = hour12Box.isSelected
        s.showSeconds = secondsBox.isSelected
        WorldClockWidget.refreshAllWidgets()
    }

    override fun reset() {
        stopEditing()
        val s = WorldClockSettings.getInstance()
        tableModel.rowCount = 0
        s.zones.forEach { tableModel.addRow(arrayOf(it.label, it.zone)) }
        hour12Box.isSelected = s.hour12
        secondsBox.isSelected = s.showSeconds
    }
}
