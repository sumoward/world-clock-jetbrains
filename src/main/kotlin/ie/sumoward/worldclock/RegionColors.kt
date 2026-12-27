package ie.sumoward.worldclock

import java.awt.Color
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

internal object RegionColors {
    private data class Palette(val light: Color, val dark: Color) {
        constructor(light: Int, dark: Int) : this(Color(light), Color(dark))
        fun color(isDark: Boolean): Color = if (isDark) dark else light
    }

    private val fallback = Palette(0x990F3D, 0x66D3DC)
    private val separator = Palette(0x786C66, 0xADA09A)
    private val lightBackground = Color(0xF2F2F2)
    private val darkBackground = Color(0x2B2D30)
    private val hexPattern = Regex("#[0-9a-fA-F]{6}")
    private const val MIN_CONTRAST = 4.5

    private val palettes = buildMap {
        fun add(light: Int, dark: Int, vararg ids: String) {
            val palette = Palette(light, dark)
            ids.forEach { put(it, palette) }
        }
        add(0x995000, 0xFFB353, "Asia/Kolkata", "Asia/Calcutta")
        add(0x087040, 0x61D996, "Europe/Dublin", "Eire")
        add(0x20478F, 0x91BAFF,
            "America/New_York", "America/Detroit", "America/Chicago", "America/Denver",
            "America/Phoenix", "America/Los_Angeles", "America/Anchorage", "America/Juneau",
            "America/Boise", "America/Adak", "America/Metlakatla", "America/Nome",
            "America/Sitka", "America/Yakutat", "Pacific/Honolulu",
            "America/Indiana/Indianapolis", "America/Indiana/Knox", "America/Indiana/Marengo",
            "America/Indiana/Petersburg", "America/Indiana/Tell_City", "America/Indiana/Vevay",
            "America/Indiana/Vincennes", "America/Indiana/Winamac", "America/Kentucky/Louisville",
            "America/Kentucky/Monticello", "America/North_Dakota/Beulah",
            "America/North_Dakota/Center", "America/North_Dakota/New_Salem",
            "America/Indianapolis", "America/Louisville", "US/Eastern", "US/Central",
            "US/Mountain", "US/Pacific", "US/Arizona", "US/Alaska", "US/Hawaii")
        add(0xA12435, 0xFF8991,
            "America/Toronto", "America/Montreal", "America/Vancouver", "America/Edmonton",
            "America/Winnipeg", "America/Halifax", "America/St_Johns", "America/Regina",
            "America/Moncton", "America/Whitehorse", "America/Iqaluit", "America/Dawson",
            "America/Dawson_Creek", "America/Fort_Nelson", "America/Glace_Bay", "America/Goose_Bay",
            "America/Inuvik", "America/Rankin_Inlet", "America/Resolute", "America/Swift_Current",
            "America/Thunder_Bay", "America/Yellowknife", "America/Nipigon", "America/Pangnirtung",
            "America/Rainy_River", "America/Atikokan", "America/Creston", "America/Blanc-Sablon",
            "Canada/Atlantic", "Canada/Central", "Canada/Eastern", "Canada/Mountain",
            "Canada/Newfoundland", "Canada/Pacific", "Canada/Saskatchewan", "Canada/Yukon")
        add(0x9C1942, 0xFF86AF, "Europe/London", "Europe/Belfast", "GB", "GB-Eire")
        add(0x235597, 0x81BBFF, "Europe/Paris")
        add(0x7A5900, 0xFFD36A, "Europe/Berlin", "Europe/Busingen")
        add(0x9D202B, 0xFF909B, "Asia/Tokyo", "Japan")
        add(0xA0213D, 0xFF9DA8, "Asia/Singapore", "Singapore")
        add(0x714A00, 0xEFCB57,
            "Australia/Sydney", "Australia/Melbourne", "Australia/Brisbane", "Australia/Perth",
            "Australia/Adelaide", "Australia/Darwin", "Australia/Hobart", "Australia/Lord_Howe",
            "Australia/Broken_Hill", "Australia/Eucla", "Australia/Lindeman", "Australia/ACT",
            "Australia/Canberra", "Australia/NSW", "Australia/North", "Australia/Queensland",
            "Australia/South", "Australia/Tasmania", "Australia/Victoria", "Australia/West")
        add(0x9A4700, 0xFFA66A, "Europe/Amsterdam")
        add(0xAB231F, 0xFF9382, "Asia/Shanghai", "Asia/Urumqi", "Asia/Chongqing",
            "Asia/Chungking", "Asia/Harbin", "Asia/Kashgar", "PRC")
        add(0x286129, 0x94DA83,
            "America/Sao_Paulo", "America/Rio_Branco", "America/Manaus", "America/Bahia",
            "America/Belem", "America/Boa_Vista", "America/Campo_Grande", "America/Cuiaba",
            "America/Eirunepe", "America/Fortaleza", "America/Maceio", "America/Noronha",
            "America/Porto_Velho", "America/Recife", "America/Santarem", "America/Araguaina",
            "Brazil/Acre", "Brazil/DeNoronha", "Brazil/East", "Brazil/West")
        add(0x271F80, 0xA9ABFF, "Asia/Seoul", "ROK")
        add(0x8F351A, 0xFF9D79, "Europe/Madrid", "Africa/Ceuta", "Atlantic/Canary")
        add(0x216452, 0x86D1B5, "Europe/Rome")
        add(0x007080, 0x8CE1E3, "Pacific/Auckland", "Pacific/Chatham", "NZ", "NZ-CHAT")
        add(0x276C32, 0xA1D881, "America/Mexico_City", "America/Cancun", "America/Tijuana")
        add(0x12627A, 0x80CFE5, "America/Argentina/Buenos_Aires", "America/Buenos_Aires")
        add(0x8E244D, 0xF099B5, "Asia/Dubai")
        add(0x21653A, 0x8ED59E, "Africa/Johannesburg")
    }

    fun isValidOverride(value: String): Boolean = value.isEmpty() || hexPattern.matches(value)

    fun resolveColor(zoneId: String, customHex: String, isDark: Boolean): Color {
        if (customHex.isEmpty() || !isValidOverride(customHex)) {
            return (palettes[zoneId] ?: fallback).color(isDark)
        }
        val custom = Color.decode(customHex)
        val background = if (isDark) darkBackground else lightBackground
        return ensureContrast(custom, background)
    }

    fun ensureContrast(color: Color, background: Color): Color {
        if (contrast(color, background) >= MIN_CONTRAST) return color

        val channels = listOf(color.red, color.green, color.blue)
        val originalLightness = (channels.min() + channels.max()) / 510.0
        val lighten = contrast(Color.WHITE, background) > contrast(Color.BLACK, background)
        var failing = originalLightness
        var passing = if (lighten) 1.0 else 0.0
        var result = if (lighten) Color.WHITE else Color.BLACK
        repeat(16) {
            val lightness = (failing + passing) / 2
            val adjusted = channels.map { channel ->
                // With HSL hue and saturation held fixed, RGB is linear on each side of L = 0.5.
                val midpoint = when {
                    originalLightness == 0.0 || originalLightness == 1.0 -> 127.5
                    originalLightness <= 0.5 -> channel * 0.5 / originalLightness
                    else -> 255 - (255 - channel) * 0.5 / (1 - originalLightness)
                }
                val value = if (lightness <= 0.5) midpoint * 2 * lightness
                    else 255 - (255 - midpoint) * 2 * (1 - lightness)
                value.roundToInt().coerceIn(0, 255)
            }
            val candidate = Color(adjusted[0], adjusted[1], adjusted[2])
            if (contrast(candidate, background) >= MIN_CONTRAST) {
                passing = lightness
                result = candidate
            } else {
                failing = lightness
            }
        }
        return result
    }

    fun separatorColor(isDark: Boolean): Color = separator.color(isDark)

    fun toHex(color: Color): String = String.format(Locale.ROOT, "#%06X", color.rgb and 0xFFFFFF)

    private fun contrast(first: Color, second: Color): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun luminance(color: Color): Double {
        fun linear(channel: Int): Double {
            val srgb = channel / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }
}
