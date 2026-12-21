package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.model.response.CategoryDTO
import com.desarrollodroide.adventurelog.core.testing.AdventureLogNetworkStub
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DecodeErrorMappingTest {

    private class BrokenSuccessServer : AdventureLogNetworkStub() {
        override suspend fun createCategory(
            name: String,
            displayName: String,
            icon: String?,
        ): CategoryDTO = throw HttpException(
            code = 201,
            message = "Created, but the response was invalid",
            isDecodeErrorAfterSuccess = true,
        )
    }

    @Test
    fun `repository preserves the successful-write decode marker`() = runTest {
        val result = CategoriesRepositoryImpl(BrokenSuccessServer())
            .createCategory("food", "Food", null)

        val error = assertIs<ApiResponse.HttpError.WithDetails>((result as Either.Left).value)
        assertEquals(201, error.statusCode)
        assertTrue(error.isDecodeErrorAfterSuccess)
    }
}
