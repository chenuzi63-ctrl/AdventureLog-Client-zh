package com.desarrollodroide.adventurelog.feature.locations.local

import com.desarrollodroide.adventurelog.core.model.Category
import kotlin.math.abs
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import com.desarrollodroide.adventurelog.core.model.ContentImage
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.core.model.Visit

enum class LocalVisitedFilter(val label: String) {
    ALL("全部"),
    VISITED("已到访"),
    UNVISITED("未到访"),
}

data class LocalCategoryRecord(
    val id: String,
    val name: String,
    val displayName: String,
    val icon: String,
    val isBuiltin: Boolean = false,
)

data class LocalVisitRecord(
    val id: String,
    val locationId: String,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val timezone: String? = null,
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

data class LocalMediaRecord(
    val id: String,
    val ownerType: String,
    val ownerId: String,
    val mediaType: String,
    val relPath: String,
    val resolvedUri: String? = null,
    val mimeType: String? = null,
    val sizeBytes: Long = 0L,
    val isPrimary: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
)

data class LocalPlaceRecord(
    val id: String,
    val name: String,
    val description: String? = null,
    val categoryId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String? = null,
    val countryCode: String? = null,
    val regionCode: String? = null,
    val adcode: String? = null,
    val rating: Double? = null,
    val isVisited: Boolean = false,
    val isFavorite: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

data class LocalPlaceDetail(
    val place: LocalPlaceRecord,
    val category: LocalCategoryRecord? = null,
    val visits: List<LocalVisitRecord> = emptyList(),
    val media: List<LocalMediaRecord> = emptyList(),
)

data class LocalPlaceFilter(
    val keyword: String = "",
    val categoryId: String? = null,
    val visitedFilter: LocalVisitedFilter = LocalVisitedFilter.ALL,
    val favoritesOnly: Boolean = false,
) {
    val isActive: Boolean
        get() = keyword.isNotBlank() ||
            categoryId != null ||
            visitedFilter != LocalVisitedFilter.ALL ||
            favoritesOnly
}

data class LocalPlaceEditorDraft(
    val id: String? = null,
    val name: String = "",
    val categoryId: String? = null,
    val address: String = "",
    val latitudeText: String = "",
    val longitudeText: String = "",
    val adcode: String? = null,
    val ratingText: String = "",
    val description: String = "",
    val isVisited: Boolean = false,
    val isFavorite: Boolean = false,
    val isNew: Boolean = id == null,
)

data class ValidatedPlaceInput(
    val id: String?,
    val name: String,
    val categoryId: String?,
    val address: String?,
    val latitude: Double?,
    val longitude: Double?,
    val adcode: String? = null,
    val rating: Double?,
    val description: String?,
    val isVisited: Boolean,
    val isFavorite: Boolean,
)

data class LocalPlaceDraftValidation(
    val nameError: String? = null,
    val latitudeError: String? = null,
    val longitudeError: String? = null,
    val ratingError: String? = null,
    val input: ValidatedPlaceInput? = null,
) {
    val isValid: Boolean
        get() = input != null &&
            nameError == null &&
            latitudeError == null &&
            longitudeError == null &&
            ratingError == null
}

data class LocalPlacesUiState(
    val places: List<LocalPlaceRecord> = emptyList(),
    val categories: List<LocalCategoryRecord> = emptyList(),
    val filter: LocalPlaceFilter = LocalPlaceFilter(),
    val coverUris: Map<String, String> = emptyMap(),
    val selectedDetail: LocalPlaceDetail? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
) {
    val filteredPlaces: List<LocalPlaceRecord>
        get() = filterLocalPlaces(places, filter)

    val sortedCategories: List<LocalCategoryRecord>
        get() = sortLocalCategoriesForFilter(categories)

    val visitedCount: Int
        get() = places.count { it.isVisited }

    val favoriteCount: Int
        get() = places.count { it.isFavorite }

    fun categoryById(id: String?): LocalCategoryRecord? =
        if (id == null) null else categories.firstOrNull { it.id == id }
}


fun sortLocalCategoriesForFilter(
    categories: List<LocalCategoryRecord>,
): List<LocalCategoryRecord> = categories.sortedWith(
    compareBy<LocalCategoryRecord> { categoryFilterPriority(it) },
)

private fun categoryFilterPriority(category: LocalCategoryRecord): Int {
    val display = category.displayName.trim()
    val name = category.name.trim().lowercase()
    val id = category.id.trim().lowercase()
    if (display == "其他" || display == "其它" || name == "other" || id == "other" || id.endsWith("-other") || id.endsWith("_other")) {
        return Int.MAX_VALUE
    }
    return when {
        display == "景点" || name in setOf("sight", "scenic", "attraction", "landmark") -> 0
        display == "美食" || name in setOf("food", "restaurant", "dining") -> 1
        display == "住宿" || name in setOf("lodging", "hotel", "stay", "accommodation") -> 2
        display == "自然" || name in setOf("nature", "park") -> 3
        display == "文化" || name in setOf("culture", "museum") -> 4
        display == "购物" || name in setOf("shopping", "shop") -> 5
        display == "交通" || name in setOf("transport", "transportation") -> 6
        else -> 50
    }
}

fun filterLocalPlaces(
    places: List<LocalPlaceRecord>,
    filter: LocalPlaceFilter,
): List<LocalPlaceRecord> {
    val term = filter.keyword.trim().lowercase()
    return places
        .asSequence()
        .filter { place ->
            val categoryMatch = filter.categoryId == null || place.categoryId == filter.categoryId
            val visitedMatch = when (filter.visitedFilter) {
                LocalVisitedFilter.ALL -> true
                LocalVisitedFilter.VISITED -> place.isVisited
                LocalVisitedFilter.UNVISITED -> !place.isVisited
            }
            val favoriteMatch = !filter.favoritesOnly || place.isFavorite
            val keywordMatch = term.isEmpty() ||
                place.name.lowercase().contains(term) ||
                (place.description?.lowercase()?.contains(term) == true) ||
                (place.address?.lowercase()?.contains(term) == true)
            categoryMatch && visitedMatch && favoriteMatch && keywordMatch
        }
        .sortedWith(
            compareByDescending<LocalPlaceRecord> { it.updatedAt }
                .thenBy { it.id },
        )
        .toList()
}

fun LocalPlaceRecord.toEditorDraft(): LocalPlaceEditorDraft = LocalPlaceEditorDraft(
    id = id,
    name = name,
    categoryId = categoryId,
    address = address.orEmpty(),
    latitudeText = latitude?.toString().orEmpty(),
    longitudeText = longitude?.toString().orEmpty(),
    adcode = adcode,
    ratingText = rating?.toString().orEmpty(),
    description = description.orEmpty(),
    isVisited = isVisited,
    isFavorite = isFavorite,
    isNew = false,
)

fun isValidSixDigitAdcode(value: String?): Boolean =
    value != null && value.length == 6 && value.all { it in '0'..'9' }

fun applyPoiSelection(
    draft: LocalPlaceEditorDraft,
    name: String,
    address: String?,
    latitude: Double,
    longitude: Double,
    adcode: String?,
): LocalPlaceEditorDraft = draft.copy(
    name = name.trim().ifEmpty { draft.name },
    address = address?.trim()?.takeIf { it.isNotEmpty() } ?: draft.address,
    latitudeText = latitude.toString(),
    longitudeText = longitude.toString(),
    adcode = adcode?.trim()?.takeIf(::isValidSixDigitAdcode),
)

fun applyReverseGeocode(
    draft: LocalPlaceEditorDraft,
    displayName: String,
    adcode: String?,
): LocalPlaceEditorDraft = draft.copy(
    address = displayName.trim().ifEmpty { draft.address },
    adcode = adcode?.trim()?.takeIf(::isValidSixDigitAdcode) ?: draft.adcode,
)

fun LocalPlaceEditorDraft.withManualLatitude(value: String): LocalPlaceEditorDraft =
    if (value == latitudeText) this else copy(latitudeText = value, adcode = null)

fun LocalPlaceEditorDraft.withManualLongitude(value: String): LocalPlaceEditorDraft =
    if (value == longitudeText) this else copy(longitudeText = value, adcode = null)

fun LocalPlaceEditorDraft.matchesCoordinates(
    latitude: Double,
    longitude: Double,
    epsilon: Double = 1e-6,
): Boolean {
    if (!latitude.isFinite() || !longitude.isFinite()) return false
    val currentLat = latitudeText.trim().toDoubleOrNull()?.takeIf { it.isFinite() } ?: return false
    val currentLng = longitudeText.trim().toDoubleOrNull()?.takeIf { it.isFinite() } ?: return false
    return abs(currentLat - latitude) <= epsilon && abs(currentLng - longitude) <= epsilon
}

fun LocalPlaceEditorDraft.validate(): LocalPlaceDraftValidation {
    val cleanName = name.trim()
    val nameError = if (cleanName.isEmpty()) "请输入地点名称" else null

    val latTrimmed = latitudeText.trim()
    val parsedLat = if (latTrimmed.isEmpty()) null else latTrimmed.toDoubleOrNull()
    val latError = when {
        latTrimmed.isNotEmpty() && (parsedLat == null || !parsedLat.isFinite()) -> "纬度格式无效"
        parsedLat != null && (parsedLat < -90.0 || parsedLat > 90.0) -> "纬度需在 -90 到 90 之间"
        else -> null
    }

    val lonTrimmed = longitudeText.trim()
    val parsedLon = if (lonTrimmed.isEmpty()) null else lonTrimmed.toDoubleOrNull()
    val lonError = when {
        lonTrimmed.isNotEmpty() && (parsedLon == null || !parsedLon.isFinite()) -> "经度格式无效"
        parsedLon != null && (parsedLon < -180.0 || parsedLon > 180.0) -> "经度需在 -180 到 180 之间"
        else -> null
    }

    val ratingTrimmed = ratingText.trim()
    val parsedRating = if (ratingTrimmed.isEmpty()) null else ratingTrimmed.toDoubleOrNull()
    val ratingError = when {
        ratingTrimmed.isNotEmpty() && (parsedRating == null || !parsedRating.isFinite()) -> "评分格式无效"
        parsedRating != null && (parsedRating < 0.0 || parsedRating > 5.0) -> "评分需在 0 到 5 之间"
        else -> null
    }

    if (nameError != null || latError != null || lonError != null || ratingError != null) {
        return LocalPlaceDraftValidation(
            nameError = nameError,
            latitudeError = latError,
            longitudeError = lonError,
            ratingError = ratingError,
            input = null,
        )
    }

    return LocalPlaceDraftValidation(
        input = ValidatedPlaceInput(
            id = id,
            name = cleanName,
            categoryId = categoryId?.trim()?.takeIf { it.isNotEmpty() },
            address = address.trim().takeIf { it.isNotEmpty() },
            latitude = parsedLat,
            longitude = parsedLon,
            adcode = adcode?.trim()?.takeIf(::isValidSixDigitAdcode),
            rating = parsedRating,
            description = description.trim().takeIf { it.isNotEmpty() },
            isVisited = isVisited,
            isFavorite = isFavorite,
        ),
    )
}

fun applyPlaceUpsert(
    current: List<LocalPlaceRecord>,
    saved: LocalPlaceRecord,
): List<LocalPlaceRecord> {
    val remaining = current.filterNot { it.id == saved.id }
    return (remaining + saved).sortedWith(
        compareByDescending<LocalPlaceRecord> { it.updatedAt }.thenBy { it.id },
    )
}

fun applyPlaceDelete(
    current: List<LocalPlaceRecord>,
    locationId: String,
): List<LocalPlaceRecord> = current.filterNot { it.id == locationId }

fun applyFavoriteToggle(
    current: List<LocalPlaceRecord>,
    locationId: String,
    now: Long,
): List<LocalPlaceRecord> = current.map { place ->
    if (place.id == locationId) place.copy(isFavorite = !place.isFavorite, updatedAt = now) else place
}

fun applyVisitedToggle(
    current: List<LocalPlaceRecord>,
    locationId: String,
    now: Long,
): List<LocalPlaceRecord> = current.map { place ->
    if (place.id == locationId) place.copy(isVisited = !place.isVisited, updatedAt = now) else place
}

private val LocalSharePlaceholderUser = UserDetails(
    uuid = "local-offline-user",
    username = "local",
    dateJoined = "2026-01-01T00:00:00Z",
)

fun LocalPlaceRecord.toShareableLocation(
    category: LocalCategoryRecord? = null,
    visits: List<LocalVisitRecord> = emptyList(),
    coverImageUri: String? = null,
): Location {
    val images = coverImageUri?.trim()?.takeIf { it.isNotEmpty() }?.let { uri ->
        listOf(
            ContentImage(
                id = "local-cover-$id",
                image = uri,
                isPrimary = true,
                user = LocalSharePlaceholderUser.uuid,
            ),
        )
    }.orEmpty()

    val mappedVisits = visits.map { visit ->
        Visit(
            id = visit.id,
            location = visit.locationId,
            startDate = visit.startDateMillis?.let(::formatEpochMillisAsIsoDate),
            endDate = visit.endDateMillis?.let(::formatEpochMillisAsIsoDate),
            timezone = visit.timezone,
            notes = visit.notes,
            createdAt = formatEpochMillisAsIsoDate(visit.createdAt),
            updatedAt = formatEpochMillisAsIsoDate(visit.updatedAt),
        )
    }

    return Location(
        id = id,
        name = name,
        description = description,
        rating = rating,
        location = address,
        createdAt = formatEpochMillisAsIsoDate(createdAt),
        updatedAt = formatEpochMillisAsIsoDate(updatedAt),
        images = images,
        longitude = longitude?.toString(),
        latitude = latitude?.toString(),
        visits = mappedVisits,
        isVisited = isVisited,
        category = category?.let {
            Category(
                id = it.id,
                name = it.name,
                displayName = it.displayName,
                icon = it.icon,
                numAdventures = "0",
            )
        },
        user = LocalSharePlaceholderUser,
    )
}

fun LocalPlaceDetail.toShareableLocation(): Location {
    val primaryCover = media.firstOrNull { it.isPrimary }?.resolvedUri
        ?: media.firstOrNull()?.resolvedUri
    return place.toShareableLocation(
        category = category,
        visits = visits,
        coverImageUri = primaryCover,
    )
}

/** Formats epoch millis as YYYY-MM-DD in system local timezone (ZoneId.systemDefault() on JVM/Android). */
fun formatEpochMillisAsIsoDate(epochMillis: Long): String =
    formatEpochMillisAsIsoDate(epochMillis, TimeZone.currentSystemDefault())

/** Formats epoch millis as YYYY-MM-DD in the given [timeZone]. */
@OptIn(ExperimentalTime::class)
fun formatEpochMillisAsIsoDate(
    epochMillis: Long,
    timeZone: TimeZone,
): String {
    if (epochMillis == 0L) return "1970-01-01"
    return Instant.fromEpochMilliseconds(epochMillis)
        .toLocalDateTime(timeZone)
        .date
        .toString()
}

/** Parses YYYY-MM-DD as start-of-day epoch millis in system local timezone (ZoneId.systemDefault() on JVM/Android). */
fun parseIsoDateToEpochMillis(isoDate: String): Long? =
    parseIsoDateToEpochMillis(isoDate, TimeZone.currentSystemDefault())

/** Parses YYYY-MM-DD as start-of-day epoch millis in the given [timeZone]. */
@OptIn(ExperimentalTime::class)
fun parseIsoDateToEpochMillis(
    isoDate: String,
    timeZone: TimeZone,
): Long? {
    val parts = isoDate.trim().split('-')
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    if (year !in 1970..2999 || month !in 1..12 || day !in 1..31) return null
    val maxDay = when (month) {
        2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    if (day > maxDay) return null
    return LocalDate(year, month, day)
        .atStartOfDayIn(timeZone)
        .toEpochMilliseconds()
}
