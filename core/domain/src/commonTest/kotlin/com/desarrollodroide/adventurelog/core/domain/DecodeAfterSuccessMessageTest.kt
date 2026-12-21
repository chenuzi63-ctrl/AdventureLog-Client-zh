package com.desarrollodroide.adventurelog.core.domain

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CategoriesRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateCategoryUseCase
import com.desarrollodroide.adventurelog.core.model.Category
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DecodeAfterSuccessMessageTest {

    private class FakeCategoriesRepository : CategoriesRepository {
        override suspend fun createCategory(
            name: String,
            displayName: String,
            icon: String?,
        ): Either<ApiResponse, Category> = Either.Left(
            ApiResponse.HttpError.WithDetails(
                statusCode = 201,
                isDecodeErrorAfterSuccess = true,
            )
        )

        override suspend fun getCategories(): Either<ApiResponse, List<Category>> = error("unused")
        override suspend fun getCategoryById(categoryId: String): Either<ApiResponse, Category> = error("unused")
        override suspend fun updateCategory(
            categoryId: String,
            name: String,
            displayName: String,
            icon: String?,
        ): Either<ApiResponse, Category> = error("unused")
        override suspend fun deleteCategory(categoryId: String): Either<ApiResponse, Unit> = error("unused")
    }

    @Test
    fun `use case warns against duplicate submission after a 2xx decode failure`() = runTest {
        val result = CreateCategoryUseCase(FakeCategoriesRepository())("food", "餐饮", null)

        assertEquals(
            "数据可能已保存，但返回解析异常，请刷新列表确认，请勿重复提交",
            (result as Either.Left).value,
        )
    }
}
