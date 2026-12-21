package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CountriesRepository

/** The web's "update visited regions": ask the server to work out where your places actually are. */
class RefreshVisitedRegionsUseCase(
    private val countriesRepository: CountriesRepository
) {
    suspend operator fun invoke(): Either<String, Pair<Int, Int>> =
        when (val result = countriesRepository.refreshVisitedRegions()) {
            is Either.Right -> Either.Right(result.value)
            is Either.Left -> when (result.value) {
                is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                is ApiResponse.HttpError -> Either.Left(result.value.saveFailureMessage())
                is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
            }
        }
}
