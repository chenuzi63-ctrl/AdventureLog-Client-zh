package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CategoriesRepository
import com.desarrollodroide.adventurelog.core.model.Category

class CreateCategoryUseCase(
    private val categoriesRepository: CategoriesRepository
) {
    suspend operator fun invoke(
        name: String,
        displayName: String,
        icon: String?
    ): Either<String, Category> {
        // Validate required fields
        if (name.isBlank()) {
            return Either.Left("请输入分类名称")
        }
        
        if (displayName.isBlank()) {
            return Either.Left("请输入显示名称")
        }
        
        // Create the category
        return when (val result = categoriesRepository.createCategory(
            name = name,
            displayName = displayName,
            icon = icon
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
