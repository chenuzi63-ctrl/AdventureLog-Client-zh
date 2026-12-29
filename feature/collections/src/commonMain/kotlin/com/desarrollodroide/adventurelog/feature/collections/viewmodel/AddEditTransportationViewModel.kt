package com.desarrollodroide.adventurelog.feature.collections.viewmodel

import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportDates
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionDetailUseCase
import com.desarrollodroide.adventurelog.core.network.datasource.AdventureLogNetwork
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UpdateTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UploadImageUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SearchLocationsUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.GeocodeSearchResult
import com.desarrollodroide.adventurelog.core.model.Transportation
import com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditTransportation.data.TransportationFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageType
import com.desarrollodroide.adventurelog.feature.ui.util.ImageBytesProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatformTools

data class PendingTransportationFile(
    val uri: String,
    val name: String,
    val read: suspend () -> ByteArray,
)

data class AddEditTransportationUiState(
    val files: List<PendingTransportationFile> = emptyList(),
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
    val existingTransportation: Transportation? = null,
    val existingChinaExt: ChinaTripExtData.Transportation? = null,
    val chinaExtLoaded: Boolean = false,
    val transportationTypes: List<String> = TransportationFormData.getDefaultTransportationTypes(),
    val locationSearchResults: List<GeocodeSearchResult> = emptyList(),
    val isSearchingLocation: Boolean = false,
    /** The collection's own dates, for "Constrain to collection dates"; null when it has none. */
    val collectionStart: String? = null,
    val collectionEnd: String? = null
)

class AddEditTransportationViewModel(
    private val createTransportationUseCase: CreateTransportationUseCase,
    private val updateTransportationUseCase: UpdateTransportationUseCase,
    private val getTransportationUseCase: GetTransportationUseCase,
    private val searchLocationsUseCase: SearchLocationsUseCase,
    private val getCollectionDetailUseCase: GetCollectionDetailUseCase,
    private val transportationId: String? = null,
    private val existingTransportation: Transportation? = null,
    // Transportations belong to a collection; created without one they are orphaned and never
    // appear in the collection detail screen.
    private val collectionId: String? = null,
    private val chinaRepository: ChinaRepository? = null,
    private val networkOverride: AdventureLogNetwork? = null,
    private val uploadImageUseCaseOverride: UploadImageUseCase? = null,
    private val imageBytesProviderOverride: ImageBytesProvider? = null,
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(AddEditTransportationUiState())
    val uiState: StateFlow<AddEditTransportationUiState> = _uiState.asStateFlow()

    private var isSavingTransportation = false
    private var savedId = transportationId
    private val network: AdventureLogNetwork by lazy {
        networkOverride ?: KoinPlatformTools.defaultContext().get().get()
    }

    fun changeFiles(files: List<PendingTransportationFile>) {
        if (!isSavingTransportation) {
            _uiState.value = _uiState.value.copy(files = files.distinctBy { it.uri })
        }
    }

    private val uploadedImageUris = mutableSetOf<String>()

    // Kept lazy so existing Koin definitions and lightweight ViewModel tests stay source-compatible.
    private val uploadImageUseCase: UploadImageUseCase by lazy {
        uploadImageUseCaseOverride ?: KoinPlatformTools.defaultContext().get().get()
    }
    private val imageBytesProvider: ImageBytesProvider by lazy {
        imageBytesProviderOverride ?: KoinPlatformTools.defaultContext().get().get()
    }
    
    init {
        if (transportationId != null) {
            // Always from the server, never the copy carried in the route: saving that copy put
            // back every field as it was when the collection was opened (measured).
            loadTransportation(transportationId)
        } else if (existingTransportation != null) {
            _uiState.value = _uiState.value.copy(
                existingTransportation = existingTransportation,
                chinaExtLoaded = true,
            )
        } else {
            _uiState.value = _uiState.value.copy(chinaExtLoaded = true)
        }
        collectionId?.takeIf { it.isNotBlank() }?.let(::loadCollectionDates)
    }

    /**
     * "Constrain to collection dates" was a switch that nothing read. The web limits the
     * pickers to the collection's dates, so the form needs them.
     */
    private fun loadCollectionDates(id: String) {
        viewModelScope.launch {
            val collection = (getCollectionDetailUseCase(id) as? Either.Right)?.value ?: return@launch
            _uiState.value = _uiState.value.copy(
                collectionStart = collection.startDate?.takeIf { it.isNotBlank() },
                collectionEnd = collection.endDate?.takeIf { it.isNotBlank() }
            )
        }
    }

    fun retryLoad() {
        transportationId?.let(::loadTransportation)
    }
    
    private fun loadTransportation(transportationId: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, chinaExtLoaded = false)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            when (val result = getTransportationUseCase(transportationId)) {
                is Either.Left -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        chinaExtLoaded = true,
                        errorMessage = "加载交通记录失败：${result.value}"
                    )
                }
                is Either.Right -> {
                    val chinaExt = (chinaRepository?.getTripExt(
                        kind = ChinaTripExtKind.TRANSPORTATION,
                        id = transportationId,
                    ) as? Either.Right)?.value?.data as? ChinaTripExtData.Transportation
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        existingTransportation = result.value,
                        existingChinaExt = chinaExt,
                        chinaExtLoaded = true,
                    )
                    result.value.collection?.takeIf { it.isNotBlank() }?.let(::loadCollectionDates)
                }
            }
        }
    }
    
    fun saveTransportation(formData: TransportationFormData) {
        // The form let an arrival before the departure through, and the server kept it.
        if (TransportDates.arrivesBeforeDeparting(formData.departureDate, formData.arrivalDate)) {
            _uiState.value = _uiState.value.copy(errorMessage = "到达时间不能早于出发时间。")
            return
        }
        if (isSavingTransportation) return
        isSavingTransportation = true
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
            // Convert ImageFormData to List<String> (only URLs)
            val imageUrls = formData.images
                .filter { it.type == ImageType.URL }
                .map { it.uri }
            
            val codeToSave = if (formData.chinaMode.showsCode) formData.flightNumber.trim() else ""
            val currentId = savedId
            val result = if (currentId != null) {
                updateTransportationUseCase(
                    transportationId = currentId,
                    name = formData.name,
                    type = formData.type,
                    description = formData.description,
                    rating = formData.rating.toDouble(),
                    link = formData.link,
                    fromLocation = formData.fromLocation,
                    toLocation = formData.toLocation,
                    departureDate = formData.departureDate,
                    arrivalDate = formData.arrivalDate,
                    departureTimezone = formData.departureTimezone,
                    arrivalTimezone = formData.arrivalTimezone,
                    flightNumber = codeToSave,
                    distance = formData.distance,
                    originLatitude = formData.originLatitude,
                    originLongitude = formData.originLongitude,
                    destinationLatitude = formData.destinationLatitude,
                    destinationLongitude = formData.destinationLongitude,
                    isPublic = formData.isPublic,
                    images = imageUrls,
                    attachments = formData.attachments
                )
            } else {
                createTransportationUseCase(
                    name = formData.name,
                    type = formData.type,
                    description = formData.description,
                    rating = formData.rating.toDouble(),
                    link = formData.link,
                    fromLocation = formData.fromLocation,
                    toLocation = formData.toLocation,
                    departureDate = formData.departureDate,
                    arrivalDate = formData.arrivalDate,
                    departureTimezone = formData.departureTimezone,
                    arrivalTimezone = formData.arrivalTimezone,
                    flightNumber = codeToSave,
                    distance = formData.distance,
                    originLatitude = formData.originLatitude,
                    originLongitude = formData.originLongitude,
                    destinationLatitude = formData.destinationLatitude,
                    destinationLongitude = formData.destinationLongitude,
                    isPublic = formData.isPublic,
                    images = imageUrls,
                    attachments = formData.attachments,
                    collectionId = collectionId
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
                    val savedTransportation = result.value
                    savedId = savedTransportation.id
                    var extFailed = false
                    val repo = chinaRepository
                    if (repo != null) {
                        val extPayload = formData.toChinaTransportationExtData(_uiState.value.existingChinaExt)
                        when (val extResult = repo.patchTripExt(
                            kind = ChinaTripExtKind.TRANSPORTATION,
                            id = savedTransportation.id,
                            data = extPayload,
                        )) {
                            is Either.Left -> {
                                extFailed = true
                            }
                            is Either.Right -> {
                                _uiState.value = _uiState.value.copy(
                                    existingChinaExt = extResult.value.data as? ChinaTripExtData.Transportation,
                                )
                            }
                        }
                    }
                    uploadMedia(
                        transportationId = savedTransportation.id,
                        images = formData.images,
                        extFailed = extFailed,
                    )
                }
            }
            } finally {
                isSavingTransportation = false
                if (_uiState.value.isLoading) {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            }
        }
    }

    /** Retry only pending files and photos without recreating the transportation. */
    private suspend fun uploadMedia(
        transportationId: String,
        images: List<ImageFormData>,
        extFailed: Boolean = false,
    ) {
        val pendingImages = images.filter {
            it.type == ImageType.LOCAL_FILE && it.serverId == null && it.uri !in uploadedImageUris
        }
        val hadPendingMedia = pendingImages.isNotEmpty() || _uiState.value.files.isNotEmpty()
        var failedUploads = 0

        for (image in pendingImages) {
            try {
                val bytes = imageBytesProvider.getImageBytes(image.uri)
                val fileName = imageBytesProvider.getFileName(image.uri)
                val result = bytes?.let {
                    uploadImageUseCase(
                        contentType = "transportation",
                        objectId = transportationId,
                        imageBytes = it,
                        fileName = fileName,
                    )
                }
                if (result is Either.Right) {
                    uploadedImageUris += image.uri
                } else {
                    failedUploads++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failedUploads++
            }
        }

        for (file in _uiState.value.files) {
            try {
                network.uploadAttachment("transportation", transportationId, file.read(), file.name)
                _uiState.value = _uiState.value.copy(files = _uiState.value.files - file)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Leave failed files selected for retry.
            }
        }
        val failedFiles = _uiState.value.files.size
        val failed = listOfNotNull(
            "$failedUploads 张图片".takeIf { failedUploads > 0 },
            "$failedFiles 个附件".takeIf { failedFiles > 0 },
        ).joinToString("、")
        _uiState.value = when {
            !extFailed && failed.isEmpty() -> {
                _uiState.value.copy(isLoading = false, isSaved = true, errorMessage = null)
            }
            extFailed && failed.isEmpty() -> {
                val savedLabel = if (hadPendingMedia) "交通主体与媒体已保存" else "交通主体已保存"
                _uiState.value.copy(
                    isLoading = false,
                    isSaved = false,
                    errorMessage = "$savedLabel，但国内扩展信息未同步，请重试。",
                )
            }
            extFailed -> {
                _uiState.value.copy(
                    isLoading = false,
                    isSaved = false,
                    errorMessage = "交通主体已保存，但国内扩展信息未同步，且有 $failed 上传失败。请检查文件和网络后重试。",
                )
            }
            else -> {
                _uiState.value.copy(
                    isLoading = false,
                    isSaved = false,
                    errorMessage = "交通已保存，但有 $failed 上传失败。请检查文件和网络后重试。",
                )
            }
        }
    }
    
    /**
     * The search field calls this on every keystroke. Each call used to start its own request and
     * whichever answered last won, so "Valencia" showed the results for "Valen" and "Madrid Atocha"
     * said "No results found" because "Madrid A" took five seconds. Only the latest
     * query is kept: the previous one is cancelled, and nothing is sent until typing pauses.
     */
    private var searchJob: Job? = null

    fun searchLocations(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(
                locationSearchResults = emptyList(),
                isSearchingLocation = false
            )
            return
        }
        
        // Searching from the first keystroke: during the pause the modal would otherwise say
        // "No results found" for a query that was never sent.
        _uiState.value = _uiState.value.copy(
            isSearchingLocation = true,
            errorMessage = null
        )
        searchJob = viewModelScope.launch {
            delay(LOCATION_SEARCH_DEBOUNCE_MS)
            
            when (val result = searchLocationsUseCase(query)) {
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
                        locationSearchResults = result.value
                    )
                }
            }
        }
    }
    
    fun clearLocationSearch() {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            locationSearchResults = emptyList(),
            isSearchingLocation = false
        )
    }
    
    fun clearSavedState() {
        _uiState.value = _uiState.value.copy(isSaved = false)
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

internal const val LOCATION_SEARCH_DEBOUNCE_MS = 300L
