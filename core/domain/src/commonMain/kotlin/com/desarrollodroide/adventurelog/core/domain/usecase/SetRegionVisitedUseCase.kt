package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CountriesRepository

/** Ticks a region on or off. The World tab is a scoreboard nobody could write to before this. */
class SetRegionVisitedUseCase(
    private val countriesRepository: CountriesRepository
) {
    suspend operator fun invoke(regionId: String, visited: Boolean): Either<String, Unit> {
        val result: Either<ApiResponse, Any> = if (visited) {
            countriesRepository.markRegionVisited(regionId)
        } else {
            countriesRepository.unmarkRegionVisited(regionId)
        }
        return when (result) {
            is Either.Right -> Either.Right(Unit)
            is Either.Left -> when (result.value) {
                is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                is ApiResponse.HttpError -> Either.Left(result.value.saveFailureMessage())
                is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
            }
        }
    }
}
