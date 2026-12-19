package com.desarrollodroide.adventurelog.feature.settings.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Email
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 关于与协议分组（纯 Miuix 0.9.4 实现）。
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
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSection(title = "关于") {
            BasicComponent(
                title = "服务器",
                summary = serverUrl.ifBlank { "未连接" },
                startAction = { SettingsIconBadge(icon = ChinaIcons.UploadCloud) },
            )
            user?.let {
                SettingsItemDivider()
                BasicComponent(
                    title = "账号",
                    summary = buildString {
                        append(if (it.isStaff) "管理员" else "普通用户")
                        val joined = readableChineseDay(it.dateJoined)
                        if (joined.isNotBlank()) append(" · 加入于 $joined")
                    },
                    startAction = { SettingsIconBadge(icon = ChinaIcons.Contacts) },
                )
            }
            SettingsItemDivider()
            BasicComponent(
                title = "应用版本",
                summary = appVersion.ifBlank { "未知" },
                startAction = { SettingsIconBadge(icon = ChinaIcons.Info) },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.6f),
            )
            ArrowPreference(
                title = "服务器搭建指南",
                startAction = { SettingsIconBadge(icon = ChinaIcons.Help) },
                onClick = onNavigateToServerGuide,
            )
            SettingsItemDivider()
            ArrowPreference(
                title = "源代码",
                startAction = { SettingsIconBadge(icon = ChinaIcons.Link) },
                onClick = onNavigateToSourceCode,
            )
            SettingsItemDivider()
            ArrowPreference(
                title = "发送反馈",
                startAction = { SettingsIconBadge(icon = MiuixIcons.Email) },
                onClick = onSendFeedbackEmail,
            )
            SettingsItemDivider()
            ArrowPreference(
                title = "使用条款",
                startAction = { SettingsIconBadge(icon = ChinaIcons.Notes) },
                onClick = onNavigateToTermsOfUse,
            )
            SettingsItemDivider()
            ArrowPreference(
                title = "隐私政策",
                startAction = { SettingsIconBadge(icon = ChinaIcons.Lock) },
                onClick = onNavigateToPrivacyPolicy,
            )
        }

        user?.uuid?.takeIf { it.isNotBlank() }?.let { uuid ->
            Spacer(Modifier.height(16.dp))
            Text(
                text = "账号标识：$uuid",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
    }
}

private fun readableChineseDay(iso: String): String {
    val parts = iso.substringBefore('T').split("-")
    val year = parts.getOrNull(0)?.toIntOrNull()
    val month = parts.getOrNull(1)?.toIntOrNull()
    val day = parts.getOrNull(2)?.toIntOrNull()
    return if (year != null && month in 1..12 && day in 1..31) {
        "${year}年${month}月${day}日"
    } else {
        ""
    }
}
