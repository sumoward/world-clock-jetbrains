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

    private val nationalPalettes = mapOf(
        "AE" to Palette(0x8E244D, 0xF099B5),
        "AR" to Palette(0x12627A, 0x80CFE5),
        "AU" to Palette(0x714A00, 0xEFCB57),
        "BR" to Palette(0x286129, 0x94DA83),
        "CA" to Palette(0xA12435, 0xFF8991),
        "CN" to Palette(0xAB231F, 0xFF9382),
        "DE" to Palette(0x7A5900, 0xFFD36A),
        "ES" to Palette(0x8F351A, 0xFF9D79),
        "FR" to Palette(0x235597, 0x81BBFF),
        "GB" to Palette(0x9C1942, 0xFF86AF),
        "IE" to Palette(0x087040, 0x61D996),
        "IN" to Palette(0x995000, 0xFFB353),
        "IT" to Palette(0x216452, 0x86D1B5),
        "JP" to Palette(0x9D202B, 0xFF909B),
        "KR" to Palette(0x271F80, 0xA9ABFF),
        "MX" to Palette(0x276C32, 0xA1D881),
        "NL" to Palette(0x9A4700, 0xFFA66A),
        "NZ" to Palette(0x007080, 0x8CE1E3),
        "SG" to Palette(0xA0213D, 0xFF9DA8),
        "US" to Palette(0x20478F, 0x91BAFF),
        "ZA" to Palette(0x21653A, 0x8ED59E),
    )

    private val countriesByZone = checkNotNull(RegionColors::class.java.getResourceAsStream("/national-time-zones.txt"))
        .bufferedReader().useLines { lines ->
            buildMap {
                lines.filterNot { it.isBlank() || it.startsWith('#') }.forEach { line ->
                    val entries = line.split(' ')
                    val country = entries.first()
                    entries.drop(1).forEach { zone -> put(zone, country) }
                }
            }
        }

    fun isValidOverride(value: String): Boolean = value.isEmpty() || hexPattern.matches(value)

    fun resolveColor(zoneId: String, customHex: String, isDark: Boolean): Color {
        if (customHex.isEmpty() || !isValidOverride(customHex)) {
            val country = countriesByZone[zoneId]
            return (nationalPalettes[country] ?: fallback).color(isDark)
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
