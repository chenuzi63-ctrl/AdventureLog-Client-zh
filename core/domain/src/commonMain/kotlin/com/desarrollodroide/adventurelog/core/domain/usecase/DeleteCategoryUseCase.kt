package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CategoriesRepository

class DeleteCategoryUseCase(
    private val categoriesRepository: CategoriesRepository
) {
    suspend operator fun invoke(categoryId: String): Either<String, Unit> {
        // Validate required fields
        if (categoryId.isBlank()) {
            return Either.Left("缺少分类 ID")
        }
        
        // Delete the category
        return when (val result = categoriesRepository.deleteCategory(categoryId)) {
            is Either.Left -> {
                when (result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left("删除分类失败，请稍后重试。")
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> Either.Right(Unit)
        }
    }
}
