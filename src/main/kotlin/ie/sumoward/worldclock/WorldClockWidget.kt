package ie.sumoward.worldclock

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.util.Consumer
import java.awt.event.MouseEvent
import java.time.Instant
import javax.swing.Timer

class WorldClockWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = "WorldClock"
    override fun getDisplayName(): String = "World Clock"
    override fun isAvailable(project: Project): Boolean = true
    override fun createWidget(project: Project): StatusBarWidget = WorldClockWidget()
    override fun disposeWidget(widget: StatusBarWidget) = widget.dispose()
    override fun canBeEnabledOn(statusBar: StatusBar): Boolean = true
}

class WorldClockWidget : StatusBarWidget, StatusBarWidget.TextPresentation {
    private var statusBar: StatusBar? = null
    private val timer = Timer(1000) { statusBar?.updateWidget(ID) }

    override fun ID(): String = "WorldClock"
    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this
    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar; timer.start()
    }
    override fun dispose() { timer.stop(); statusBar = null }

    override fun getText(): String {
        val s = WorldClockSettings.getInstance()
        return ClockLogic.statusLine(Instant.now(), s.zones, s.hour12, s.showSeconds)
    }
    override fun getTooltipText(): String {
        val s = WorldClockSettings.getInstance()
        return ClockLogic.tooltip(Instant.now(), s.zones, s.hour12, s.showSeconds) +
            "\nSettings: Appearance > World Clock"
    }
    override fun getAlignment(): Float = 0.5f
    override fun getClickConsumer(): Consumer<MouseEvent>? = null
}
