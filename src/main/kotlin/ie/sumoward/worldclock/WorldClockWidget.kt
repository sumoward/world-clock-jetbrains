package ie.sumoward.worldclock

import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.util.Consumer
import java.awt.event.MouseEvent
import java.time.Instant
import java.util.concurrent.CopyOnWriteArraySet
import javax.swing.Timer

class WorldClockWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = WorldClockWidget.WIDGET_ID
    override fun getDisplayName(): String = "World Clock"
    override fun isAvailable(project: Project): Boolean = true
    override fun createWidget(project: Project): StatusBarWidget = WorldClockWidget(project)
    override fun canBeEnabledOn(statusBar: StatusBar): Boolean = true
}

class WorldClockWidget(private val project: Project) : StatusBarWidget, StatusBarWidget.TextPresentation {
    private var statusBar: StatusBar? = null
    private val timer = Timer(0) { refresh() }.apply {
        isRepeats = false
        isCoalesce = false
    }

    override fun ID(): String = WIDGET_ID
    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this

    @Synchronized
    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
        activeWidgets.add(this)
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

    private fun refresh() {
        val bar = synchronized(this) {
            val installedBar = statusBar ?: return
            scheduleNextTick()
            installedBar
        }
        bar.updateWidget(WIDGET_ID)
    }

    override fun getText(): String {
        val s = WorldClockSettings.getInstance()
        return ClockLogic.statusLine(Instant.now(), s.zones, s.hour12, s.showSeconds)
    }

    override fun getTooltipText(): String {
        val s = WorldClockSettings.getInstance()
        return tooltipHtml(Instant.now(), s.zones, s.hour12, s.showSeconds)
    }

    override fun getAlignment(): Float = 0.5f

    override fun getClickConsumer(): Consumer<MouseEvent> = Consumer {
        ShowSettingsUtil.getInstance()
            .showSettingsDialog(project, WorldClockConfigurable::class.java)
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
