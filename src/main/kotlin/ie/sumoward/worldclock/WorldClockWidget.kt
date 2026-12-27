package ie.sumoward.worldclock

import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.CustomStatusBarWidget
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.ui.JBColor
import com.intellij.util.ui.JBUI
import java.awt.Color
import java.awt.Cursor
import java.awt.FlowLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.time.Instant
import java.util.concurrent.CopyOnWriteArraySet
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.SwingUtilities
import javax.swing.Timer

class WorldClockWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = WorldClockWidget.WIDGET_ID
    override fun getDisplayName(): String = "World Clock"
    override fun isAvailable(project: Project): Boolean = true
    override fun createWidget(project: Project): StatusBarWidget = WorldClockWidget(project)
    override fun canBeEnabledOn(statusBar: StatusBar): Boolean = true
}

class WorldClockWidget(private val project: Project) : CustomStatusBarWidget {
    private var statusBar: StatusBar? = null
    private val clickListener = object : MouseAdapter() {
        override fun mouseClicked(e: MouseEvent) {
            ShowSettingsUtil.getInstance()
                .showSettingsDialog(project, WorldClockConfigurable::class.java)
        }
    }
    private val panel = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
        isOpaque = false
        border = JBUI.Borders.empty(0, 6)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        addMouseListener(clickListener)
    }
    private val timer = Timer(0) { refresh() }.apply {
        isRepeats = false
        isCoalesce = false
    }

    override fun ID(): String = WIDGET_ID
    override fun getComponent(): JComponent = panel

    @Synchronized
    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
        activeWidgets.add(this)
        updateView()
        scheduleNextTick()
    }

    @Synchronized
    override fun dispose() {
        timer.stop()
        statusBar = null
        activeWidgets.remove(this)
    }

    private fun scheduleNextTick() {
        val showSeconds = WorldClockSettings.getInstance().showSeconds
        timer.initialDelay = ClockLogic.millisUntilNextTick(Instant.now(), showSeconds).toInt()
        timer.restart()
    }

    private fun updateView() {
        val render = {
            val s = WorldClockSettings.getInstance()
            val now = Instant.now()
            val tip = tooltipHtml(now, s.zones, s.hour12, s.showSeconds)
            panel.removeAll()
            panel.toolTipText = tip
            val labelFont = JBUI.Fonts.smallFont()
            s.zones.forEachIndexed { idx, entry ->
                if (idx > 0) {
                    panel.add(JLabel("  ·  ").apply {
                        font = labelFont
                        foreground = JBColor.GRAY
                        toolTipText = tip
                        addMouseListener(clickListener)
                    })
                }
                val pair = ClockLogic.resolveZoneColorPair(entry)
                val fg = JBColor(Color.decode(pair.light), Color.decode(pair.dark))
                val text = "${entry.label} ${ClockLogic.formatTime(now, entry.zone, s.hour12, s.showSeconds)}"
                panel.add(JLabel().apply {
                    putClientProperty("html.disable", true)
                    this.text = text
                    font = labelFont
                    foreground = fg
                    toolTipText = tip
                    addMouseListener(clickListener)
                })
            }
            panel.revalidate()
            panel.repaint()
        }
        if (SwingUtilities.isEventDispatchThread()) render() else SwingUtilities.invokeLater(render)
    }

    private fun refresh() {
        val bar = synchronized(this) {
            val installedBar = statusBar ?: return
            scheduleNextTick()
            installedBar
        }
        updateView()
        bar.updateWidget(WIDGET_ID)
    }

    companion object {
        const val WIDGET_ID = "WorldClock"
        private val activeWidgets = CopyOnWriteArraySet<WorldClockWidget>()

        internal fun tooltipHtml(instant: Instant, zones: List<ZoneEntry>,
                                 hour12: Boolean, showSeconds: Boolean): String =
            (ClockLogic.tooltipLines(instant, zones, hour12, showSeconds) +
                "Click to configure (Appearance > World Clock)")
                .joinToString("<br>", prefix = "<html>", postfix = "</html>") { line ->
                    line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                }

        fun refreshAllWidgets() {
            activeWidgets.forEach { it.refresh() }
        }
    }
}
