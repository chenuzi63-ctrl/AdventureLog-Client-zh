package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CountriesRepository
import com.desarrollodroide.adventurelog.core.model.Region

/**
 * The regions of one country - what the world screen drills into.
 *
 * The repository call existed and nothing reached it: the country detail screen was a TODO that
 * printed the country code.
 */
class GetRegionsUseCase(
    private val countriesRepository: CountriesRepository
) {
    suspend operator fun invoke(countryCode: String): Either<String, List<Region>> =
        when (val result = countriesRepository.getRegions(countryCode)) {
            is Either.Left -> when (result.value) {
                is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                is ApiResponse.HttpError -> Either.Left("地区加载失败，请稍后重试。")
                is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
            }
            is Either.Right -> Either.Right(result.value)
        }
}
