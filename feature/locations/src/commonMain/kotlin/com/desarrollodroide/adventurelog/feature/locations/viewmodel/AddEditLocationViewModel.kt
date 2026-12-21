package com.desarrollodroide.adventurelog.feature.locations.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UpdateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetLocationUseCase
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.LocationFormData
import com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.visitFormOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import com.desarrollodroide.adventurelog.core.model.ContentImage
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.domain.repository.UserRepository
import com.desarrollodroide.adventurelog.core.model.ChinaPoiCategoryLabels
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.Currencies
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.hasDisplayableFields
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCategoriesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SearchLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ReverseGeocodeUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateCategoryUseCase
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.core.model.ReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationTrailsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationVisitsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationImagesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UploadImageUseCase
import com.desarrollodroide.adventurelog.feature.ui.util.ImageBytesProvider
import com.desarrollodroide.adventurelog.feature.ui.data.ImageType
import kotlin.time.Clock

data class AddEditAdventureUiState(
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
    val categories: List<Category> = emptyList(),
    val existingLocation: Location? = null,
    val existingLocationExt: ChinaTripExtData.Location? = null,
    val chinaExtLoaded: Boolean = false,
    val locationSearchResults: List<GeocodeSearchResult> = emptyList(),
    val locationSearchCity: String = "",
    val locationSearchDegraded: Boolean = false,
    val locationSearchDegradedMessage: String? = null,
    val isSearchingLocation: Boolean = false,
    val reverseGeocodeResult: ReverseGeocodeResult? = null,
    val uploadingImagesCount: Int = 0,
    val totalImagesToUpload: Int = 0,
    val isSavingLocation: Boolean = false,
    /** Editing: the place could not be loaded from the server, so there is no form to show. */
    val loadError: String? = null
)

class AddEditAdventureViewModel(
    private val createLocationUseCase: CreateLocationUseCase,
    private val updateLocationUseCase: UpdateLocationUseCase,
    private val getLocationUseCase: GetLocationUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val searchLocationsUseCase: SearchLocationsUseCase,
    private val reverseGeocodeUseCase: ReverseGeocodeUseCase,
    private val createCategoryUseCase: CreateCategoryUseCase,
    private val uploadImageUseCase: UploadImageUseCase,
    private val syncLocationVisitsUseCase: SyncLocationVisitsUseCase,
    private val syncLocationTrailsUseCase: SyncLocationTrailsUseCase,
    private val syncLocationImagesUseCase: SyncLocationImagesUseCase,
    private val imageBytesProvider: ImageBytesProvider,
    private val userRepository: UserRepository,
    private val adventureId: String? = null,
    private val existingLocation: Location? = null,
    private val chinaRepository: ChinaRepository? = null,
    private val currentTimeMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(AddEditAdventureUiState())
    val uiState: StateFlow<AddEditAdventureUiState> = _uiState.asStateFlow()

    /** 国内版不再继承账号的旧币种配置。 */
    val defaultCurrency: String
        get() = Currencies.DEFAULT
    
    init {
        loadCategories()
        if (adventureId != null) {
            // The form is filled from the server, not from the copy the list handed over: saving
            // that copy put back every field as the list had loaded it, over a description changed
            // on the web in the meantime (measured).
            loadAdventure(adventureId)
        } else if (existingLocation != null) {
            _uiState.value = _uiState.value.copy(existingLocation = existingLocation, chinaExtLoaded = true)
        } else {
            _uiState.value = _uiState.value.copy(chinaExtLoaded = true)
        }
    }

    fun retryLoad() {
        adventureId?.let(::loadAdventure)
    }
    
    private fun loadAdventure(adventureId: String) {
        // Set before the coroutine starts, so the screen never shows an empty form in between.
        _uiState.value = _uiState.value.copy(isLoading = true, loadError = null, chinaExtLoaded = false)
        viewModelScope.launch {
            when (val result = getLocationUseCase(adventureId, fromServer = true)) {
                is Either.Left -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        chinaExtLoaded = true,
                        loadError = result.value
                    )
                }
                is Either.Right -> {
                    val chinaExt = (chinaRepository?.getTripExt(
                        kind = ChinaTripExtKind.LOCATION,
                        id = adventureId,
                    ) as? Either.Right)?.value?.data as? ChinaTripExtData.Location
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        existingLocation = result.value,
                        existingLocationExt = chinaExt,
                        chinaExtLoaded = true,
                    )
                }
            }
        }
    }
    
    private fun loadCategories() {
        viewModelScope.launch {
            when (val result = getCategoriesUseCase()) {
                is Either.Left -> {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = result.value
                    )
                }
                is Either.Right -> {
                    _uiState.value = _uiState.value.copy(
                        categories = result.value
                    )
                }
            }
        }
    }
    
    /**
     * The place a Create in this form has already made. Set, a later Save updates it: a photo that
     * failed to upload left the form open, and Create again would have posted a second place.
     */
    private var createdLocationId: String? = null
    private var createdVisitsSynced = false
    private var createdTrailsSynced = false
    private val uploadedImageUris = mutableSetOf<String>()

    /**
     * [intoCollectionId]: the trip a new place was started from. The trip card's "Add a place"
     * opened a blank form and the place landed in no trip at all.
     */
    fun saveLocation(formData: LocationFormData, intoCollectionId: String? = null) {
        // One save at a time: a double tap on Create made two places (measured).
        if (_uiState.value.isSavingLocation) return
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            isSavingLocation = true,
            errorMessage = null
        )
        viewModelScope.launch {
            try {
                save(formData, intoCollectionId)
            } finally {
                _uiState.value = _uiState.value.copy(isSavingLocation = false)
            }
        }
    }

    private suspend fun save(formData: LocationFormData, intoCollectionId: String?) {
            val targetId = adventureId ?: createdLocationId
            val retryOfCreate = adventureId == null && createdLocationId != null
            val result = if (targetId != null) {
                updateLocationUseCase(
                    locationId = targetId,
                    name = formData.name,
                    description = formData.description,
                    category = formData.category,
                    rating = formData.rating.toDouble(),
                    link = formData.link,
                    location = formData.location,
                    latitude = formData.latitude,
                    longitude = formData.longitude,
                    isPublic = formData.isPublic,
                    tags = formData.tags,
                    price = formData.price.toDoubleOrNull(),
                    priceCurrency = Currencies.DEFAULT
                )
            } else {
                val category = formData.category
                if (category == null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "请选择分类"
                    )
                    return
                }
                
                createLocationUseCase(
                    name = formData.name,
                    description = formData.description,
                    category = category,
                    rating = formData.rating.toDouble(),
                    link = formData.link,
                    location = formData.location,
                    latitude = formData.latitude,
                    longitude = formData.longitude,
                    isPublic = formData.isPublic,
                    tags = formData.tags,
                    visits = formData.visits,
                    price = formData.price.toDoubleOrNull(),
                    priceCurrency = Currencies.DEFAULT,
                    collectionIds = listOfNotNull(intoCollectionId?.takeIf { it.isNotBlank() })
                )
            }
            
            when (result) {
                is Either.Left -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.value
                    )
                }
                is Either.Right -> {
                    val createdLocation = result.value
                    if (adventureId == null) createdLocationId = createdLocation.id

                    // Visits and trails need the id of a location that did not exist before Create.
                    // Track them independently: if only one failed, the next Save retries only that
                    // child instead of skipping both (or creating the successful one twice).
                    val existingVisits = _uiState.value.existingLocation?.visits.orEmpty()
                    val visitsResult = if (retryOfCreate && createdVisitsSynced) {
                        Either.Right(Unit)
                    } else {
                        syncLocationVisitsUseCase(
                            locationId = createdLocation.id,
                            existing = existingVisits,
                            edited = formData.visits,
                            original = existingVisits.map(::visitFormOf)
                        )
                    }
                    if (visitsResult is Either.Right) {
                        createdVisitsSynced = true
                    } else if (visitsResult is Either.Left) {
                        _uiState.value = _uiState.value.copy(errorMessage = visitsResult.value)
                    }

                    val trailsResult = if (retryOfCreate && createdTrailsSynced) {
                        Either.Right(Unit)
                    } else {
                        syncLocationTrailsUseCase(
                            locationId = createdLocation.id,
                            existing = _uiState.value.existingLocation?.trails.orEmpty(),
                            edited = formData.trails
                        )
                    }
                    if (trailsResult is Either.Right) {
                        createdTrailsSynced = true
                    } else if (trailsResult is Either.Left) {
                        _uiState.value = _uiState.value.copy(errorMessage = trailsResult.value)
                    }

                    if (visitsResult is Either.Left || trailsResult is Either.Left) {
                        _uiState.value = _uiState.value.copy(isLoading = false, isSaved = false)
                        return
                    }

                    if (adventureId != null) {
                        val imagesResult = syncLocationImagesUseCase(
                            existing = _uiState.value.existingLocation?.images.orEmpty(),
                            keptIds = formData.images.mapNotNull { it.serverId },
                            primaryId = formData.images.firstOrNull { it.isPrimary }?.serverId
                        )
                        if (imagesResult is Either.Left) {
                            _uiState.value = _uiState.value.copy(errorMessage = imagesResult.value)
                        }
                    }

                    val previousExt = _uiState.value.existingLocationExt
                    val repo = chinaRepository
                    if (repo != null && (formData.hasChinaLocationExt() || previousExt?.hasDisplayableFields() == true)) {
                        val extPayload = formData.toChinaLocationExtData(previousExt)
                        when (val extResult = repo.patchTripExt(
                            kind = ChinaTripExtKind.LOCATION,
                            id = createdLocation.id,
                            data = extPayload,
                        )) {
                            is Either.Left -> {
                                _uiState.value = _uiState.value.copy(
                                    isLoading = false,
                                    errorMessage = "地点已保存，但国内预约扩展信息保存失败，请重试。"
                                )
                                return
                            }
                            is Either.Right -> {
                                _uiState.value = _uiState.value.copy(
                                    existingLocationExt = extResult.value.data as? ChinaTripExtData.Location,
                                )
                            }
                        }
                    }

                    // Only photos added in this form are uploaded. Uploading the ones already on
                    // the server again doubled every photo of a public place on each save, and on
                    // a private one the download was refused, holding the form open with "Failed to
                    // read image file" after the place had already saved (measured).
                    val newImages = formData.images.filter { it.serverId == null && it.uri !in uploadedImageUris }
                    if (newImages.isNotEmpty()) {
                        _uiState.value = _uiState.value.copy(
                            totalImagesToUpload = newImages.size,
                            uploadingImagesCount = 0
                        )
                        
                        uploadImages(
                            locationId = createdLocation.id,
                            images = newImages
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSaved = true
                        )
                    }
                }
            }
    }
    
    private suspend fun uploadImages(
        locationId: String,
        images: List<com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData>
    ) {
        var uploadedCount = 0
        var hasError = false
        
        for (image in images) {
            if (hasError) break
            
            val imageBytes = when (image.type) {
                ImageType.LOCAL_FILE -> {
                    imageBytesProvider.getImageBytes(image.uri)
                }
                ImageType.URL -> {
                    imageBytesProvider.downloadImageFromUrl(image.uri)
                }
            }
            
            if (imageBytes == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "读取图片文件失败"
                )
                hasError = true
                break
            }
            
            val fileName = when (image.type) {
                ImageType.LOCAL_FILE -> imageBytesProvider.getFileName(image.uri)
                ImageType.URL -> webPhotoFileName(image.uri)
            }
            
            when (val upload = uploadImageUseCase(
                contentType = "location",
                objectId = locationId,
                imageBytes = imageBytes,
                fileName = fileName
            )) {
                is Either.Left -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "上传图片失败：$fileName"
                    )
                    hasError = true
                }
                is Either.Right -> {
                    uploadedImageUris += image.uri
                    uploadedCount++
                    _uiState.value = _uiState.value.copy(
                        uploadingImagesCount = uploadedCount
                    )
                    if (image.isPrimary) makePrimary(upload.value)
                }
            }
        }
        
        if (!hasError) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isSaved = true,
                uploadingImagesCount = 0,
                totalImagesToUpload = 0
            )
        }
    }
    
    /** The server saves every new photo as an ordinary one, so the one badged "Primary" is asked for. */
    private suspend fun makePrimary(saved: ContentImage?) {
        val result = if (saved == null) Either.Left("地点已保存，但设置封面图片失败。")
        else syncLocationImagesUseCase(existing = listOf(saved), keptIds = listOf(saved.id), primaryId = saved.id)
        // The place and the photo are saved: a warning, as for the visits.
        if (result is Either.Left) _uiState.value = _uiState.value.copy(errorMessage = result.value)
    }

    fun clearSavedState() {
        _uiState.value = _uiState.value.copy(isSaved = false)
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
    
    /**
     * Called on every keystroke. Each call used to start its own request and whichever answered last
     * won, so "Valencia" showed the results for "Valen". Only the latest query is kept:
     * the previous one is cancelled, and nothing is sent until typing pauses.
     */
    private data class LocationSearchKey(val query: String, val city: String?)
    private data class CachedLocationSearch(
        val key: LocationSearchKey,
        val results: List<GeocodeSearchResult>,
        val degraded: Boolean,
        val degradedMessage: String?,
        val succeededAt: Long,
    )

    private var searchJob: Job? = null
    private var lastSuccessfulLocationSearch: CachedLocationSearch? = null

    fun updateSearchCity(city: String) {
        _uiState.value = _uiState.value.copy(locationSearchCity = city)
    }

    fun searchLocations(query: String, city: String? = null) {
        searchLocations(query = query, city = city, debounce = true)
    }

    /** A keyboard/search-button request cancels the pending automatic one and runs immediately. */
    fun searchLocationsNow(query: String, city: String? = null) {
        searchLocations(query = query, city = city, debounce = false)
    }

    private fun searchLocations(query: String, city: String?, debounce: Boolean) {
        searchJob?.cancel()
        val trimmedQuery = query.trim()
        val effectiveCity = (city ?: _uiState.value.locationSearchCity).trim().takeIf { it.isNotEmpty() }
        if (city != null) {
            _uiState.value = _uiState.value.copy(locationSearchCity = city)
        }
        if (trimmedQuery.length < MIN_LOCATION_SEARCH_QUERY_LENGTH) {
            _uiState.value = _uiState.value.copy(
                locationSearchResults = emptyList(),
                locationSearchDegraded = false,
                locationSearchDegradedMessage = null,
                isSearchingLocation = false
            )
            return
        }

        val key = LocationSearchKey(trimmedQuery, effectiveCity)
        if (chinaRepository != null) {
            val cached = lastSuccessfulLocationSearch?.takeIf {
                it.key == key && (currentTimeMillis() - it.succeededAt) in 0..LOCATION_SEARCH_CACHE_TTL_MS
            }
            if (cached != null) {
                _uiState.value = _uiState.value.copy(
                    isSearchingLocation = false,
                    locationSearchResults = cached.results,
                    locationSearchDegraded = cached.degraded,
                    locationSearchDegradedMessage = cached.degradedMessage,
                    errorMessage = null,
                )
                return
            }
        }

        // The only debounce lives here. The UI calls this on every edit and uses the immediate
        // variant for an explicit Search action.
        _uiState.value = _uiState.value.copy(
            isSearchingLocation = true,
            errorMessage = null
        )
        searchJob = viewModelScope.launch {
            if (debounce) delay(LOCATION_SEARCH_DEBOUNCE_MS)

            try {
                if (chinaRepository != null) {
                    when (val result = chinaRepository.searchPoi(query = trimmedQuery, city = effectiveCity)) {
                        is Either.Left -> {
                            _uiState.value = _uiState.value.copy(
                                isSearchingLocation = false,
                                locationSearchResults = emptyList(),
                                locationSearchDegraded = false,
                                locationSearchDegradedMessage = null,
                                errorMessage = "地点搜索暂不可用，请稍后重试"
                            )
                        }
                        is Either.Right -> {
                            val response = result.value
                            val mapped = response.results.map { item ->
                                GeocodeSearchResult(
                                    latitude = item.lat.toString(),
                                    longitude = item.lon.toString(),
                                    name = item.name,
                                    displayName = item.displayName,
                                    type = item.types,
                                    category = item.category,
                                    addressType = item.id,
                                    poweredBy = item.provider
                                )
                            }
                            val degradedMessage = if (response.degraded) {
                                response.message?.takeIf { it.isNotBlank() }
                                    ?: ChinaPoiCategoryLabels.DEFAULT_DEGRADED_MESSAGE
                            } else {
                                null
                            }
                            lastSuccessfulLocationSearch = CachedLocationSearch(
                                key = key,
                                results = mapped,
                                degraded = response.degraded,
                                degradedMessage = degradedMessage,
                                succeededAt = currentTimeMillis(),
                            )
                            _uiState.value = _uiState.value.copy(
                                isSearchingLocation = false,
                                locationSearchResults = mapped,
                                locationSearchDegraded = response.degraded,
                                locationSearchDegradedMessage = degradedMessage
                            )
                        }
                    }
                } else {
                    when (val result = searchLocationsUseCase(trimmedQuery)) {
                        is Either.Left -> {
                            _uiState.value = _uiState.value.copy(
                                isSearchingLocation = false,
                                locationSearchResults = emptyList(),
                                errorMessage = result.value
                            )
                        }
                        is Either.Right -> {
                            _uiState.value = _uiState.value.copy(
                                isSearchingLocation = false,
                                locationSearchResults = result.value,
                                locationSearchDegraded = false,
                                locationSearchDegradedMessage = null
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                // A newer query took over and owns the state now; clearing it here would wipe
                // what the newer search shows.
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSearchingLocation = false,
                    locationSearchResults = emptyList(),
                    locationSearchDegraded = false,
                    locationSearchDegradedMessage = null,
                    errorMessage = e.message ?: "搜索失败"
                )
            }
        }
    }
    
    fun clearLocationSearch() {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            locationSearchResults = emptyList(),
            locationSearchDegraded = false,
            locationSearchDegradedMessage = null,
            isSearchingLocation = false
        )
    }
    
    fun reverseGeocode(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            if (chinaRepository != null) {
                when (val result = chinaRepository.reverseGeocode(lat = latitude, lon = longitude)) {
                    is Either.Left -> {
                        _uiState.value = _uiState.value.copy(
                            errorMessage = "地址解析失败，请稍后重试"
                        )
                    }
                    is Either.Right -> {
                        val value = result.value
                        _uiState.value = _uiState.value.copy(
                            reverseGeocodeResult = ReverseGeocodeResult(
                                region = value.province,
                                displayName = value.displayName,
                                city = value.city,
                                locationName = value.district ?: value.street,
                            )
                        )
                    }
                }
            } else {
                when (val result = reverseGeocodeUseCase(latitude, longitude)) {
                    is Either.Left -> {
                        _uiState.value = _uiState.value.copy(
                            errorMessage = result.value
                        )
                    }
                    is Either.Right -> {
                        _uiState.value = _uiState.value.copy(
                            reverseGeocodeResult = result.value
                        )
                    }
                }
            }
        }
    }
    
    fun createCategory(name: String, icon: String) {
        viewModelScope.launch {
            when (val result = createCategoryUseCase(
                name = name.lowercase().replace(" ", "_"),
                displayName = name,
                icon = icon
            )) {
                is Either.Left -> {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "创建分类失败：${result.value}"
                    )
                }
                is Either.Right -> {
                    loadCategories()
                }
            }
        }
    }
}

internal const val LOCATION_SEARCH_DEBOUNCE_MS = 300L
internal const val LOCATION_SEARCH_CACHE_TTL_MS = 5 * 60 * 1000L
internal const val MIN_LOCATION_SEARCH_QUERY_LENGTH = 2

/**
 * The name a photo from a link is uploaded under: the link's last segment without its query or
 * fragment, which Wikipedia's thumbnails always carry ("…jpg?utm_source=…") and the server refused
 * as a file it could not read a type from. A segment with no extension is taken to be a JPEG.
 */
internal fun webPhotoFileName(url: String): String {
    val lastSegment = url.substringBefore('#').substringBefore('?').substringAfterLast('/')
    return if (lastSegment.contains('.')) lastSegment else "image.jpg"
}
