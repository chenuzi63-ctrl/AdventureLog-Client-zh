package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.GeocodeRepository
import com.desarrollodroide.adventurelog.core.model.ReverseGeocodeResult

class ReverseGeocodeUseCase(
    private val geocodeRepository: GeocodeRepository
) {
    suspend operator fun invoke(
        latitude: Double,
        longitude: Double
    ): Either<String, ReverseGeocodeResult> {
        return when (val result = geocodeRepository.reverseGeocode(latitude, longitude)) {
            is Either.Left -> {
                when (result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left("获取地点详情失败，请稍后重试。")
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> Either.Right(result.value)
        }
    }
}
