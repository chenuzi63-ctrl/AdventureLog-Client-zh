package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.LocationsRepository
import com.desarrollodroide.adventurelog.core.model.Location

/**
 * Copies a location. The server does the work - it clones the fields and the images but leaves
 * out collections and visits, names the copy "Copy of ..." and marks it private.
 */
class DuplicateLocationUseCase(
    private val locationsRepository: LocationsRepository
) {
    suspend operator fun invoke(locationId: String): Either<String, Location> =
        when (val result = locationsRepository.duplicateLocation(locationId)) {
            is Either.Left -> Either.Left(
                when (result.value) {
                    is ApiResponse.IOException -> CANT_REACH_SERVER
                    is ApiResponse.Forbidden -> "该地点属于其他用户。"
                    is ApiResponse.InvalidCredentials -> "登录状态已过期，请重新登录。"
                    is ApiResponse.HttpError -> result.value.saveFailureMessage()
                }
            )
            is Either.Right -> Either.Right(result.value)
        }
}
