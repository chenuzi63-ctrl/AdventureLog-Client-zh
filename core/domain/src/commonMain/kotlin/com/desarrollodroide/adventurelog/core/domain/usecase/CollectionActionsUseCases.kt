package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionsRepository
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.CollectionExport

class DuplicateCollectionUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(collectionId: String): Either<String, Collection> =
        collectionsRepository.duplicateCollection(collectionId).mapError("复制此合集")
}

class ArchiveCollectionUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(
        collectionId: String,
        archived: Boolean
    ): Either<String, Collection> = collectionsRepository
        .setArchived(collectionId, archived)
        .mapError(if (archived) "归档此合集" else "恢复此合集")
}

/**
 * Builds one of the files the server renders for a collection. Fetched rather than drawn locally
 * so a card or an itinerary produced on the phone matches the one produced on the web.
 */
class ExportCollectionUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(
        collectionId: String,
        what: CollectionExport,
        includeQr: Boolean? = null
    ): Either<String, ByteArray> = collectionsRepository
        .exportCollection(collectionId, what, includeQr)
        .mapError(
            when (what) {
                CollectionExport.SHARE_CARD -> "生成分享图片"
                CollectionExport.PDF -> "生成行程 PDF"
                CollectionExport.ZIP -> "生成导出文件"
            }
        )
}

private fun <T> Either<ApiResponse, T>.mapError(action: String): Either<String, T> = when (this) {
    is Either.Left -> Either.Left(
        when (value) {
            is ApiResponse.IOException -> CANT_REACH_SERVER
            is ApiResponse.Forbidden -> "该合集属于其他用户。"
            is ApiResponse.InvalidCredentials -> "登录状态已过期，请重新登录。"
            is ApiResponse.HttpError -> value.saveFailureMessage()
        }
    )
    is Either.Right -> Either.Right(value)
}
