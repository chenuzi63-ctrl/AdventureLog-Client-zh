package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.CollectionsRepository
import com.desarrollodroide.adventurelog.core.domain.repository.LocationsRepository
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.model.VisitFormData

class CreateLocationUseCase(
    private val locationsRepository: LocationsRepository,
    private val collectionsRepository: CollectionsRepository,
) {
    suspend operator fun invoke(
        name: String,
        description: String,
        category: Category,
        rating: Double,
        link: String,
        location: String,
        latitude: String?,
        longitude: String?,
        isPublic: Boolean,
        tags: List<String>,
        visits: List<VisitFormData> = emptyList(),
        price: Double? = null,
        priceCurrency: String? = null,
        /**
         * Collections the new place joins on creation. The server takes them in the same POST, so
         * a place added from inside a collection needs one call rather than a create followed by
         * a membership update that can fail on its own.
         */
        collectionIds: List<String> = emptyList()
    ): Either<String, Location> {
        if (name.isBlank()) {
            return Either.Left("请输入地点名称")
        }
        
        return when (val result = locationsRepository.createLocation(
            name = name,
            description = description,
            category = category,
            rating = rating,
            link = link,
            location = location,
            latitude = latitude,
            longitude = longitude,
            isPublic = isPublic,
            visits = visits,
            price = price,
            priceCurrency = priceCurrency,
            activityTypes = tags,
            collectionIds = collectionIds
        )) {
            is Either.Left -> {
                when (result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left(result.value.saveFailureMessage())
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> {
                // The POST has already joined these collections. Their detail screens must not
                // reuse a pre-create two-minute snapshot when the user returns to the itinerary.
                collectionIds.forEach { collectionsRepository.invalidateCollectionDetail(it) }
                Either.Right(result.value)
            }
        }
    }
}
