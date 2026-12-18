package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRowDivider
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsRow
import com.desarrollodroide.adventurelog.feature.ui.components.settings.SettingsGroup

/**
 * Where this account lives and what build is talking to it - the first questions anyone asks when
 * something goes wrong - followed by the links.
 */
@Composable
fun AboutSection(
    user: UserDetails?,
    serverUrl: String,
    appVersion: String,
    onNavigateToServerGuide: () -> Unit,
    onNavigateToSourceCode: () -> Unit,
    onSendFeedbackEmail: () -> Unit,
    onNavigateToTermsOfUse: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsGroup(
        segmented = true,
        iconContainer = MaterialTheme.colorScheme.surfaceContainerHighest,
        title = "关于") {
            SettingsRow(
                title = "服务器",
                icon = Icons.Outlined.Dns,
                supporting = serverUrl.ifBlank { "未连接" },
                showChevron = false
            )
            user?.let {
                SettingsRowDivider()
                SettingsRow(
                    title = "账号",
                    icon = Icons.Outlined.Badge,
                    supporting = buildString {
                        append(if (it.isStaff) "管理员" else "普通用户")
                        // "28 Aug 2026", as dates read everywhere else in the app, not ISO.
                        val joined = readableDay(it.dateJoined)
                        if (joined.isNotBlank()) append(" · 加入于 $joined")
                    },
                    showChevron = false
                )
            }
            SettingsRowDivider()
            SettingsRow(
                title = "应用版本",
                icon = Icons.Outlined.Info,
                supporting = appVersion.ifBlank { "未知" },
                showChevron = false
            )
            SettingsRowDivider(inset = false)
            SettingsRow(
                title = "服务器搭建指南",
                icon = Icons.Outlined.MenuBook,
                onClick = onNavigateToServerGuide
            )
            SettingsRowDivider()
            SettingsRow(
                title = "源代码",
                icon = Icons.Outlined.Code,
                onClick = onNavigateToSourceCode
            )
            SettingsRowDivider()
            SettingsRow(
                title = "发送反馈",
                icon = Icons.Outlined.Feedback,
                onClick = onSendFeedbackEmail
            )
            SettingsRowDivider()
            SettingsRow(
                title = "使用条款",
                icon = Icons.Outlined.Gavel,
                onClick = onNavigateToTermsOfUse
            )
            SettingsRowDivider()
            SettingsRow(
                title = "隐私政策",
                icon = Icons.Outlined.Security,
                onClick = onNavigateToPrivacyPolicy
            )
        }

        // The account's UUID matters exactly once - when someone administering the server asks
        // for it - so it sits in the footer rather than taking a row of its own.
        user?.uuid?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(20.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )
        }
    }
}

private val MonthNames = listOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月")

/** "28 Aug 2026" from an ISO date or date-time; blank when it is not one. */
private fun readableDay(iso: String): String {
    val parts = iso.substringBefore('T').split("-")
    val month = parts.getOrNull(1)?.toIntOrNull()?.let { MonthNames.getOrNull(it - 1) }
    val day = parts.getOrNull(2)?.toIntOrNull()
    return if (parts.size == 3 && month != null && day != null) "$day $month ${parts[0]}" else ""
}
