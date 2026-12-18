package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsGroup
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRow

/**
 * "Your data": the web's "update visited regions" and the backup download.
 *
 * A place saved before its coordinates were resolved never had its region counted, so the World
 * tab can read lower than the map looks. The first row asks the server to work the whole lot out
 * again.
 */
@Composable
fun VisitedRegionsCard(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    isBackingUp: Boolean,
    onDownloadBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsGroup(
        title = "你的数据",
        segmented = true,
        iconContainer = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        SettingsRow(
            title = "更新已访地区",
            supporting = "自动计算你的地点所属的省/州与城市",
            icon = Icons.Outlined.TravelExplore,
            onClick = onRefresh,
            enabled = !isRefreshing,
            showChevron = false,
            trailing = if (isRefreshing) {
                { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp) }
            } else null,
        )
        SettingsRow(
            title = "下载备份",
            supporting = "将地点、到访、行程、照片与轨迹打包为 ZIP 导出",
            icon = Icons.Outlined.CloudDownload,
            onClick = onDownloadBackup,
            enabled = !isBackingUp,
            showChevron = false,
            trailing = if (isBackingUp) {
                { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp) }
            } else null,
        )
    }
}
