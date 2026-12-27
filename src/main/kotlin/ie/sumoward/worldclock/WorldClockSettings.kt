package ie.sumoward.worldclock

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

@Service(Service.Level.APP)
@State(name = "WorldClockSettings", storages = [Storage("world-clock.xml")])
class WorldClockSettings : PersistentStateComponent<WorldClockSettings> {
    var zones: MutableList<ZoneEntry> =
        ClockLogic.DEFAULT_ZONES.map { it.copy() }.toMutableList()
    var hour12: Boolean = false
    var showSeconds: Boolean = false
    /** auto = follow IDE theme; light/dark explicit. */
    var theme: String = "auto"

    override fun getState(): WorldClockSettings = this
    override fun loadState(state: WorldClockSettings) {
        XmlSerializerUtil.copyBean(state, this)
        zones = zones.filter { ClockLogic.isValidZone(it.zone) }
            .map { it.copy(color = if (RegionColors.isValidOverride(it.color)) it.color.uppercase() else "") }
            .toMutableList()
        if (zones.isEmpty()) zones = ClockLogic.DEFAULT_ZONES.map { it.copy() }.toMutableList()
    }
    companion object {
        fun getInstance(): WorldClockSettings =
            ApplicationManager.getApplication().getService(WorldClockSettings::class.java)
    }
}
