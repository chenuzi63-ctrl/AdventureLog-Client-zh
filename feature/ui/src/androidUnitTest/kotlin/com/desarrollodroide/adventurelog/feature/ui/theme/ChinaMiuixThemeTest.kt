package com.desarrollodroide.adventurelog.feature.ui.theme

import androidx.compose.ui.graphics.Color
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChinaMiuixThemeTest {

    @Test
    fun defaultSeedColorMatchesMiuixBrandBlue() {
        assertEquals(Color(0xFF3482FF), ChinaMiuixDefaultKeyColor)
    }

    @Test
    fun themeModeMapsToExpectedMiuixColorSchemeModes() {
        assertEquals(ColorSchemeMode.Light, ThemeMode.LIGHT.toMiuixColorSchemeMode(useDynamicColors = false))
        assertEquals(ColorSchemeMode.Dark, ThemeMode.DARK.toMiuixColorSchemeMode(useDynamicColors = false))
        assertEquals(ColorSchemeMode.System, ThemeMode.AUTO.toMiuixColorSchemeMode(useDynamicColors = false))

        assertEquals(ColorSchemeMode.MonetLight, ThemeMode.LIGHT.toMiuixColorSchemeMode(useDynamicColors = true))
        assertEquals(ColorSchemeMode.MonetDark, ThemeMode.DARK.toMiuixColorSchemeMode(useDynamicColors = true))
        assertEquals(ColorSchemeMode.MonetSystem, ThemeMode.AUTO.toMiuixColorSchemeMode(useDynamicColors = true))
    }

    @Test
    fun createChinaThemeControllerPreservesModeAndKeyColor() {
        val light = createChinaThemeController(ColorSchemeMode.Light)
        assertEquals(ColorSchemeMode.Light, light.colorSchemeMode)
        assertEquals(ChinaMiuixDefaultKeyColor, light.keyColor)

        val dark = createChinaThemeController(ColorSchemeMode.Dark)
        assertEquals(ColorSchemeMode.Dark, dark.colorSchemeMode)

        val system = createChinaThemeController(ColorSchemeMode.System)
        assertEquals(ColorSchemeMode.System, system.colorSchemeMode)

        val monetDefault = createChinaThemeController(ColorSchemeMode.MonetSystem)
        assertEquals(ColorSchemeMode.MonetSystem, monetDefault.colorSchemeMode)
        assertEquals(ChinaMiuixDefaultKeyColor, monetDefault.keyColor)

        val monetPlatform = createChinaThemeController(ColorSchemeMode.MonetSystem, keyColor = null)
        assertEquals(ColorSchemeMode.MonetSystem, monetPlatform.colorSchemeMode)
        assertNull(monetPlatform.keyColor)
    }
}
