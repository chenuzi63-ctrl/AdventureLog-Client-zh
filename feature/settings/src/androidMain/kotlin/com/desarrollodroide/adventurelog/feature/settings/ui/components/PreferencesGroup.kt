package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.desarrollodroide.adventurelog.core.model.Currencies
import com.desarrollodroide.adventurelog.core.model.MapStyles
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileForm
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.ProfileSectionState
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsSwitchRow
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRowDivider
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRow
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsGroup

private const val METRIC = "metric"
private const val IMPERIAL = "imperial"

/**
 * The preferences the server keeps, so they follow the account onto the web client too.
 *
 * Each row wears its current value, and each change is saved the moment it is made - a settings
 * screen with a Save button makes you remember to press it, and punishes you when you don't.
 */
@Composable
fun PreferencesGroup(
    state: ProfileSectionState,
    onChange: ((ProfileForm) -> ProfileForm) -> Unit,
    modifier: Modifier = Modifier
) {
    var openSheet by remember { mutableStateOf<PreferenceSheet?>(null) }
    val form = state.form

    SettingsGroup(
        segmented = true,
        iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
        title = "偏好设置",
        modifier = modifier,
        busy = state.isSaving,
        caption = "保存在你的账号中，与网页端保持同步。"
    ) {
        SettingsSwitchRow(
            title = "公开个人主页",
            icon = if (form.publicProfile) Icons.Outlined.Public else Icons.Outlined.Lock,
            supporting = if (form.publicProfile) {
                "其他用户可以搜到你并查看你的公开地点"
            } else {
                "仅自己可见"
            },
            checked = form.publicProfile,
            onCheckedChange = { value -> onChange { it.copy(publicProfile = value) } }
        )
        SettingsRowDivider()
        SettingsRow(
            title = "单位",
            icon = Icons.Outlined.Straighten,
            supporting = if (form.imperialUnits) "英制 - 英里与磅"
            else "公制 - 公里与千克",
            onClick = { openSheet = PreferenceSheet.UNITS }
        )
        SettingsRowDivider()
        SettingsRow(
            title = "货币",
            icon = Icons.Outlined.Payments,
            supporting = "${form.currency} - ${Currencies.labelFor(form.currency)}",
            onClick = { openSheet = PreferenceSheet.CURRENCY }
        )
        SettingsRowDivider()
        SettingsRow(
            title = "地图样式",
            icon = Icons.Outlined.Layers,
            supporting = MapStyles.labelFor(form.mapStyle),
            onClick = { openSheet = PreferenceSheet.MAP_STYLE }
        )
    }

    when (openSheet) {
        PreferenceSheet.UNITS -> SettingsChoiceSheet(
            title = "单位",
            selected = if (form.imperialUnits) IMPERIAL else METRIC,
            entries = listOf(
                ChoiceEntry(
                    value = METRIC,
                    label = "公制（公里/米）",
                    supporting = "公里、米、千克"
                ),
                ChoiceEntry(
                    value = IMPERIAL,
                    label = "英制（英里/英尺）",
                    supporting = "英里、英尺、磅"
                )
            ),
            onSelect = { value ->
                openSheet = null
                onChange { it.copy(imperialUnits = value == IMPERIAL) }
            },
            onDismiss = { openSheet = null }
        )

        PreferenceSheet.CURRENCY -> SettingsChoiceSheet(
            title = "货币",
            selected = form.currency,
            entries = Currencies.options.map { (code, name) ->
                ChoiceEntry(value = code, label = code, supporting = name)
            },
            onSelect = { value ->
                openSheet = null
                onChange { it.copy(currency = value) }
            },
            onDismiss = { openSheet = null }
        )

        PreferenceSheet.MAP_STYLE -> SettingsChoiceSheet(
            title = "地图样式",
            note = "用作全局默认底图。MapLibre 会按所选样式渲染，Google " +
                "Maps 会匹配最接近的样式。",
            selected = form.mapStyle,
            entries = MapStyles.options.map { option ->
                ChoiceEntry(value = option.code, label = option.label, group = option.group)
            },
            onSelect = { value ->
                openSheet = null
                onChange { it.copy(mapStyle = value) }
            },
            onDismiss = { openSheet = null }
        )

        null -> Unit
    }
}

private enum class PreferenceSheet { UNITS, CURRENCY, MAP_STYLE }
