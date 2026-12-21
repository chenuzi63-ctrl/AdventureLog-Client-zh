package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionsRepository
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection

class GetAllCollectionsUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(forceRefresh: Boolean = false): Either<String, List<UltraSlimCollection>> =
        when (val result = collectionsRepository.getAllCollections(forceRefresh = forceRefresh)) {
            is Either.Left -> {
                when (result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left("获取合集失败，请稍后重试。")
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> Either.Right(result.value)
        }
}
