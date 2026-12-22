package com.desarrollodroide.adventurelog.feature.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * Default seed color used by Miuix Monet dynamic theming for the China edition.
 */
val ChinaMiuixDefaultKeyColor: Color = Color(0xFF3482FF)

/**
 * Maps the persisted [ThemeMode] and dynamic-color toggle to Miuix [ColorSchemeMode].
 */
fun ThemeMode.toMiuixColorSchemeMode(useDynamicColors: Boolean = false): ColorSchemeMode = when (this) {
    ThemeMode.LIGHT -> if (useDynamicColors) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
    ThemeMode.DARK -> if (useDynamicColors) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
    ThemeMode.AUTO -> if (useDynamicColors) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
}

/**
 * Builds a Miuix [ThemeController] configured for [colorSchemeMode] and [keyColor].
 */
fun createChinaThemeController(
    colorSchemeMode: ColorSchemeMode = ColorSchemeMode.System,
    keyColor: Color? = ChinaMiuixDefaultKeyColor,
): ThemeController = ThemeController(
    colorSchemeMode = colorSchemeMode,
    keyColor = keyColor,
)

/**
 * Unified Miuix 0.9.4 theme entry point for China-edition UI surfaces.
 *
 * Caches [ThemeController] via [remember] keyed by [colorSchemeMode] and [keyColor], supporting
 * [ColorSchemeMode.Light], [ColorSchemeMode.Dark], [ColorSchemeMode.System], and
 * [ColorSchemeMode.MonetSystem] (defaulting [keyColor] to [ChinaMiuixDefaultKeyColor]).
 */
@Composable
fun ChinaMiuixTheme(
    colorSchemeMode: ColorSchemeMode = ColorSchemeMode.System,
    keyColor: Color? = ChinaMiuixDefaultKeyColor,
    textStyles: TextStyles = MiuixTheme.textStyles,
    content: @Composable () -> Unit,
) {
    val controller = remember(colorSchemeMode, keyColor) {
        createChinaThemeController(
            colorSchemeMode = colorSchemeMode,
            keyColor = keyColor,
        )
    }
    MiuixTheme(
        controller = controller,
        textStyles = textStyles,
        content = content,
    )
}

/**
 * Convenience overload bridging persisted [ThemeMode] and [useDynamicColors] into [ChinaMiuixTheme].
 */
@Composable
fun ChinaMiuixTheme(
    themeMode: ThemeMode,
    useDynamicColors: Boolean = false,
    keyColor: Color? = ChinaMiuixDefaultKeyColor,
    textStyles: TextStyles = MiuixTheme.textStyles,
    content: @Composable () -> Unit,
) {
    ChinaMiuixTheme(
        colorSchemeMode = themeMode.toMiuixColorSchemeMode(useDynamicColors = useDynamicColors),
        keyColor = keyColor,
        textStyles = textStyles,
        content = content,
    )
}

/**
 * 在没有安装 Miuix 主题的宿主里补一层 [ChinaMiuixTheme]（按 [dark] 取明暗），已经安装时原样透传。
 *
 * 顶层弹层宿主（[com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet] /
 * [com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog]）会被 App 根、地图浮层等
 * 没有 Miuix 主题的地方调用；Miuix 组件在没有主题时只读默认浅色值，暗色下会与页面脱节。
 */
@Composable
fun WithMiuixThemeFallback(dark: Boolean, content: @Composable () -> Unit) {
    if (MiuixTheme.colorSchemeMode != null) {
        content()
    } else {
        ChinaMiuixTheme(
            colorSchemeMode = if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
            content = content,
        )
    }
}

/**
 * 由宿主主题提供的明暗状态；未提供时 [WithMiuixThemeFallback] 自动回退到系统明暗模式。
 */
val LocalAppDarkTheme = staticCompositionLocalOf<Boolean?> { null }

/**
 * [WithMiuixThemeFallback] 的默认重载：优先读取 [LocalAppDarkTheme]，否则跟随系统明暗模式。
 */
@Composable
fun WithMiuixThemeFallback(content: @Composable () -> Unit) {
    WithMiuixThemeFallback(dark = LocalAppDarkTheme.current ?: isSystemInDarkTheme(), content = content)
}
