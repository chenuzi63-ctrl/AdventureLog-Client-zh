package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.LocationsRepository

/**
 * The share card the server renders for a location. Fetched rather than drawn locally so a card
 * shared from the phone looks the same as one shared from the web.
 */
class GetShareImageUseCase(
    private val locationsRepository: LocationsRepository
) {
    suspend operator fun invoke(
        locationId: String,
        aspect: String = ASPECT_SQUARE,
        includeQr: Boolean? = null,
    ): Either<String, ByteArray> =
        when (val result = locationsRepository.getShareImage(locationId, aspect, includeQr)) {
            is Either.Left -> Either.Left(
                when (result.value) {
                    is ApiResponse.IOException -> CANT_REACH_SERVER
                    is ApiResponse.Forbidden -> "你没有权限执行此操作。"
                    is ApiResponse.InvalidCredentials -> "登录状态已过期，请重新登录。"
                    is ApiResponse.HttpError -> "无法为该地点生成分享图片。"
                }
            )
            is Either.Right -> Either.Right(result.value)
        }

    companion object {
        const val ASPECT_SQUARE = "square"
        const val ASPECT_STORY = "story"
        const val ASPECT_LANDSCAPE = "landscape"
    }
}
