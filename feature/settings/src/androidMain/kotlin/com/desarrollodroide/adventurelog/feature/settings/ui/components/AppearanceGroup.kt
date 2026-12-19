package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.desarrollodroide.adventurelog.core.constants.ThemeMode
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Phone
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 仅保存在本机的外观偏好设置（不与服务端账户同步）。
 */
@Composable
fun AppearanceGroup(
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    dynamicColors: Boolean,
    onDynamicColorsChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var themeSheetOpen by remember { mutableStateOf(false) }

    SettingsSection(
        title = "外观与主题",
        modifier = modifier,
        caption = "仅保存在本机。",
    ) {
        ArrowPreference(
            title = "主题模式",
            summary = themeSummary(themeMode),
            startAction = { SettingsIconBadge(icon = ChinaIcons.Theme) },
            endActions = {
                Text(
                    text = themeLabel(themeMode),
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
            holdDownState = themeSheetOpen,
            onClick = { themeSheetOpen = true },
        )
        SettingsItemDivider()
        SwitchPreference(
            checked = dynamicColors,
            onCheckedChange = onDynamicColorsChanged,
            title = "动态取色",
            summary = "根据手机壁纸自动提取莫奈主题色彩",
            startAction = { SettingsIconBadge(icon = ChinaIcons.Tune) },
        )
    }

    SettingsChoiceSheet(
        show = themeSheetOpen,
        title = "主题模式",
        selected = themeMode.name,
        entries = listOf(
            ChoiceEntry(
                value = ThemeMode.AUTO.name,
                label = "跟随系统",
                supporting = "自动跟随手机系统的深浅色模式",
                icon = MiuixIcons.Phone,
            ),
            ChoiceEntry(
                value = ThemeMode.LIGHT.name,
                label = "浅色",
                supporting = "始终使用清爽浅色界面",
                icon = ChinaIcons.Show,
            ),
            ChoiceEntry(
                value = ThemeMode.DARK.name,
                label = "深色",
                supporting = "始终使用夜间深色界面",
                icon = ChinaIcons.Hide,
            ),
        ),
        onSelect = { value ->
            themeSheetOpen = false
            onThemeModeChanged(ThemeMode.valueOf(value))
        },
        onDismiss = { themeSheetOpen = false },
    )
}

private fun themeLabel(mode: ThemeMode) = when (mode) {
    ThemeMode.AUTO -> "跟随系统"
    ThemeMode.LIGHT -> "浅色"
    ThemeMode.DARK -> "深色"
}

private fun themeSummary(mode: ThemeMode) = when (mode) {
    ThemeMode.AUTO -> "自动跟随系统深浅色切换"
    ThemeMode.LIGHT -> "当前固定为浅色外观"
    ThemeMode.DARK -> "当前固定为深色外观"
}
