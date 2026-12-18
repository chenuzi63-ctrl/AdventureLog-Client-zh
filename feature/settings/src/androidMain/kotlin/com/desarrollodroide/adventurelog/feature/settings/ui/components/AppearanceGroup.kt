package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsSwitchRow
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRowDivider
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRow
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsGroup

/**
 * 仅保存在本机的外观偏好设置（不与服务端账户同步）。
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
