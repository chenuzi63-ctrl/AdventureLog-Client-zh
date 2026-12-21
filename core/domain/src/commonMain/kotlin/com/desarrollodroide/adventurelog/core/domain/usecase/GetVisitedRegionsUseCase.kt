package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CountriesRepository
import com.desarrollodroide.adventurelog.core.model.VisitedRegion
import kotlinx.coroutines.flow.StateFlow

class GetVisitedRegionsUseCase(
    private val countriesRepository: CountriesRepository
) {
    val visitedRegionsFlow: StateFlow<List<VisitedRegion>> = countriesRepository.visitedRegionsFlow
    
    suspend operator fun invoke(): Either<String, List<VisitedRegion>> =
        when (val result = countriesRepository.getVisitedRegions()) {
            is Either.Left -> {
                when (result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left("获取已访问地区失败，请稍后重试。")
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> Either.Right(result.value)
        }
}
