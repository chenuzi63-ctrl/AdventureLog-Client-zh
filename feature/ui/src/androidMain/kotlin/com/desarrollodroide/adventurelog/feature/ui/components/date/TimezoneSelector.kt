package com.desarrollodroide.adventurelog.feature.ui.components.date

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.desarrollodroide.adventurelog.core.common.data.TimezoneData

/**
 * 国内版已收口隐藏海外时区选择器 UI，默认自动锁定为 `Asia/Shanghai`。
 * 保留组件签名以兼容既有调用方与数据字段。
 */
@Composable
fun TimezoneDropdown(
    selectedTimezone: String,
    onTimezoneSelected: (String) -> Unit
) {
    LaunchedEffect(selectedTimezone) {
        if (selectedTimezone.isBlank()) {
            onTimezoneSelected(TimezoneData.DEFAULT_TIMEZONE)
        }
    }
}
