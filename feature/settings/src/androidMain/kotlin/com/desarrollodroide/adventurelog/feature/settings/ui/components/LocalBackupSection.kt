package com.desarrollodroide.adventurelog.feature.settings.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.settings.domain.LocalBackupState
import com.desarrollodroide.adventurelog.feature.settings.viewmodel.SettingsViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun SettingsViewModel.exportBackup(uri: Uri) = exportBackup(uri.toString())

internal fun SettingsViewModel.importBackup(uri: Uri) = importBackup(uri.toString())

internal fun defaultLocalBackupFileName(nowEpochMs: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
    return "lvji-backup-${formatter.format(Date(nowEpochMs))}.zip"
}

internal fun restartApplication(context: Context) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
    val restartIntent = launchIntent?.component?.let(Intent::makeRestartActivityTask)
        ?: launchIntent?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
    if (restartIntent != null) {
        context.startActivity(restartIntent)
    }
    Process.killProcess(Process.myPid())
}

/**
 * 纯 Miuix 整库 ZIP 备份与原子恢复分组卡片。
 */
@Composable
internal fun LocalBackupCard(
    state: LocalBackupState,
    onExportClick: () -> Unit,
    onRestoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isExporting = state is LocalBackupState.Exporting
    val isRestoring = state is LocalBackupState.Restoring
    val isBusy = isExporting || isRestoring || state is LocalBackupState.RestoreSuccessPendingRestart
    val errorSummary = (state as? LocalBackupState.Error)?.message

    SettingsSection(
        title = "数据备份与恢复",
        caption = errorSummary ?: "备份包包含本地数据库与媒体文件，恢复完成后需重启应用生效。",
        busy = isExporting || isRestoring,
        modifier = modifier,
    ) {
        ArrowPreference(
            title = "导出整库备份（ZIP）",
            summary = if (isExporting) {
                "正在打包本地数据库与媒体文件…"
            } else {
                "将本地数据库与全部媒体打包导出为 ZIP 文件"
            },
            startAction = { SettingsIconBadge(icon = ChinaIcons.Download) },
            endActions = {
                if (isExporting) {
                    CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                }
            },
            enabled = !isBusy,
            onClick = onExportClick,
        )
        SettingsItemDivider()
        ArrowPreference(
            title = "从备份恢复",
            summary = if (isRestoring) {
                "正在校验并原子替换本地数据…"
            } else {
                "选择本地 ZIP 备份包并覆盖当前数据"
            },
            startAction = { SettingsIconBadge(icon = ChinaIcons.Folder) },
            endActions = {
                if (isRestoring) {
                    CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                }
            },
            enabled = !isBusy,
            onClick = onRestoreClick,
        )
    }
}

/**
 * 从备份恢复前的二次确认弹窗。
 */
@Composable
internal fun RestoreConfirmDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    TopLevelDialog(
        show = show,
        title = "确认从备份恢复？",
        summary = "恢复将覆盖当前本地数据库与媒体文件，建议先导出备份。",
        onDismissRequest = onDismiss,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "选择备份文件",
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(
                    color = MiuixTheme.colorScheme.error,
                    textColor = MiuixTheme.colorScheme.onError,
                ),
            )
        }
    }
}

/**
 * 恢复成功后的不可误触关闭重启引导弹窗。
 */
@Composable
internal fun RestoreRestartDialog(
    show: Boolean,
    onRestartClick: () -> Unit,
) {
    TopLevelDialog(
        show = show,
        title = "数据已恢复",
        summary = "数据已恢复，请重启旅迹以加载最新数据。",
        onDismissRequest = null,
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                text = "立即重启",
                onClick = onRestartClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary(
                    color = MiuixTheme.colorScheme.primary,
                    textColor = MiuixTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}
