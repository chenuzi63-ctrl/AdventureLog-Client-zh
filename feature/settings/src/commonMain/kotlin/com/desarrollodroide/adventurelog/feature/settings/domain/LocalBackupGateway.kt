package com.desarrollodroide.adventurelog.feature.settings.domain

import org.koin.core.scope.Scope

/**
 * 整库备份导出完成后的统计信息。
 */
data class LocalBackupSummary(
    val mediaFileCount: Int,
    val totalMediaBytes: Long,
)

/**
 * 从备份恢复完成后的统计信息与重启要求。
 */
data class LocalRestoreSummary(
    val requiresRestart: Boolean,
    val mediaFileCount: Int,
    val totalMediaBytes: Long,
)

/**
 * 设置页本地整库备份与原子恢复的 UI 状态机。
 */
sealed interface LocalBackupState {
    data object Idle : LocalBackupState
    data object Exporting : LocalBackupState
    data object Restoring : LocalBackupState
    data class RestoreSuccessPendingRestart(
        val mediaFileCount: Int = 0,
        val totalMediaBytes: Long = 0L,
    ) : LocalBackupState

    data class Error(val message: String) : LocalBackupState
}

/**
 * 跨平台抽象层，用于隔离 `commonMain` ViewModel 与 Android `LocalBackupManager` / `Uri`。
 */
interface LocalBackupGateway {
    suspend fun exportToUri(uriString: String): Result<LocalBackupSummary>
    suspend fun importFromUri(uriString: String): Result<LocalRestoreSummary>
}

internal expect fun Scope.resolveLocalBackupGateway(): LocalBackupGateway?
