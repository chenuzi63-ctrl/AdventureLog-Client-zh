package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.feature.ui.map.GoogleMapsStatus
import com.desarrollodroide.adventurelog.feature.ui.map.MapEngine
import com.desarrollodroide.adventurelog.feature.ui.map.MapEngineChoice
import com.desarrollodroide.adventurelog.feature.ui.map.MapRenderer
import com.desarrollodroide.adventurelog.feature.ui.map.rememberMapEngineChoice
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsSwitchRow
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRowDivider
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRow
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsGroup

/**
 * The settings on this screen the server knows nothing about. They stay on the phone, and the
 * caption says so - otherwise it is not obvious why changing the theme here leaves the web alone.
 * The map engine is one of them: which engines can draw depends on the phone, not the account.
 */
@Composable
fun AppearanceGroup(
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    dynamicColors: Boolean,
    onDynamicColorsChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var themeSheetOpen by remember { mutableStateOf(false) }
    var engineSheetOpen by remember { mutableStateOf(false) }
    val mapEngine = rememberMapEngineChoice()
    // The fdroid build has no Google Maps, so there is nothing to choose.
    val canChooseEngine = mapEngine.googleStatus != GoogleMapsStatus.NOT_INSTALLED

    SettingsGroup(
        segmented = true,
        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
        title = "外观",
        modifier = modifier,
        caption = "仅保存在本机。"
    ) {
        SettingsRow(
            title = "主题",
            icon = when (themeMode) {
                ThemeMode.DARK -> Icons.Outlined.DarkMode
                ThemeMode.LIGHT -> Icons.Outlined.LightMode
                ThemeMode.AUTO -> Icons.Outlined.Brightness4
            },
            supporting = themeLabel(themeMode),
            onClick = { themeSheetOpen = true }
        )
        SettingsRowDivider()
        SettingsSwitchRow(
            title = "动态取色",
            icon = Icons.Outlined.FormatColorFill,
            supporting = "根据手机壁纸自动取色",
            checked = dynamicColors,
            onCheckedChange = onDynamicColorsChanged
        )
        if (canChooseEngine) {
            SettingsRowDivider()
            SettingsRow(
                title = "地图引擎",
                icon = Icons.Outlined.Map,
                supporting = engineLabel(mapEngine),
                onClick = { engineSheetOpen = true }
            )
        }
    }

    if (engineSheetOpen) {
        val googleReady = mapEngine.googleStatus == GoogleMapsStatus.AVAILABLE
        SettingsChoiceSheet(
            title = "地图引擎",
            note = "选择应用内渲染地图的引擎。",
            selected = mapEngine.preference.name,
            entries = listOf(
                ChoiceEntry(
                    value = MapEngine.AUTO.name,
                    label = "自动",
                    supporting = "优先使用 Google Maps，不可用时自动切至 MapLibre",
                    icon = Icons.Outlined.PhoneAndroid
                ),
                ChoiceEntry(
                    value = MapEngine.GOOGLE.name,
                    label = "Google Maps",
                    supporting = if (googleReady) "Google 地图与卫星影像"
                    else "需要 Google Play 服务（当前设备未安装）",
                    icon = Icons.Outlined.Map,
                    enabled = googleReady
                ),
                ChoiceEntry(
                    value = MapEngine.MAPLIBRE.name,
                    label = "MapLibre",
                    supporting = "开源地图引擎，按账号配置的地图样式渲染",
                    icon = Icons.Outlined.Layers
                )
            ),
            onSelect = { value ->
                engineSheetOpen = false
                mapEngine.set(MapEngine.valueOf(value))
            },
            onDismiss = { engineSheetOpen = false }
        )
    }

    if (themeSheetOpen) {
        SettingsChoiceSheet(
            title = "主题",
            selected = themeMode.name,
            entries = listOf(
                ChoiceEntry(
                    value = ThemeMode.AUTO.name,
                    label = "跟随系统",
                    supporting = "自动跟随手机系统的深浅色模式",
                    icon = Icons.Outlined.PhoneAndroid
                ),
                ChoiceEntry(
                    value = ThemeMode.LIGHT.name,
                    label = "浅色",
                    icon = Icons.Outlined.LightMode
                ),
                ChoiceEntry(
                    value = ThemeMode.DARK.name,
                    label = "深色",
                    icon = Icons.Outlined.DarkMode
                )
            ),
            onSelect = { value ->
                themeSheetOpen = false
                onThemeModeChanged(ThemeMode.valueOf(value))
            },
            onDismiss = { themeSheetOpen = false }
        )
    }
}

private fun themeLabel(mode: ThemeMode) = when (mode) {
    ThemeMode.AUTO -> "跟随系统"
    ThemeMode.LIGHT -> "浅色"
    ThemeMode.DARK -> "深色"
}

private fun engineLabel(choice: MapEngineChoice): String {
    val drawnBy = if (choice.renderer == MapRenderer.GOOGLE) "Google Maps" else "MapLibre"
    return when (choice.preference) {
        MapEngine.AUTO -> "自动 - $drawnBy"
        MapEngine.GOOGLE -> if (choice.renderer == MapRenderer.GOOGLE) "Google Maps" else "Google Maps 不可用 - 已切换至 MapLibre"
        MapEngine.MAPLIBRE -> "MapLibre"
    }
}
