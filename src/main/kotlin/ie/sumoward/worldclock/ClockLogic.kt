package ie.sumoward.worldclock

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ZoneEntry(var zone: String = "Europe/Dublin", var label: String = "Dublin")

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

    fun isValidZone(zone: String): Boolean =
        runCatching { ZoneId.of(zone) }.isSuccess

    fun formatTime(instant: Instant, zone: String, hour12: Boolean, showSeconds: Boolean): String {
        val pattern = buildString {
            append(if (hour12) "hh:mm" else "HH:mm")
            if (showSeconds) append(":ss")
            if (hour12) append(" a")
        }
        return DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)
            .withZone(ZoneId.of(zone)).format(instant)
    }

    fun formatDay(instant: Instant, zone: String): String =
        DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
            .withZone(ZoneId.of(zone)).format(instant)

    fun statusLine(instant: Instant, zones: List<ZoneEntry>,
                   hour12: Boolean, showSeconds: Boolean): String =
        zones.joinToString("  ·  ") {
            "${it.label} ${formatTime(instant, it.zone, hour12, showSeconds)}"
        }

    fun tooltip(instant: Instant, zones: List<ZoneEntry>,
                hour12: Boolean, showSeconds: Boolean): String =
        zones.joinToString("\n") {
            "${it.label}: ${formatTime(instant, it.zone, hour12, showSeconds)} " +
                "(${formatDay(instant, it.zone)}, ${it.zone})"
        }
}
