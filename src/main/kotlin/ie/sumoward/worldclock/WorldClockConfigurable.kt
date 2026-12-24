package ie.sumoward.worldclock

import com.intellij.openapi.options.Configurable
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
 *  edit labels, 12/24h, seconds. FT styling is limited inside the IDE;
 *  the widget inherits the IDE theme (dark mode included). */
class WorldClockConfigurable : Configurable {
    private val model = DefaultTableModel(arrayOf("Label", "Time zone"), 0)
    private val table = JTable(model)
    private val hour12Box = JCheckBox("12-hour clock")
    private val secondsBox = JCheckBox("Show seconds")
    private val themeBox = ComboBox(arrayOf("auto", "light", "dark"))
    private var panel: JPanel? = null

    override fun getDisplayName(): String = "World Clock"

    override fun createComponent(): JComponent {
        table.columnModel.getColumn(1).cellEditor =
            DefaultCellEditor(ComboBox(ClockLogic.ZONE_CHOICES.toTypedArray()))
        val buttons = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(JButton("Add zone").apply { addActionListener {
                model.addRow(arrayOf("Toronto", "America/Toronto")) } })
            add(JButton("Remove").apply { addActionListener {
                val r = table.selectedRow; if (r >= 0) model.removeRow(r) } })
            add(JButton("Move up").apply { addActionListener { move(-1) } })
            add(JButton("Move down").apply { addActionListener { move(1) } })
        }
        val checks = JPanel(FlowLayout(FlowLayout.LEFT)).apply {
            add(hour12Box); add(secondsBox)
            add(javax.swing.JLabel("Theme")); add(themeBox)
        }
        panel = JPanel(BorderLayout()).apply {
            add(JScrollPane(table), BorderLayout.CENTER)
            add(JPanel(BorderLayout()).apply {
                add(buttons, BorderLayout.NORTH); add(checks, BorderLayout.SOUTH)
            }, BorderLayout.SOUTH)
        }
        reset()
        return panel!!
    }

    private fun move(delta: Int) {
        val r = table.selectedRow; val target = r + delta
        if (r < 0 || target < 0 || target >= model.rowCount) return
        model.moveRow(r, r, target); table.setRowSelectionInterval(target, target)
    }

    override fun isModified(): Boolean {
        val s = WorldClockSettings.getInstance()
        return hour12Box.isSelected != s.hour12 ||
            secondsBox.isSelected != s.showSeconds ||
            themeBox.selectedItem != s.theme ||
            readRows() != s.zones
    }

    private fun readRows(): List<ZoneEntry> =
        (0 until model.rowCount).map {
            ZoneEntry(model.getValueAt(it, 1).toString(),
                      model.getValueAt(it, 0).toString().ifBlank { "Zone" })
        }.filter { ClockLogic.isValidZone(it.zone) }

    override fun apply() {
        val s = WorldClockSettings.getInstance()
        val rows = readRows()
        if (rows.isNotEmpty()) s.zones = rows.toMutableList()
        s.hour12 = hour12Box.isSelected
        s.showSeconds = secondsBox.isSelected
        s.theme = themeBox.selectedItem.toString()
    }

    override fun reset() {
        val s = WorldClockSettings.getInstance()
        model.rowCount = 0
        s.zones.forEach { model.addRow(arrayOf(it.label, it.zone)) }
        hour12Box.isSelected = s.hour12
        secondsBox.isSelected = s.showSeconds
        themeBox.selectedItem = s.theme
    }
}
