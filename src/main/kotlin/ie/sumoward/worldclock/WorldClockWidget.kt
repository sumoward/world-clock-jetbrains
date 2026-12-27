package ie.sumoward.worldclock

import com.intellij.ide.ui.LafManagerListener
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.colors.ColorKey
import com.intellij.openapi.editor.colors.EditorColorsUtil
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.CustomStatusBarWidget
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.util.messages.MessageBusConnection
import com.intellij.util.ui.UIUtil
import java.awt.Color
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.time.Instant
import java.util.concurrent.CopyOnWriteArraySet
import javax.swing.BoxLayout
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
    private var lookAndFeelConnection: MessageBusConnection? = null
    private val clockPanel by lazy {
        WorldClockPanel {
            ShowSettingsUtil.getInstance().showSettingsDialog(project, WorldClockConfigurable::class.java)
        }.also { render(it) }
    }
    private val timer = Timer(0) { refresh() }.apply {
        isRepeats = false
        isCoalesce = false
    }

    override fun ID(): String = WIDGET_ID
    override fun getComponent(): JPanel = clockPanel

    @Synchronized
    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
        activeWidgets.add(this)
        lookAndFeelConnection = ApplicationManager.getApplication().messageBus.connect().also {
            it.subscribe(LafManagerListener.TOPIC, LafManagerListener { refresh() })
        }
        scheduleNextTick()
    }

    @Synchronized
    override fun dispose() {
        timer.stop()
        lookAndFeelConnection?.disconnect()
        lookAndFeelConnection = null
        statusBar = null
        activeWidgets.remove(this)
    }

    private fun scheduleNextTick() {
        val showSeconds = WorldClockSettings.getInstance().showSeconds
        timer.initialDelay = ClockLogic.millisUntilNextTick(Instant.now(), showSeconds).toInt()
        timer.restart()
    }

    private fun refresh() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater { refresh() }
            return
        }
        val bar = synchronized(this) {
            val installedBar = statusBar ?: return
            scheduleNextTick()
            installedBar
        }
        render(clockPanel)
        bar.updateWidget(WIDGET_ID)
    }

    private fun render(panel: WorldClockPanel) {
        val s = WorldClockSettings.getInstance()
        val tooltipBackground = EditorColorsUtil.getGlobalOrDefaultColor(TOOLTIP_COLOR_KEY) ?: UIUtil.getToolTipBackground()
        panel.render(Instant.now(), s.zones, s.hour12, s.showSeconds, !JBColor.isBright(), tooltipBackground)
    }

    companion object {
        const val WIDGET_ID = "WorldClock"
        private val activeWidgets = CopyOnWriteArraySet<WorldClockWidget>()
        private val TOOLTIP_COLOR_KEY = ColorKey.createColorKey("TOOLTIP")

        internal fun tooltipHtml(instant: Instant, zones: List<ZoneEntry>,
                                 hour12: Boolean, showSeconds: Boolean, isDark: Boolean,
                                 background: Color? = null): String {
            val lines = ClockLogic.tooltipLines(instant, zones, hour12, showSeconds).mapIndexed { index, line ->
                val zone = zones[index]
                val color = RegionColors.resolveColor(zone.zone, zone.color, isDark)
                val hex = RegionColors.toHex(if (background == null) color else RegionColors.ensureContrast(color, background))
                val escaped = line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                "<span style=\"color:$hex\">$escaped</span>"
            }
            return (lines + "Click to configure (Appearance &gt; World Clock)")
                .joinToString("<br>", prefix = "<html>", postfix = "</html>")
        }

        fun refreshAllWidgets() {
            activeWidgets.forEach { it.refresh() }
        }
    }
}

internal class WorldClockPanel(onClick: () -> Unit) : JPanel() {
    private val clickListener = object : MouseAdapter() {
        override fun mouseClicked(event: MouseEvent) {
            if (SwingUtilities.isLeftMouseButton(event)) onClick()
        }
    }

    init {
        layout = BoxLayout(this, BoxLayout.X_AXIS)
        isOpaque = false
        addMouseListener(clickListener)
    }

    fun render(instant: Instant, zones: List<ZoneEntry>, hour12: Boolean, showSeconds: Boolean,
               isDark: Boolean, tooltipBackground: Color? = null) {
        val labels = ClockLogic.statusLabels(instant, zones, hour12, showSeconds)
        val tooltip = WorldClockWidget.tooltipHtml(instant, zones, hour12, showSeconds, isDark, tooltipBackground)
        val count = (zones.size * 2 - 1).coerceAtLeast(0)
        if (componentCount != count) {
            removeAll()
            repeat(count) {
                add(JBLabel().apply {
                    putClientProperty("html.disable", true)
                    addMouseListener(clickListener)
                })
            }
        }
        toolTipText = tooltip
        for (index in 0 until count) {
            val label = getComponent(index) as JBLabel
            if (index % 2 == 0) {
                val zone = zones[index / 2]
                label.text = labels[index / 2]
                label.foreground = RegionColors.resolveColor(zone.zone, zone.color, isDark)
            } else {
                label.text = "  ·  "
                label.foreground = RegionColors.separatorColor(isDark)
            }
            label.toolTipText = tooltip
        }
        revalidate()
        repaint()
    }
}
