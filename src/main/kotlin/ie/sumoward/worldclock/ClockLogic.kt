package ie.sumoward.worldclock

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ZoneEntry(var zone: String = "Europe/Dublin", var label: String = "Dublin", var color: String = "")

object ClockLogic {
    val DEFAULT_ZONES = listOf(
        ZoneEntry("Asia/Kolkata", "Bangalore"),
        ZoneEntry("Europe/Dublin", "Dublin"),
        ZoneEntry("America/New_York", "New York"),
    )
    // America/Toronto is the offered alternative to New York.
    val ZONE_CHOICES = listOf(
        "Asia/Kolkata", "Europe/Dublin", "America/New_York", "America/Toronto",
        "Europe/London", "Europe/Paris", "Asia/Singapore", "Asia/Tokyo",
        "Australia/Sydney", "America/Los_Angeles", "America/Chicago", "UTC",
    )

    val ALL_ZONES: List<String> by lazy {
        val common = ZONE_CHOICES.toSet()
        ZONE_CHOICES + ZoneId.getAvailableZoneIds().filter { it !in common }.sorted()
    }

    private val FMT_24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val FMT_24_SEC = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ENGLISH)
    private val FMT_12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val FMT_12_SEC = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH)
    private val FMT_DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

    fun isValidZone(zone: String): Boolean =
        zone.isNotBlank() && runCatching { ZoneId.of(zone) }.isSuccess

    fun defaultLabel(zone: String): String =
        DEFAULT_ZONES.firstOrNull { it.zone == zone }?.label
            ?: zone.substringAfterLast('/').replace('_', ' ').ifBlank { "Zone" }

    fun millisUntilNextTick(now: Instant, showSeconds: Boolean): Long {
        val step = if (showSeconds) 1000L else 60_000L
        return step - Math.floorMod(now.toEpochMilli(), step)
    }

    private fun safeZone(zone: String): ZoneId =
        runCatching { ZoneId.of(zone) }.getOrElse { ZoneId.of("UTC") }

    fun formatTime(instant: Instant, zone: String, hour12: Boolean, showSeconds: Boolean): String {
        val fmt = when {
            hour12 && showSeconds -> FMT_12_SEC
            hour12 -> FMT_12
            showSeconds -> FMT_24_SEC
            else -> FMT_24
        }
        return fmt.withZone(safeZone(zone)).format(instant)
    }

    fun formatDay(instant: Instant, zone: String): String =
        FMT_DAY.withZone(safeZone(zone)).format(instant)

    internal fun statusLabels(instant: Instant, zones: List<ZoneEntry>,
                              hour12: Boolean, showSeconds: Boolean): List<String> =
        zones.map { "${it.label} ${formatTime(instant, it.zone, hour12, showSeconds)}" }

    fun statusLine(instant: Instant, zones: List<ZoneEntry>,
                   hour12: Boolean, showSeconds: Boolean): String =
        statusLabels(instant, zones, hour12, showSeconds).joinToString("  ·  ")

    fun tooltip(instant: Instant, zones: List<ZoneEntry>,
                hour12: Boolean, showSeconds: Boolean): String =
        tooltipLines(instant, zones, hour12, showSeconds).joinToString("\n")

    internal fun tooltipLines(instant: Instant, zones: List<ZoneEntry>,
                              hour12: Boolean, showSeconds: Boolean): List<String> =
        zones.map {
            "${it.label}: ${formatTime(instant, it.zone, hour12, showSeconds)} " +
                "(${formatDay(instant, it.zone)}, ${it.zone})"
        }
}
