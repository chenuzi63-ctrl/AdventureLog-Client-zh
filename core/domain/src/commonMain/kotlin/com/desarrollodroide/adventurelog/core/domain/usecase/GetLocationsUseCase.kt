package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.LocationsRepository
import com.desarrollodroide.adventurelog.core.model.Location
import co.touchlab.kermit.Logger

private val logger = Logger.withTag("GetLocationsUseCase")

class GetLocationsUseCase(
    private val locationsRepository: LocationsRepository
) {
    suspend operator fun invoke(page: Int, pageSize: Int): Either<String, List<Location>> =
        when (val result = locationsRepository.getLocations(page, pageSize)) {
            is Either.Left -> {
                when (result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left("获取地点失败，请稍后重试。")
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> Either.Right(result.value)
        }

    /** 首页统计及天气坐标兜底必须使用全量地点，不能只检查第一页。 */
    suspend fun getAllLocations(): Either<ApiResponse, List<Location>> =
        locationsRepository.getAllLocations()

    fun selectLocation(location: Location) {
        logger.d { "🟡 [GetLocationsUseCase] Setting selectedLocation: ${location.id} - ${location.name}" }
        locationsRepository.selectedLocation = location
        logger.d { "🟡 [GetLocationsUseCase] selectedLocation is now: ${locationsRepository.selectedLocation?.name}" }
    }
}
