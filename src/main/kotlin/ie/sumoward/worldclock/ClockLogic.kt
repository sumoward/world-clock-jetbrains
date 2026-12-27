package ie.sumoward.worldclock

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class ZoneEntry(
    var zone: String = "Europe/Dublin",
    var label: String = "Dublin",
    var color: String = "",
)

data class ColorPair(val light: String, val dark: String)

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

    private val PALETTE: Map<String, ColorPair> = mapOf(
        "india"       to ColorPair("#B34700", "#FF9933"),
        "ireland"     to ColorPair("#0C7038", "#4ADE80"),
        "usa"         to ColorPair("#1D4ED8", "#60A5FA"),
        "canada"      to ColorPair("#C8102E", "#F87171"),
        "uk"          to ColorPair("#1E3A8A", "#7AA2F7"),
        "france"      to ColorPair("#0055A4", "#66A3FF"),
        "germany"     to ColorPair("#854D0E", "#FACC15"),
        "italy"       to ColorPair("#006B4E", "#34D399"),
        "spain"       to ColorPair("#B91C1C", "#FB7185"),
        "netherlands" to ColorPair("#B53D00", "#FB923C"),
        "sweden"      to ColorPair("#005B99", "#FDE047"),
        "switzerland" to ColorPair("#B91C1C", "#FCA5A5"),
        "poland"      to ColorPair("#BE123C", "#FDA4AF"),
        "portugal"    to ColorPair("#166534", "#4ADE80"),
        "greece"      to ColorPair("#0369A1", "#38BDF8"),
        "ukraine"     to ColorPair("#0057B7", "#FFD700"),
        "singapore"   to ColorPair("#BE123C", "#FB7185"),
        "japan"       to ColorPair("#BC002D", "#FF6B81"),
        "korea"       to ColorPair("#1D4ED8", "#60A5FA"),
        "china"       to ColorPair("#B91C1C", "#F87171"),
        "taiwan"      to ColorPair("#1E40AF", "#93C5FD"),
        "uae"         to ColorPair("#046C4E", "#34D399"),
        "israel"      to ColorPair("#0369A1", "#38BDF8"),
        "australia"   to ColorPair("#006847", "#FACC15"),
        "nz"          to ColorPair("#0F6E66", "#2DD4BF"),
        "brazil"      to ColorPair("#15703A", "#4ADE80"),
        "mexico"      to ColorPair("#006847", "#34D399"),
        "argentina"   to ColorPair("#0369A1", "#7DD3FC"),
        "southafrica" to ColorPair("#15703A", "#4ADE80"),
        "utc"         to ColorPair("#990F3D", "#E56B8C"),
    )

    private val ZONE_TO_COUNTRY: Map<String, String> = mapOf(
        "Asia/Kolkata" to "india", "Asia/Calcutta" to "india",
        "Europe/Dublin" to "ireland", "Eire" to "ireland",
        "America/New_York" to "usa", "America/Chicago" to "usa", "America/Denver" to "usa",
        "America/Los_Angeles" to "usa", "America/Phoenix" to "usa", "America/Anchorage" to "usa",
        "America/Detroit" to "usa", "Pacific/Honolulu" to "usa",
        "US/Eastern" to "usa", "US/Central" to "usa", "US/Mountain" to "usa", "US/Pacific" to "usa",
        "America/Toronto" to "canada", "America/Vancouver" to "canada", "America/Montreal" to "canada",
        "America/Halifax" to "canada", "America/Edmonton" to "canada", "America/Winnipeg" to "canada",
        "America/St_Johns" to "canada", "Canada/Eastern" to "canada", "Canada/Pacific" to "canada",
        "Europe/London" to "uk", "Europe/Belfast" to "uk", "GB" to "uk",
        "Europe/Paris" to "france",
        "Europe/Berlin" to "germany",
        "Europe/Rome" to "italy",
        "Europe/Madrid" to "spain", "Atlantic/Canary" to "spain",
        "Europe/Amsterdam" to "netherlands",
        "Europe/Stockholm" to "sweden",
        "Europe/Zurich" to "switzerland",
        "Europe/Warsaw" to "poland",
        "Europe/Lisbon" to "portugal",
        "Europe/Athens" to "greece",
        "Europe/Kyiv" to "ukraine", "Europe/Kiev" to "ukraine",
        "Asia/Singapore" to "singapore",
        "Asia/Tokyo" to "japan",
        "Asia/Seoul" to "korea",
        "Asia/Shanghai" to "china", "Asia/Hong_Kong" to "china", "Asia/Chongqing" to "china",
        "Asia/Taipei" to "taiwan",
        "Asia/Dubai" to "uae",
        "Asia/Jerusalem" to "israel",
        "Pacific/Auckland" to "nz",
        "America/Sao_Paulo" to "brazil", "America/Fortaleza" to "brazil", "America/Recife" to "brazil",
        "America/Mexico_City" to "mexico", "America/Cancun" to "mexico", "America/Monterrey" to "mexico",
        "Africa/Johannesburg" to "southafrica",
        "UTC" to "utc", "Etc/UTC" to "utc", "Etc/GMT" to "utc", "GMT" to "utc",
    )

    private val FALLBACK_COLOURS = listOf(
        ColorPair("#990F3D", "#E56B8C"),
        ColorPair("#0D6E77", "#4DB6C0"),
        ColorPair("#1D4ED8", "#60A5FA"),
        ColorPair("#0C7038", "#4ADE80"),
        ColorPair("#B34700", "#FF9933"),
        ColorPair("#6D28D9", "#C084FC"),
        ColorPair("#A1420A", "#FBBF24"),
        ColorPair("#BE123C", "#FB7185"),
    )

    private val HEX6_REGEX = Regex("^#[0-9a-fA-F]{6}$")
    private val HEX3_REGEX = Regex("^#[0-9a-fA-F]{3}$")

    private val FMT_24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    private val FMT_24_SEC = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ENGLISH)
    private val FMT_12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val FMT_12_SEC = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH)
    private val FMT_DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

    fun allNationalColourPairs(): List<ColorPair> = PALETTE.values.toList() + FALLBACK_COLOURS

    fun normalizeHexColor(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (HEX6_REGEX.matches(trimmed)) return trimmed.uppercase(Locale.ENGLISH)
        if (HEX3_REGEX.matches(trimmed)) {
            val r = trimmed[1]
            val g = trimmed[2]
            val b = trimmed[3]
            return "#$r$r$g$g$b$b".uppercase(Locale.ENGLISH)
        }
        return ""
    }

    private fun hexToRgb(hex: String): Triple<Int, Int, Int> {
        val n = hex.substring(1).toInt(16)
        return Triple((n shr 16) and 255, (n shr 8) and 255, n and 255)
    }

    private fun rgbToHex(r: Double, g: Double, b: Double): String {
        fun clamp(v: Double) = min(255, max(0, v.roundToInt()))
        return String.format(Locale.ENGLISH, "#%02X%02X%02X", clamp(r), clamp(g), clamp(b))
    }

    private fun relativeLuminance(hex: String): Double {
        val (r, g, b) = hexToRgb(hex)
        fun linear(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
    }

    fun contrastRatio(hexA: String, hexB: String): Double {
        val a = relativeLuminance(hexA)
        val b = relativeLuminance(hexB)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    fun adaptColorForTheme(hex: String, isDark: Boolean): String {
        val norm = normalizeHexColor(hex)
        if (norm.isEmpty()) return if (isDark) "#F2E8DD" else "#33302E"
        val bg = if (isDark) "#1E1F22" else "#FFF1E5"
        if (contrastRatio(norm, bg) >= 4.5) return norm
        val (r, g, b) = hexToRgb(norm)
        val (tr, tg, tb) = if (isDark) Triple(255, 255, 255) else Triple(26, 24, 23)
        for (step in 1..20) {
            val t = step / 20.0
            val candidate = rgbToHex(r + (tr - r) * t, g + (tg - g) * t, b + (tb - b) * t)
            if (contrastRatio(candidate, bg) >= 4.5) return candidate
        }
        return if (isDark) "#FFFFFF" else "#1A1817"
    }

    fun defaultZoneColorPair(zone: String): ColorPair {
        ZONE_TO_COUNTRY[zone]?.let { return PALETTE.getValue(it) }
        if (zone.startsWith("Australia/")) return PALETTE.getValue("australia")
        if (zone.startsWith("America/Argentina/")) return PALETTE.getValue("argentina")
        if (zone.startsWith("America/Indiana/") || zone.startsWith("America/Kentucky/")) {
            return PALETTE.getValue("usa")
        }
        var hash = 0L
        for (ch in zone) hash = (hash * 31 + ch.code) and 0xFFFFFFFFL
        return FALLBACK_COLOURS[(hash % FALLBACK_COLOURS.size).toInt()]
    }

    fun resolveZoneColorPair(entry: ZoneEntry): ColorPair {
        val custom = normalizeHexColor(entry.color)
        if (custom.isNotEmpty()) {
            return ColorPair(
                light = adaptColorForTheme(custom, isDark = false),
                dark = adaptColorForTheme(custom, isDark = true),
            )
        }
        return defaultZoneColorPair(entry.zone)
    }

    fun resolveZoneColor(entry: ZoneEntry, isDark: Boolean): String {
        val pair = resolveZoneColorPair(entry)
        return if (isDark) pair.dark else pair.light
    }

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

    fun statusLine(instant: Instant, zones: List<ZoneEntry>,
                   hour12: Boolean, showSeconds: Boolean): String =
        zones.joinToString("  ·  ") {
            "${it.label} ${formatTime(instant, it.zone, hour12, showSeconds)}"
        }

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
