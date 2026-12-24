package br.com.mo2log.mobile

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
    fun lowContrastPaletteIsRejected() {
        val palette = Mo2Palettes.Light
        assertFalse(Mo2Palettes.isReadable(palette.copy(primary = palette.background)))
    }
}
