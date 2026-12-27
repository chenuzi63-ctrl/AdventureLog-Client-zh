package com.desarrollodroide.adventurelog.feature.settings.domain

import android.net.Uri
import com.desarrollodroide.adventurelog.core.data.LocalBackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.scope.Scope
import kotlin.coroutines.cancellation.CancellationException

internal class AndroidLocalBackupGateway(
    private val manager: LocalBackupManager,
) : LocalBackupGateway {
    override suspend fun exportToUri(uriString: String): Result<LocalBackupSummary> =
        withContext(Dispatchers.IO) {
            try {
                val manifest = manager.exportToUri(Uri.parse(uriString))
                Result.success(
                    LocalBackupSummary(
                        mediaFileCount = manifest.mediaFileCount,
                        totalMediaBytes = manifest.totalMediaBytes,
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                Result.failure(error)
            }
        }

    override suspend fun importFromUri(uriString: String): Result<LocalRestoreSummary> =
        withContext(Dispatchers.IO) {
            try {
                val result = manager.importFromUri(Uri.parse(uriString))
                Result.success(
                    LocalRestoreSummary(
                        requiresRestart = result.requiresRestart,
                        mediaFileCount = result.manifest.mediaFileCount,
                        totalMediaBytes = result.manifest.totalMediaBytes,
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                Result.failure(error)
            }
        }
}

internal actual fun Scope.resolveLocalBackupGateway(): LocalBackupGateway? =
    getOrNull<LocalBackupManager>()?.let(::AndroidLocalBackupGateway)
