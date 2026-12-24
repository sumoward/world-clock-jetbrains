package ie.sumoward.worldclock

import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.openapi.wm.WindowManager
import com.intellij.util.Consumer
import java.awt.event.MouseEvent
import java.time.Instant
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
    private val timer = Timer(1000) {
        updateTimerDelay()
        statusBar?.updateWidget(WIDGET_ID)
    }

    override fun ID(): String = WIDGET_ID
    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this

    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
        updateTimerDelay()
        timer.start()
    }

    override fun dispose() {
        timer.stop()
        statusBar = null
    }

    private fun updateTimerDelay() {
        val desired = if (WorldClockSettings.getInstance().showSeconds) 1000 else 15000
        if (timer.delay != desired) {
            timer.delay = desired
            timer.initialDelay = desired
        }
    }

    override fun getText(): String {
        val s = WorldClockSettings.getInstance()
        return ClockLogic.statusLine(Instant.now(), s.zones, s.hour12, s.showSeconds)
    }

    override fun getTooltipText(): String {
        val s = WorldClockSettings.getInstance()
        return ClockLogic.tooltip(Instant.now(), s.zones, s.hour12, s.showSeconds) +
            "\nClick to configure (Appearance > World Clock)"
    }

    override fun getAlignment(): Float = 0.5f

    override fun getClickConsumer(): Consumer<MouseEvent> = Consumer {
        ShowSettingsUtil.getInstance()
            .showSettingsDialog(project, WorldClockConfigurable::class.java)
    }

    companion object {
        const val WIDGET_ID = "WorldClock"

        fun refreshAllWidgets() {
            for (proj in ProjectManager.getInstance().openProjects) {
                if (!proj.isDisposed) {
                    WindowManager.getInstance().getStatusBar(proj)?.updateWidget(WIDGET_ID)
                }
            }
        }
    }
}
