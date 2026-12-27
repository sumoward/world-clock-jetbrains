package ie.sumoward.worldclock

import java.awt.Color
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RegionColorsTest {
    @Test fun usesNationalDefaultsAndAliases() {
        val expected = mapOf(
            "Asia/Kolkata" to "#995000", "Europe/Dublin" to "#087040", "America/New_York" to "#20478F",
            "America/Toronto" to "#A12435", "Europe/London" to "#9C1942", "Europe/Paris" to "#235597",
            "Europe/Berlin" to "#7A5900", "Asia/Tokyo" to "#9D202B", "Asia/Singapore" to "#A0213D",
            "Australia/Sydney" to "#714A00", "Europe/Amsterdam" to "#9A4700", "Asia/Shanghai" to "#AB231F",
            "America/Sao_Paulo" to "#286129", "Asia/Seoul" to "#271F80",
        )
        expected.forEach { (zone, color) ->
            assertEquals(color, RegionColors.toHex(RegionColors.resolveColor(zone, "", false)), zone)
            assertNotEquals(color, RegionColors.toHex(RegionColors.resolveColor(zone, "", true)), zone)
        }
        for (dark in listOf(false, true)) {
            assertEquals(RegionColors.resolveColor("America/New_York", "", dark), RegionColors.resolveColor("US/Eastern", "", dark))
            assertEquals(RegionColors.resolveColor("America/Toronto", "", dark), RegionColors.resolveColor("America/Vancouver", "", dark))
        }
    }

    @Test fun secondaryZonesUseThePaletteOfTheirCountry() {
        val examples = mapOf(
            "America/Monterrey" to "America/Mexico_City",
            "America/Ciudad_Juarez" to "America/Mexico_City",
            "Mexico/BajaSur" to "America/Mexico_City",
            "America/Cambridge_Bay" to "America/Toronto",
            "America/Coral_Harbour" to "America/Toronto",
            "America/Menominee" to "America/New_York",
            "US/Michigan" to "America/New_York",
            "Antarctica/Macquarie" to "Australia/Sydney",
            "Australia/LHI" to "Australia/Sydney",
            "America/Argentina/Mendoza" to "America/Argentina/Buenos_Aires",
            "America/Rosario" to "America/Argentina/Buenos_Aires",
            "America/Porto_Acre" to "America/Sao_Paulo",
            "Europe/Busingen" to "Europe/Berlin",
        )
        for (dark in listOf(false, true)) {
            for ((zone, reference) in examples) {
                val expected = RegionColors.resolveColor(reference, "", dark)
                assertNotEquals(RegionColors.resolveColor("UTC", "", dark), expected, reference)
                assertEquals(expected, RegionColors.resolveColor(zone, "", dark), zone)
            }
        }
    }

    @Test fun nonNationalAndUnknownZonesUseFTFallback() {
        for (zone in listOf("UTC", "Etc/GMT+3", "EST5EDT", "Antarctica/South_Pole", "Mars/Olympus", "")) {
            assertEquals(Color(0x990F3D), RegionColors.resolveColor(zone, "", false))
            assertEquals(Color(0x66D3DC), RegionColors.resolveColor(zone, "", true))
        }
        assertEquals(RegionColors.resolveColor("Europe/Dublin", "", false), RegionColors.resolveColor("Europe/Dublin", "red", false))
        assertTrue(RegionColors.isValidOverride(""))
        assertTrue(RegionColors.isValidOverride("#aBC123"))
        assertFalse(RegionColors.isValidOverride("#aabbc"))
        assertFalse(RegionColors.isValidOverride("#aabbcc00"))
    }

    @Test fun sharingTimeZoneRulesDoesNotAssignAnotherCountrysPalette() {
        for (dark in listOf(false, true)) {
            val fallback = RegionColors.resolveColor("UTC", "", dark)
            for (zone in listOf("Europe/Jersey", "Africa/Maseru", "Asia/Kuwait", "Atlantic/Jan_Mayen")) {
                assertEquals(fallback, RegionColors.resolveColor(zone, "", dark), zone)
            }
        }
    }

    @Test fun allDefaultsAndExampleOverridesMeetWcagContrastInEachTheme() {
        val overrides = listOf("", "#000000", "#FFFFFF", "#2B2D30", "#F2F2F2", "#FF0000", "#0000FF", "#88FF88", "#777777", "#884433")
        for ((dark, background) in listOf(false to Color(0xF2F2F2), true to Color(0x2B2D30))) {
            for (zone in ClockLogic.ALL_ZONES) {
                assertTrue(contrast(RegionColors.resolveColor(zone, "", dark), background) >= 4.5, zone)
            }
            for (custom in overrides) {
                assertTrue(contrast(RegionColors.resolveColor("Europe/Dublin", custom, dark), background) >= 4.5, "$custom, dark=$dark")
            }
        }
    }

    @Test fun preservesReadableOverridesAndAdjustsHslLightnessWithoutChangingHue() {
        assertEquals(Color(0x112233), RegionColors.resolveColor("Asia/Kolkata", "#112233", false))
        assertEquals(Color(0xAACCFF), RegionColors.resolveColor("Europe/Dublin", "#aaccff", true))
        val darkened = RegionColors.resolveColor("Asia/Kolkata", "#FF0000", false)
        assertTrue(darkened.red < 255)
        assertEquals(0, darkened.green)
        assertEquals(0, darkened.blue)
        val lightened = RegionColors.resolveColor("Asia/Kolkata", "#0000FF", true)
        assertEquals(255, lightened.blue)
        assertTrue(lightened.red > 0)
        assertEquals(lightened.red, lightened.green)
    }

    private fun contrast(color: Color, background: Color): Double {
        fun luminance(color: Color): Double {
            fun linear(channel: Int): Double {
                val value = channel / 255.0
                return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
        }
        val fg = luminance(color) + 0.05
        val bg = luminance(background) + 0.05
        return maxOf(fg, bg) / minOf(fg, bg)
    }
}
