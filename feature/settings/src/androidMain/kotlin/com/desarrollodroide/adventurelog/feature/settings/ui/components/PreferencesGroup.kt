package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.desarrollodroide.adventurelog.core.model.MapStyles
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileForm
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileSectionState
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val METRIC = "metric"
private const val IMPERIAL = "imperial"

/**
 * 与服务端同步的账号偏好设置（多币种选择器已隐藏并默认锁定 CNY，数据字段仍完整保留）。
 */
@Composable
fun PreferencesGroup(
    state: ProfileSectionState,
    onChange: ((ProfileForm) -> ProfileForm) -> Unit,
    modifier: Modifier = Modifier,
) {
    var openSheet by remember { mutableStateOf<PreferenceSheet?>(null) }
    val form = state.form

    SettingsSection(
        title = "偏好设置",
        modifier = modifier,
        busy = state.isSaving,
        caption = "保存在你的账号中，与网页端保持同步。",
    ) {
        SwitchPreference(
            checked = form.publicProfile,
            onCheckedChange = { value -> onChange { it.copy(publicProfile = value) } },
            title = "公开个人主页",
            summary = if (form.publicProfile) {
                "其他用户可以搜到你并查看你的公开地点"
            } else {
                "仅自己可见"
            },
            startAction = {
                SettingsIconBadge(
                    icon = if (form.publicProfile) ChinaIcons.Community else ChinaIcons.Lock,
                )
            },
        )
        SettingsItemDivider()
        ArrowPreference(
            title = "单位",
            summary = if (form.imperialUnits) "英里与磅" else "公里与千克",
            startAction = { SettingsIconBadge(icon = ChinaIcons.Tune) },
            endActions = {
                Text(
                    text = if (form.imperialUnits) "英制" else "公制",
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
            holdDownState = openSheet == PreferenceSheet.UNITS,
            onClick = { openSheet = PreferenceSheet.UNITS },
        )
        SettingsItemDivider()
        ArrowPreference(
            title = "地图样式",
            summary = "全局默认底图样式",
            startAction = { SettingsIconBadge(icon = ChinaIcons.Layers) },
            endActions = {
                Text(
                    text = MapStyles.labelFor(form.mapStyle),
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            holdDownState = openSheet == PreferenceSheet.MAP_STYLE,
            onClick = { openSheet = PreferenceSheet.MAP_STYLE },
        )
    }

    SettingsChoiceSheet(
        show = openSheet == PreferenceSheet.UNITS,
        title = "单位",
        selected = if (form.imperialUnits) IMPERIAL else METRIC,
        entries = listOf(
            ChoiceEntry(
                value = METRIC,
                label = "公制（公里/米）",
                supporting = "公里、米、千克",
            ),
            ChoiceEntry(
                value = IMPERIAL,
                label = "英制（英里/英尺）",
                supporting = "英里、英尺、磅",
            ),
        ),
        onSelect = { value ->
            openSheet = null
            onChange { it.copy(imperialUnits = value == IMPERIAL) }
        },
        onDismiss = { openSheet = null },
    )

    SettingsChoiceSheet(
        show = openSheet == PreferenceSheet.MAP_STYLE,
        title = "地图样式",
        note = "用作全局默认底图。默认使用免密钥高德标准图，支持切换高德卫星图或 OpenFreeMap 兜底。",
        selected = form.mapStyle,
        entries = MapStyles.options.map { option ->
            ChoiceEntry(value = option.code, label = option.label, group = option.group)
        },
        onSelect = { value ->
            openSheet = null
            onChange { it.copy(mapStyle = value) }
        },
        onDismiss = { openSheet = null },
    )
}

private enum class PreferenceSheet { UNITS, MAP_STYLE }
