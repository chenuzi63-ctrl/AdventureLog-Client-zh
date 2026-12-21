package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionsRepository
import com.desarrollodroide.adventurelog.core.model.Collection

class CreateCollectionUseCase(
    private val collectionsRepository: CollectionsRepository
) {
    suspend operator fun invoke(
        name: String,
        description: String,
        isPublic: Boolean,
        startDate: String? = null,
        endDate: String? = null,
        link: String? = null
    ): Either<String, Collection> {
        // Validate required fields
        if (name.isBlank()) {
            return Either.Left("请输入合集名称")
        }
        
        // Create the collection
        return when (val result = collectionsRepository.createCollection(
            name = name,
            description = description,
            isPublic = isPublic,
            startDate = startDate,
            endDate = endDate,
            link = link
        )) {
            is Either.Left -> {
                when (result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left(result.value.saveFailureMessage())
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> Either.Right(result.value)
        }
    }
}
