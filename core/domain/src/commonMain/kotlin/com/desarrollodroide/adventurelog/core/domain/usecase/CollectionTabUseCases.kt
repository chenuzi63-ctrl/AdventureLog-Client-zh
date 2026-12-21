package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionsRepository
import com.desarrollodroide.adventurelog.core.model.CollectionInvite
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection

class GetArchivedCollectionsUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(): Either<String, List<UltraSlimCollection>> =
        collectionsRepository.getArchivedCollections().describe("加载归档")
}

class GetSharedCollectionsUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(): Either<String, List<UltraSlimCollection>> =
        collectionsRepository.getSharedCollections().describe("加载共享合集")
}

class GetCollectionInvitesUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(): Either<String, List<CollectionInvite>> =
        collectionsRepository.getInvites().describe("加载邀请")
}

class RespondToCollectionInviteUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(
        collectionId: String,
        accept: Boolean
    ): Either<String, Unit> = collectionsRepository
        .respondToInvite(collectionId, accept)
        .describe(if (accept) "接受邀请" else "拒绝邀请")
}

private fun <T> Either<ApiResponse, T>.describe(action: String): Either<String, T> = when (this) {
    is Either.Left -> Either.Left(
        when (value) {
            is ApiResponse.IOException -> CANT_REACH_SERVER
            is ApiResponse.Forbidden -> "你没有权限执行此操作。"
            is ApiResponse.InvalidCredentials -> "登录状态已过期，请重新登录。"
            is ApiResponse.HttpError -> value.saveFailureMessage()
        }
    )
    is Either.Right -> Either.Right(value)
}
