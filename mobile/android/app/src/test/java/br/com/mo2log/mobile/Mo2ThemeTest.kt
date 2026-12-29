package br.com.mo2log.mobile

import br.com.mo2log.mobile.ui.Mo2Accent
import br.com.mo2log.mobile.ui.Mo2Palettes
import br.com.mo2log.mobile.ui.Mo2ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mo2ThemeTest {
    @Test
    fun existingUsersStartInDark() {
        assertEquals(Mo2ThemeMode.Dark, Mo2ThemeMode.resolve(null, hasExistingData = true))
        assertEquals(Mo2ThemeMode.System, Mo2ThemeMode.resolve(null, hasExistingData = false))
    }

    @Test
    fun savedChoiceWins() {
        assertEquals(Mo2ThemeMode.Light, Mo2ThemeMode.resolve("light", hasExistingData = true))
        assertEquals(Mo2ThemeMode.Dark, Mo2ThemeMode.resolve("valor-invalido", hasExistingData = true))
    }

    @Test
    fun systemModeFollowsAndroid() {
        assertTrue(Mo2ThemeMode.System.isDark(systemDark = true))
        assertFalse(Mo2ThemeMode.System.isDark(systemDark = false))
        assertFalse(Mo2ThemeMode.Light.isDark(systemDark = true))
        assertTrue(Mo2ThemeMode.Dark.isDark(systemDark = false))
    }

    @Test
    fun bothThemesMeetContrast() {
        assertTrue(Mo2Palettes.isReadable(Mo2Palettes.Light))
        assertTrue(Mo2Palettes.isReadable(Mo2Palettes.Dark))
    }

    @Test
    fun everyAccentMeetsContrast() {
        Mo2Accent.values().forEach { accent ->
            listOf(true, false).forEach { dark ->
                val palette = Mo2Palettes.of(accent, dark)
                assertEquals(dark, palette.isDark)
                assertTrue("$accent escuro=$dark", Mo2Palettes.isReadable(palette))
            }
        }
    }

    @Test
    fun greenStaysTheDefaultAccent() {
        assertEquals(Mo2Accent.Green, Mo2Accent.resolve(null))
        assertEquals(Mo2Accent.Green, Mo2Accent.resolve("valor-invalido"))
        assertEquals(Mo2Accent.Violet, Mo2Accent.resolve("violet"))
        assertEquals(Mo2Palettes.Dark, Mo2Palettes.of(Mo2Accent.Green, dark = true))
        assertEquals(Mo2Palettes.Light, Mo2Palettes.of(Mo2Accent.Green, dark = false))
    }

    @Test
    fun runningNeverSharesTheAccentColor() {
        Mo2Accent.values().forEach { accent ->
            listOf(true, false).forEach { dark ->
                val palette = Mo2Palettes.of(accent, dark)
                assertFalse("$accent", palette.running == palette.primary || palette.runningContainer == palette.primaryContainer)
            }
        }
    }

    @Test
    fun lowContrastPaletteIsRejected() {
        val palette = Mo2Palettes.Light
        assertFalse(Mo2Palettes.isReadable(palette.copy(primary = palette.background)))
    }
}
