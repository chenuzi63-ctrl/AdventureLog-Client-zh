package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Backup
import top.yukonga.miuix.kmp.preference.ArrowPreference

/**
 * 旅行数据管理：重算已访地区与导出全量 ZIP 备份。
 */
@Composable
fun VisitedRegionsCard(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    isBackingUp: Boolean,
    onDownloadBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsSection(
        title = "你的数据",
        modifier = modifier,
    ) {
        ArrowPreference(
            title = "更新已访地区",
            summary = "自动计算已保存地点所属的省份与城市",
            startAction = { SettingsIconBadge(icon = ChinaIcons.Location) },
            endActions = {
                if (isRefreshing) {
                    CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                }
            },
            enabled = !isRefreshing,
            onClick = onRefresh,
        )
        SettingsItemDivider()
        ArrowPreference(
            title = "下载备份",
            summary = "将地点、到访、行程、照片与轨迹打包为 ZIP 导出",
            startAction = { SettingsIconBadge(icon = MiuixIcons.Backup) },
            endActions = {
                if (isBackingUp) {
                    CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                }
            },
            enabled = !isBackingUp,
            onClick = onDownloadBackup,
        )
    }
}
