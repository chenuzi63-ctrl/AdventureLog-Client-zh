package com.desarrollodroide.adventurelog.feature.collections.viewmodel

import com.desarrollodroide.adventurelog.core.model.ItineraryPosition
import com.desarrollodroide.adventurelog.core.domain.usecase.itineraryMessage
import com.desarrollodroide.adventurelog.feature.collections.ui.state.itinerary
import com.desarrollodroide.adventurelog.core.domain.usecase.DuplicateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetShareImageUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.RemoveLocationFromCollectionUseCase
import com.desarrollodroide.adventurelog.core.model.toSafeFileName
import com.desarrollodroide.adventurelog.feature.ui.util.PlatformFiles
import com.desarrollodroide.adventurelog.core.model.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.ChinaRepositoryImpl
import com.desarrollodroide.adventurelog.core.data.CollectionsRepositoryImpl
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.domain.usecase.CANT_REACH_SERVER
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCollectionDetailUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteTransportationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ObserveCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetAllCollectionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UpdateLocationCollectionsUseCase
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionTab
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.flow.SharingStarted
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteChecklistUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteLodgingUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteNoteUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.AddItineraryEntryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.AutoGenerateItineraryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.DeleteItineraryEntryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ReorderItineraryEntriesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SaveChecklistUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaBudgetMoney
import com.desarrollodroide.adventurelog.core.model.ChinaExpenseCategory
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.ItineraryItemKind
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripBudgetUpdateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.core.model.TripExpenseCreateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpenseUpdateRequest
import com.desarrollodroide.adventurelog.core.model.hasDisplayableFields
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionBudgetUiState
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionChinaExtMap
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionWeatherUiState
import com.desarrollodroide.adventurelog.feature.collections.ui.state.PackingTemplateSheetUiState
import com.desarrollodroide.adventurelog.feature.collections.ui.state.appendPackingTemplateItems
import com.desarrollodroide.adventurelog.feature.collections.ui.state.computeWeatherOutOfRangeTip
import com.desarrollodroide.adventurelog.feature.collections.ui.state.resolveDestinationWeatherQuery
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private const val EXT_CACHE_TTL_MS = 60_000L
private const val EXT_MAX_CONCURRENCY = 3

data class CollectionDetailUiState(
    val collection: Collection? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isOfflineFallback: Boolean = false,
)

sealed class DeleteState {
    data object Idle : DeleteState()
    data object Loading : DeleteState()
    data class Success(val message: String) : DeleteState()
    data class Error(val message: String) : DeleteState()
}

/**
 * The day the itinerary item picker is adding to.
 *
 * A null [date] is the trip-context bucket. [label] is what the sheet calls that day - the day's
 * own name where it has one, "Day 5" where it has not - because "Add to 2025-09-16" is the
 * database's way of saying it, not a person's.
 */
data class ItineraryTarget(val date: String?, val label: String)

sealed class UpdateCollectionsState {
    data object Idle : UpdateCollectionsState()
    data object Loading : UpdateCollectionsState()
    data object Success : UpdateCollectionsState()
    data class Error(val message: String) : UpdateCollectionsState()
}

class CollectionDetailViewModel(
    private val getCollectionDetailUseCase: GetCollectionDetailUseCase,
    private val deleteLocationUseCase: DeleteLocationUseCase,
    private val deleteTransportationUseCase: DeleteTransportationUseCase,
    private val updateLocationCollectionsUseCase: UpdateLocationCollectionsUseCase,
    private val observeCollectionsUseCase: ObserveCollectionsUseCase,
    private val getAllCollectionsUseCase: GetAllCollectionsUseCase,
    private val deleteNoteUseCase: DeleteNoteUseCase,
    private val deleteChecklistUseCase: DeleteChecklistUseCase,
    private val deleteLodgingUseCase: DeleteLodgingUseCase,
    private val autoGenerateItineraryUseCase: AutoGenerateItineraryUseCase,
    private val addItineraryEntryUseCase: AddItineraryEntryUseCase,
    private val deleteItineraryEntryUseCase: DeleteItineraryEntryUseCase,
    private val reorderItineraryEntriesUseCase: ReorderItineraryEntriesUseCase,
    private val duplicateLocationUseCase: DuplicateLocationUseCase,
    private val getShareImageUseCase: GetShareImageUseCase,
    private val removeLocationFromCollectionUseCase: RemoveLocationFromCollectionUseCase,
    private val platformFiles: PlatformFiles,
    private val chinaRepository: ChinaRepository? = null,
    private val saveChecklistUseCase: SaveChecklistUseCase? = null,
    private val todayProvider: () -> LocalDate = ::defaultChinaToday,
    private val snapshotCache: OfflineSnapshotCache? = null,
    private val currentTimeMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {

    /** The outcome of a place card's action, for the snackbar. */
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val isOfflineMode: Boolean
        get() = _uiState.value.isOfflineFallback || _budgetState.value.isOfflineFallback

    fun notifyOfflineWriteBlocked(): Boolean {
        if (!isOfflineMode) return false
        _actionMessage.value = OFFLINE_WRITE_BLOCKED_MESSAGE
        return true
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    /**
     * Duplicate and Share externally were offered on a place inside a collection and did nothing.
     * The copy is made outside any collection - that is the server's duplicate -
     * so the message says where to find it.
     */
    fun duplicateLocation(location: Location) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _actionMessage.value = when (val result = duplicateLocationUseCase(location.id)) {
                is Either.Left -> mapWriteFailureMessage(result.value)
                is Either.Right -> "已在「地点」中复制为「${result.value.name}」"
            }
        }
    }

    /** The card the server renders, as Places shares it: the server is private, a link would not open. */
    fun shareLocation(location: Location, includeQr: Boolean? = null) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _actionMessage.value = when (val result = getShareImageUseCase(location.id, includeQr = includeQr)) {
                is Either.Left -> mapWriteFailureMessage(result.value)
                is Either.Right ->
                    if (platformFiles.share(result.value, location.name.toSafeFileName(extension = "png"))) null
                    else "当前设备暂无可分享图片的应用。"
            }
        }
    }

    /** Out of this collection only - Delete removes the place everywhere. */
    fun removeFromCollection(location: Location, collectionId: String) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _actionMessage.value = when (val result = removeLocationFromCollectionUseCase(location.id, collectionId)) {
                is Either.Left -> mapWriteFailureMessage(result.value)
                is Either.Right -> {
                    loadCollection(collectionId, force = true)
                    "已将「${location.name}」移出当前行程"
                }
            }
        }
    }
    
    private val _uiState = MutableStateFlow(CollectionDetailUiState(isLoading = true))
    val uiState: StateFlow<CollectionDetailUiState> = _uiState.asStateFlow()
    
    val allCollections: StateFlow<List<UltraSlimCollection>> = observeCollectionsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    
    private val _collectionsLoading = MutableStateFlow(false)
    val collectionsLoading: StateFlow<Boolean> = _collectionsLoading.asStateFlow()
    
    init {
        viewModelScope.launch {
            if (observeCollectionsUseCase().value.isEmpty()) {
                _collectionsLoading.value = true
                try {
                    getAllCollectionsUseCase(forceRefresh = false)
                } finally {
                    _collectionsLoading.value = false
                }
            }
        }
    }
    
    private val _deleteState = MutableStateFlow<DeleteState>(DeleteState.Idle)
    val deleteState: StateFlow<DeleteState> = _deleteState.asStateFlow()
    
    private val _updateCollectionsState = MutableStateFlow<UpdateCollectionsState>(UpdateCollectionsState.Idle)
    val updateCollectionsState: StateFlow<UpdateCollectionsState> = _updateCollectionsState.asStateFlow()
    
    private val _selectedTab = MutableStateFlow(CollectionTab.ALL)
    val selectedTab: StateFlow<CollectionTab> = _selectedTab.asStateFlow()

    private val _selectedView = MutableStateFlow(CollectionView.ITEMS)
    val selectedView: StateFlow<CollectionView> = _selectedView.asStateFlow()

    // ── F2 中国化扩展字段缓存、F4 旅行预算、F5 目的地天气与行前清单模板 ──
    private val _chinaExts = MutableStateFlow(CollectionChinaExtMap())
    val chinaExts: StateFlow<CollectionChinaExtMap> = _chinaExts.asStateFlow()

    private val _budgetState = MutableStateFlow(CollectionBudgetUiState())
    val budgetState: StateFlow<CollectionBudgetUiState> = _budgetState.asStateFlow()

    private val _weatherState = MutableStateFlow(CollectionWeatherUiState())
    val weatherState: StateFlow<CollectionWeatherUiState> = _weatherState.asStateFlow()

    private val _templateSheetState = MutableStateFlow(PackingTemplateSheetUiState())
    val templateSheetState: StateFlow<PackingTemplateSheetUiState> = _templateSheetState.asStateFlow()

    private var activeTripId: String? = null
    private var loadedTripId: String? = null
    private var lastSuccessAt: Long? = null
    private var loadedDetailRevision: Long? = null
    private var detailJob: Job? = null
    private var weatherJob: Job? = null
    private var extJob: Job? = null
    private var budgetJob: Job? = null
    private var budgetLoadingTripId: String? = null
    private var budgetLoadedTripId: String? = null
    private val extFetchedAt = mutableMapOf<String, Long>()
    private val extInFlight = mutableSetOf<String>()

    /**
     * Whether an itinerary call is in flight. Separate from [_deleteState] because these are the
     * one set of actions that both add and remove, and the screen disables its buttons on it
     * rather than showing a snackbar for the happy path.
     */
    private val _itineraryWorking = MutableStateFlow(false)
    val itineraryWorking: StateFlow<Boolean> = _itineraryWorking.asStateFlow()

    /**
     * Which day the item picker is adding to: the date as `yyyy-MM-dd`, or null for the
     * trip-context bucket. [ItineraryTarget] rather than a bare `String?` because null already
     * means "no picker open" in the outer nullability.
     */
    private val _itineraryTarget = MutableStateFlow<ItineraryTarget?>(null)
    val itineraryTarget: StateFlow<ItineraryTarget?> = _itineraryTarget.asStateFlow()

    fun openItineraryPicker(date: String?, label: String) {
        if (notifyOfflineWriteBlocked()) return
        _itineraryTarget.value = ItineraryTarget(date, label)
    }

    fun dismissItineraryPicker() {
        _itineraryTarget.value = null
    }

    val supportsItineraryReorder: Boolean get() = reorderItineraryEntriesUseCase.isSupported

    fun reorderDayItinerary(
        dayNumber: Int,
        orderedEntryIds: List<String>,
        onFinished: () -> Unit = {},
    ) {
        if (_itineraryWorking.value || notifyOfflineWriteBlocked()) return
        val collection = _uiState.value.collection ?: return
        if (!supportsItineraryReorder || collection.canEdit == false) return
        val day = collection.itinerary().days.firstOrNull { it.dayNumber == dayNumber } ?: return
        val original = day.placements.map { it.id }
        if (original == orderedEntryIds) {
            onFinished()
            return
        }
        // Reject stale drafts, duplicates and ids belonging to another day.
        if (original.size < 2 || original.size != orderedEntryIds.size ||
            original.toSet() != orderedEntryIds.toSet()
        ) return

        val entries = day.placements.associateBy { it.id }
        val positions = orderedEntryIds.mapIndexed { index, id ->
            val numbered = entries.getValue(id).dayIndex != null
            ItineraryPosition(
                entryId = id,
                order = index,
                dayIndex = if (numbered) day.dayNumber else null,
                date = if (numbered) null else day.date.toString(),
            )
        }
        if (!_itineraryWorking.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val result = reorderItineraryEntriesUseCase(collection.id, positions)
                if (_uiState.value.collection?.id != collection.id) return@launch
                if (result is Either.Left) {
                    val error = result.value
                    if (error !is ApiResponse.HttpError || error.statusCode != 409) {
                        handleWriteUseCaseError(error.itineraryMessage())
                        return@launch
                    }
                    _actionMessage.value = "行程已在别处更新，已重新加载"
                }
                onFinished()
                loadCollection(collection.id, force = true)
                detailJob?.join()
            } finally {
                _itineraryWorking.value = false
            }
        }
    }

    fun autoGenerateItinerary() {
        if (_itineraryWorking.value || notifyOfflineWriteBlocked()) return
        val collection = _uiState.value.collection ?: return
        viewModelScope.launch {
            _itineraryWorking.value = true
            when (val result = autoGenerateItineraryUseCase(collection.id)) {
                is Either.Left -> handleWriteUseCaseError(result.value)
                is Either.Right -> loadCollection(collection.id, force = true)
            }
            _itineraryWorking.value = false
        }
    }

    fun addToItinerary(kind: ItineraryItemKind, itemId: String, date: String?) {
        if (_itineraryWorking.value || notifyOfflineWriteBlocked()) return
        val collection = _uiState.value.collection ?: return
        // After everything already on that day, which is what the server means by order.
        val order = collection.itinerary.count {
            if (date == null) it.isGlobal else it.date?.take(10) == date
        }
        _itineraryTarget.value = null
        viewModelScope.launch {
            _itineraryWorking.value = true
            when (
                val result = addItineraryEntryUseCase(collection.id, kind, itemId, date, order)
            ) {
                is Either.Left -> handleWriteUseCaseError(result.value)
                is Either.Right -> loadCollection(collection.id, force = true)
            }
            _itineraryWorking.value = false
        }
    }

    fun removeFromItinerary(entryId: String) {
        if (_itineraryWorking.value || notifyOfflineWriteBlocked()) return
        val collection = _uiState.value.collection ?: return
        viewModelScope.launch {
            _itineraryWorking.value = true
            when (val result = deleteItineraryEntryUseCase(collection.id, entryId)) {
                is Either.Left -> handleWriteUseCaseError(result.value)
                is Either.Right -> loadCollection(collection.id, force = true)
            }
            _itineraryWorking.value = false
        }
    }
    
    fun loadCollection(collectionId: String, force: Boolean = false) {
        val requestedDetailRevision = getCollectionDetailUseCase.detailRevision(collectionId)
        val lastSuccess = lastSuccessAt
        val cacheIsFresh = lastSuccess != null &&
            (currentTimeMillis() - lastSuccess) in 0..DETAIL_CACHE_TTL_MS
        if (
            !force &&
            loadedTripId == collectionId &&
            _uiState.value.collection?.id == collectionId &&
            loadedDetailRevision == requestedDetailRevision &&
            cacheIsFresh
        ) {
            return
        }
        if (!force && detailJob?.isActive == true && loadedTripId == collectionId) return
        detailJob?.cancel()
        loadedTripId = collectionId

        detailJob = viewModelScope.launch {
            try {
                _uiState.update { it.copy(isLoading = true) }
                val detailProbe = CollectionsRepositoryImpl.tripDetailCacheKey(collectionId)
                    ?.let { snapshotCache?.probe(it) }

                when (val result = getCollectionDetailUseCase(collectionId)) {
                    is Either.Left -> {
                        lastSuccessAt = null
                        loadedDetailRevision = null
                        val hasInMemoryTrip = _uiState.value.collection?.id == collectionId
                        val isOfflineError = result.value == CANT_REACH_SERVER
                        if (hasInMemoryTrip && isOfflineError) {
                            _uiState.update { currentState ->
                                currentState.copy(
                                    isLoading = false,
                                    errorMessage = null,
                                    isOfflineFallback = true,
                                )
                            }
                        } else {
                            _uiState.update { currentState ->
                                currentState.copy(
                                    isLoading = false,
                                    isOfflineFallback = false,
                                    errorMessage = result.value,
                                )
                            }
                        }
                    }
                    is Either.Right -> {
                        val loaded = result.value
                        val detailFromOffline = detailProbe != null &&
                            snapshotCache?.didFallbackToSnapshot(detailProbe) == true
                        lastSuccessAt = if (detailFromOffline) null else currentTimeMillis()
                        // Keep the revision captured before the request. If a place was bound while
                        // the request was in flight, the next ordinary return must fetch once more.
                        loadedDetailRevision = requestedDetailRevision
                        val tripChanged = activeTripId != loaded.id
                        activeTripId = loaded.id
                        if (tripChanged) {
                            extJob?.cancel()
                            extJob = null
                            extFetchedAt.clear()
                            extInFlight.clear()
                            budgetLoadedTripId = null
                            _chinaExts.value = CollectionChinaExtMap()
                            _budgetState.value = CollectionBudgetUiState()
                            _weatherState.value = CollectionWeatherUiState()
                        }
                        _uiState.update { currentState ->
                            currentState.copy(
                                collection = loaded,
                                isLoading = false,
                                errorMessage = null,
                                isOfflineFallback = detailFromOffline,
                            )
                        }
                        loadChinaTripExtensions(loaded)
                        loadDestinationWeather(loaded)
                        if (_selectedTab.value == CollectionTab.BUDGET) {
                            loadBudget(loaded.id, force = false)
                        }
                    }
                }
            } finally {
                if (loadedTripId == collectionId) detailJob = null
            }
        }
    }
    
    fun deleteAdventure(adventureId: String) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _deleteState.update { DeleteState.Loading }
            
            when (val result = deleteLocationUseCase(adventureId)) {
                is Either.Left -> {
                    handleWriteUseCaseError(result.value)
                }
                is Either.Right -> {
                    _deleteState.update { DeleteState.Success("地点已删除") }
                    _uiState.value.collection?.let { collection ->
                        loadCollection(collection.id, force = true)
                    }
                }
            }
        }
    }
    
    fun deleteLodging(lodgingId: String) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _deleteState.update { DeleteState.Loading }
            when (val result = deleteLodgingUseCase(lodgingId)) {
                is Either.Left -> handleWriteUseCaseError(result.value)
                is Either.Right -> {
                    _deleteState.update { DeleteState.Success("住宿记录已删除") }
                    _uiState.value.collection?.let { loadCollection(it.id, force = true) }
                }
            }
        }
    }

    fun deleteChecklist(checklistId: String) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _deleteState.update { DeleteState.Loading }
            when (val result = deleteChecklistUseCase(checklistId)) {
                is Either.Left -> handleWriteUseCaseError(result.value)
                is Either.Right -> {
                    _deleteState.update { DeleteState.Success("清单已删除") }
                    _uiState.value.collection?.let { loadCollection(it.id, force = true) }
                }
            }
        }
    }

    fun deleteNote(noteId: String) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _deleteState.update { DeleteState.Loading }
            when (val result = deleteNoteUseCase(noteId)) {
                is Either.Left -> handleWriteUseCaseError(result.value)
                is Either.Right -> {
                    _deleteState.update { DeleteState.Success("笔记已删除") }
                    _uiState.value.collection?.let { loadCollection(it.id, force = true) }
                }
            }
        }
    }

    fun deleteTransportation(transportationId: String) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _deleteState.update { DeleteState.Loading }
            
            when (val result = deleteTransportationUseCase(transportationId)) {
                is Either.Left -> {
                    handleWriteUseCaseError(result.value)
                }
                is Either.Right -> {
                    _deleteState.update { DeleteState.Success("交通记录已删除") }
                    _uiState.value.collection?.let { collection ->
                        loadCollection(collection.id, force = true)
                    }
                }
            }
        }
    }
    
    fun updateAdventureCollections(adventureId: String, collectionIds: List<String>) {
        if (notifyOfflineWriteBlocked()) return
        viewModelScope.launch {
            _updateCollectionsState.update { UpdateCollectionsState.Loading }
            
            when (val result = updateLocationCollectionsUseCase(adventureId, collectionIds)) {
                is Either.Left -> {
                    if (result.value == CANT_REACH_SERVER) {
                        _updateCollectionsState.update { UpdateCollectionsState.Idle }
                        _actionMessage.value = OFFLINE_WRITE_BLOCKED_MESSAGE
                    } else {
                        _updateCollectionsState.update { UpdateCollectionsState.Error(result.value) }
                    }
                }
                is Either.Right -> {
                    _updateCollectionsState.update { UpdateCollectionsState.Success }
                    _uiState.value.collection?.let { collection ->
                        loadCollection(collection.id, force = true)
                    }
                }
            }
        }
    }
    
    fun clearDeleteState() {
        _deleteState.update { DeleteState.Idle }
    }
    
    fun clearUpdateCollectionsState() {
        _updateCollectionsState.update { UpdateCollectionsState.Idle }
    }
    
    fun refreshCollections() {
        viewModelScope.launch {
            _collectionsLoading.value = true
            try {
                getAllCollectionsUseCase(forceRefresh = true)
            } finally {
                _collectionsLoading.value = false
            }
        }
    }
    
    fun onViewSelected(view: CollectionView) {
        _selectedView.value = view
    }

    fun onTabSelected(tab: CollectionTab) {
        if (_selectedTab.value == tab) return
        _selectedTab.value = tab
        if (tab == CollectionTab.BUDGET) loadBudget(force = false)
    }

    // ── F2 批量加载行程条目的中国化扩展信息（非阻塞，兼容无扩展历史数据） ──

    private fun loadChinaTripExtensions(collection: Collection) {
        val repo = chinaRepository ?: return
        if (extJob?.isActive == true) return

        val now = currentTimeMillis()
        fun needsLoad(kind: ChinaTripExtKind, id: String): Boolean {
            val key = "${kind.name}:$id"
            val fetchedAt = extFetchedAt[key]
            return key !in extInFlight &&
                (fetchedAt == null || (now - fetchedAt) !in 0..EXT_CACHE_TTL_MS)
        }

        val transportIds = collection.transportations.map { it.id }
            .filter { needsLoad(ChinaTripExtKind.TRANSPORTATION, it) }
        val lodgingIds = collection.lodging.map { it.id }
            .filter { needsLoad(ChinaTripExtKind.LODGING, it) }
        val locationIds = collection.locations.map { it.id }
            .filter { needsLoad(ChinaTripExtKind.LOCATION, it) }
        if (transportIds.isEmpty() && lodgingIds.isEmpty() && locationIds.isEmpty()) return

        val allKeys = transportIds.map { "${ChinaTripExtKind.TRANSPORTATION.name}:$it" } +
            lodgingIds.map { "${ChinaTripExtKind.LODGING.name}:$it" } +
            locationIds.map { "${ChinaTripExtKind.LOCATION.name}:$it" }
        extInFlight += allKeys

        extJob = viewModelScope.launch {
            try {
                when (val result = repo.getCollectionTripExtensions(collection.id)) {
                    is Either.Right -> {
                        if (activeTripId != collection.id) return@launch
                        val batch = result.value
                        _chinaExts.value = CollectionChinaExtMap(
                            transportations = batch.transportation.filterValues { it.hasDisplayableFields() },
                            lodging = batch.lodging.filterValues { it.hasDisplayableFields() },
                            locations = batch.location.filterValues { it.hasDisplayableFields() },
                        )
                        // A missing entry is also a successful lookup.
                        val fetchedAt = currentTimeMillis()
                        allKeys.forEach { extFetchedAt[it] = fetchedAt }
                    }
                    is Either.Left -> if ((result.value as? ApiResponse.HttpError)?.statusCode == 404) {
                        loadLegacyTripExtensions(collection.id, transportIds, lodgingIds, locationIds)
                    }
                }
            } finally {
                extInFlight.removeAll(allKeys.toSet())
            }
        }
    }

    private suspend fun loadLegacyTripExtensions(
        collectionId: String,
        transportIds: List<String>,
        lodgingIds: List<String>,
        locationIds: List<String>,
    ) {
        val repo = chinaRepository ?: return
        supervisorScope {
            val concurrency = Semaphore(EXT_MAX_CONCURRENCY)
            val transportDeferred = transportIds.map { id ->
                async {
                    val key = "${ChinaTripExtKind.TRANSPORTATION.name}:$id"
                    val result = concurrency.withPermit {
                        repo.getTripExt(ChinaTripExtKind.TRANSPORTATION, id)
                    }
                    if (result is Either.Right) extFetchedAt[key] = currentTimeMillis()
                    ((result as? Either.Right)?.value?.data as? ChinaTripExtData.Transportation)
                        ?.takeIf { it.hasDisplayableFields() }?.let { id to it }
                }
            }
            val lodgingDeferred = lodgingIds.map { id ->
                async {
                    val key = "${ChinaTripExtKind.LODGING.name}:$id"
                    val result = concurrency.withPermit {
                        repo.getTripExt(ChinaTripExtKind.LODGING, id)
                    }
                    if (result is Either.Right) extFetchedAt[key] = currentTimeMillis()
                    ((result as? Either.Right)?.value?.data as? ChinaTripExtData.Lodging)
                        ?.takeIf { it.hasDisplayableFields() }?.let { id to it }
                }
            }
            val locationDeferred = locationIds.map { id ->
                async {
                    val key = "${ChinaTripExtKind.LOCATION.name}:$id"
                    val result = concurrency.withPermit {
                        repo.getTripExt(ChinaTripExtKind.LOCATION, id)
                    }
                    if (result is Either.Right) extFetchedAt[key] = currentTimeMillis()
                    ((result as? Either.Right)?.value?.data as? ChinaTripExtData.Location)
                        ?.takeIf { it.hasDisplayableFields() }?.let { id to it }
                }
            }
            val transportMap = transportDeferred.awaitAll().filterNotNull().toMap()
            val lodgingMap = lodgingDeferred.awaitAll().filterNotNull().toMap()
            val locationMap = locationDeferred.awaitAll().filterNotNull().toMap()
            if (activeTripId == collectionId) {
                val current = _chinaExts.value
                _chinaExts.value = CollectionChinaExtMap(
                    transportations = current.transportations - transportIds + transportMap,
                    lodging = current.lodging - lodgingIds + lodgingMap,
                    locations = current.locations - locationIds + locationMap,
                )
            }
        }
    }

    // ── F5 目的地天气（独立降级，绝不阻塞行程详情） ──

    fun refreshWeather() {
        val collection = _uiState.value.collection ?: return
        loadDestinationWeather(collection)
    }

    private fun loadDestinationWeather(collection: Collection) {
        val repo = chinaRepository ?: return
        weatherJob?.cancel()
        val query = collection.resolveDestinationWeatherQuery()
        if (query == null) {
            _weatherState.value = CollectionWeatherUiState()
            return
        }
        _weatherState.update { it.copy(isLoading = true, isDegraded = false, degradedMessage = null) }
        weatherJob = viewModelScope.launch {
            var attemptedRequest = false
            var weather: ChinaWeather? = null
            val validAdcode = query.adcode?.trim()
                ?.takeIf { it.length == 6 && it.all(Char::isDigit) }

            if (validAdcode != null) {
                attemptedRequest = true
                weather = (repo.getWeather(adcode = validAdcode, city = query.city) as? Either.Right)?.value
            } else if (!query.city.isNullOrBlank()) {
                attemptedRequest = true
                weather = (repo.getWeather(adcode = null, city = query.city) as? Either.Right)?.value
            }

            // 文本查询失败或根本没有有效 adcode 时，用当前行程首个合法坐标重试。
            val coords = query.fallbackCoords
            if (weather == null && validAdcode == null && coords != null) {
                val reverse = repo.reverseGeocode(coords.first, coords.second)
                val adcode = (reverse as? Either.Right)?.value?.adcode?.trim()
                    ?.takeIf { it.length == 6 && it.all(Char::isDigit) }
                if (adcode != null) {
                    attemptedRequest = true
                    weather = (repo.getWeather(adcode = adcode, city = null) as? Either.Right)?.value
                }
            }

            if (activeTripId != collection.id) return@launch
            if (!attemptedRequest) {
                _weatherState.value = CollectionWeatherUiState()
                return@launch
            }
            if (weather == null) {
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        isDegraded = true,
                        degradedMessage = "目的地天气暂不可用，不影响行程浏览与编辑。",
                    )
                }
            } else {
                val tip = computeWeatherOutOfRangeTip(
                    weather = weather,
                    startDate = collection.startDate,
                    endDate = collection.endDate,
                    today = todayProvider(),
                )
                _weatherState.value = CollectionWeatherUiState(
                    isLoading = false,
                    weather = weather,
                    outOfRangeTip = tip,
                    isDegraded = false,
                    degradedMessage = null,
                )
            }
        }
    }

    // ── F4 旅行预算与费用增删改（整数分 Long，实时刷新汇总） ──

    fun loadBudget(tripId: String? = _uiState.value.collection?.id, force: Boolean = true) {
        val id = tripId?.takeIf { it.isNotBlank() } ?: return
        val repo = chinaRepository ?: return
        if (!force && budgetLoadedTripId == id) return
        if (budgetJob?.isActive == true && budgetLoadingTripId == id) return
        budgetJob?.cancel()
        budgetLoadingTripId = id
        _budgetState.update { it.copy(isLoading = true, errorMessage = null) }
        budgetJob = viewModelScope.launch {
            val budgetProbe = ChinaRepositoryImpl.tripBudgetCacheKey(id)?.let { snapshotCache?.probe(it) }
            val expensesProbe = ChinaRepositoryImpl.tripExpensesCacheKey(id)?.let { snapshotCache?.probe(it) }
            supervisorScope {
                val summaryDeferred = async { repo.getTripBudget(id) }
                val expensesDeferred = async { repo.getTripExpenses(id) }
                val summaryResult = summaryDeferred.await()
                val expensesResult = expensesDeferred.await()

                if (activeTripId != null && activeTripId != id) return@supervisorScope

                val budgetFromOffline = summaryResult is Either.Right &&
                    budgetProbe != null &&
                    snapshotCache?.didFallbackToSnapshot(budgetProbe) == true
                val expensesFromOffline = expensesResult is Either.Right &&
                    expensesProbe != null &&
                    snapshotCache?.didFallbackToSnapshot(expensesProbe) == true
                val budgetIoOffline = (summaryResult as? Either.Left)?.value == ApiResponse.IOException ||
                    (expensesResult as? Either.Left)?.value == ApiResponse.IOException
                val isOffline = budgetFromOffline || expensesFromOffline || budgetIoOffline

                if (summaryResult is Either.Right || expensesResult is Either.Right) {
                    budgetLoadedTripId = id
                }
                val nextSummary = (summaryResult as? Either.Right)?.value ?: _budgetState.value.summary
                val nextExpenses = (expensesResult as? Either.Right)?.value ?: _budgetState.value.expenses
                val error = if (summaryResult is Either.Left && expensesResult is Either.Left) {
                    if (budgetIoOffline) {
                        "当前无网络连接，暂无法加载最新行程预算。"
                    } else {
                        "加载行程预算失败，请点击重试。"
                    }
                } else {
                    null
                }
                _budgetState.update {
                    it.copy(
                        isLoading = false,
                        summary = nextSummary,
                        expenses = nextExpenses,
                        errorMessage = error,
                        isOfflineFallback = isOffline,
                    )
                }
            }
        }
    }

    fun openBudgetEditor() {
        if (notifyOfflineWriteBlocked()) return
        val current = _budgetState.value.summary
        _budgetState.update {
            it.copy(
                showBudgetEditor = true,
                budgetInputYuan = if (current.totalBudgetCents > 0L) {
                    ChinaBudgetMoney.formatCentsToInputYuan(current.totalBudgetCents)
                } else {
                    ""
                },
                budgetNoteInput = current.note,
            )
        }
    }

    fun dismissBudgetEditor() {
        _budgetState.update { it.copy(showBudgetEditor = false) }
    }

    fun onBudgetYuanChange(value: String) {
        _budgetState.update { it.copy(budgetInputYuan = value) }
    }

    fun onBudgetNoteChange(value: String) {
        _budgetState.update { it.copy(budgetNoteInput = value) }
    }

    fun saveBudget() {
        if (notifyOfflineWriteBlocked()) return
        val tripId = _uiState.value.collection?.id ?: activeTripId ?: return
        val repo = chinaRepository ?: return
        val form = _budgetState.value
        val cents = if (form.budgetInputYuan.trim().isEmpty()) {
            0L
        } else {
            ChinaBudgetMoney.parseYuanToCentsOrNull(form.budgetInputYuan)
        }
        if (cents == null || cents < 0L) {
            _actionMessage.value = "请输入合法的总预算金额（元，最多保留两位小数）"
            return
        }
        _budgetState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val request = TripBudgetUpdateRequest(
                totalBudgetCents = cents,
                note = form.budgetNoteInput.trim(),
            )
            when (val result = repo.patchTripBudget(tripId, request)) {
                is Either.Left -> {
                    val ioOffline = result.value == ApiResponse.IOException
                    _budgetState.update {
                        it.copy(
                            isSaving = false,
                            isOfflineFallback = it.isOfflineFallback || ioOffline,
                        )
                    }
                    _actionMessage.value = if (ioOffline) {
                        OFFLINE_WRITE_BLOCKED_MESSAGE
                    } else {
                        "保存总预算失败，请稍后重试。"
                    }
                }
                is Either.Right -> {
                    _budgetState.update {
                        it.copy(
                            isSaving = false,
                            showBudgetEditor = false,
                            summary = result.value,
                            isOfflineFallback = false,
                        )
                    }
                    loadBudget(tripId)
                }
            }
        }
    }

    fun openNewExpense() {
        if (notifyOfflineWriteBlocked()) return
        val defaultDate = _uiState.value.collection?.startDate?.take(10)
            ?.takeIf { it.length == 10 }
            ?: todayProvider().toString()
        _budgetState.update {
            it.copy(
                showExpenseEditor = true,
                editingExpense = null,
                expenseTitleInput = "",
                expenseAmountYuanInput = "",
                expenseCategoryInput = ChinaExpenseCategory.FOOD,
                expenseDateInput = defaultDate,
                expenseNoteInput = "",
                expenseLocationIdInput = null,
            )
        }
    }

    fun openEditExpense(expense: TripExpense) {
        if (notifyOfflineWriteBlocked()) return
        _budgetState.update {
            it.copy(
                showExpenseEditor = true,
                editingExpense = expense,
                expenseTitleInput = expense.title,
                expenseAmountYuanInput = ChinaBudgetMoney.formatCentsToInputYuan(expense.amountCents),
                expenseCategoryInput = ChinaExpenseCategory.fromWire(expense.category),
                expenseDateInput = expense.spentDate.take(10),
                expenseNoteInput = expense.note,
                expenseLocationIdInput = expense.locationId,
            )
        }
    }

    fun dismissExpenseEditor() {
        _budgetState.update { it.copy(showExpenseEditor = false, editingExpense = null) }
    }

    fun onExpenseTitleChange(value: String) {
        _budgetState.update { it.copy(expenseTitleInput = value) }
    }

    fun onExpenseAmountChange(value: String) {
        _budgetState.update { it.copy(expenseAmountYuanInput = value) }
    }

    fun onExpenseCategoryChange(category: ChinaExpenseCategory) {
        _budgetState.update { it.copy(expenseCategoryInput = category) }
    }

    fun onExpenseDateChange(value: String) {
        _budgetState.update { it.copy(expenseDateInput = value) }
    }

    fun onExpenseNoteChange(value: String) {
        _budgetState.update { it.copy(expenseNoteInput = value) }
    }

    fun onExpenseLocationChange(locationId: String?) {
        _budgetState.update { it.copy(expenseLocationIdInput = locationId) }
    }

    fun saveExpense() {
        if (notifyOfflineWriteBlocked()) return
        val tripId = _uiState.value.collection?.id ?: activeTripId ?: return
        val repo = chinaRepository ?: return
        val form = _budgetState.value
        val title = form.expenseTitleInput.trim()
        if (title.isEmpty()) {
            _actionMessage.value = "请填写费用名称"
            return
        }
        val cents = ChinaBudgetMoney.parseYuanToCentsOrNull(form.expenseAmountYuanInput)
        if (cents == null || cents < 1L) {
            _actionMessage.value = "请输入大于 0 的费用金额（元，最多保留两位小数）"
            return
        }
        val spentDate = form.expenseDateInput.trim().take(10).ifEmpty { todayProvider().toString() }
        val note = form.expenseNoteInput.trim()
        val editing = form.editingExpense

        _budgetState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val outcome = if (editing == null) {
                repo.createTripExpense(
                    tripId = tripId,
                    request = TripExpenseCreateRequest(
                        title = title,
                        amountCents = cents,
                        category = form.expenseCategoryInput.wireValue,
                        spentDate = spentDate,
                        note = note.ifEmpty { null },
                        locationId = form.expenseLocationIdInput,
                    ),
                )
            } else {
                val clearedLocation = editing.locationId != null && form.expenseLocationIdInput == null
                repo.patchTripExpense(
                    tripId = tripId,
                    expenseId = editing.id,
                    request = TripExpenseUpdateRequest(
                        title = title,
                        amountCents = cents,
                        category = form.expenseCategoryInput.wireValue,
                        spentDate = spentDate,
                        note = note,
                        locationId = form.expenseLocationIdInput,
                        clearLocation = clearedLocation,
                    ),
                )
            }
            when (outcome) {
                is Either.Left -> {
                    val ioOffline = outcome.value == ApiResponse.IOException
                    _budgetState.update {
                        it.copy(
                            isSaving = false,
                            isOfflineFallback = it.isOfflineFallback || ioOffline,
                        )
                    }
                    _actionMessage.value = if (ioOffline) {
                        OFFLINE_WRITE_BLOCKED_MESSAGE
                    } else {
                        "保存费用失败，请稍后重试。"
                    }
                }
                is Either.Right -> {
                    _budgetState.update {
                        it.copy(
                            isSaving = false,
                            showExpenseEditor = false,
                            editingExpense = null,
                            isOfflineFallback = false,
                        )
                    }
                    loadBudget(tripId)
                }
            }
        }
    }

    fun requestDeleteExpense(expense: TripExpense) {
        if (notifyOfflineWriteBlocked()) return
        _budgetState.update { it.copy(deletingExpense = expense) }
    }

    fun dismissDeleteExpense() {
        _budgetState.update { it.copy(deletingExpense = null) }
    }

    fun confirmDeleteExpense() {
        if (notifyOfflineWriteBlocked()) return
        val tripId = _uiState.value.collection?.id ?: activeTripId ?: return
        val repo = chinaRepository ?: return
        val target = _budgetState.value.deletingExpense ?: return
        _budgetState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val outcome = repo.deleteTripExpense(tripId, target.id)) {
                is Either.Left -> {
                    val ioOffline = outcome.value == ApiResponse.IOException
                    _budgetState.update {
                        it.copy(
                            isSaving = false,
                            deletingExpense = null,
                            isOfflineFallback = it.isOfflineFallback || ioOffline,
                        )
                    }
                    _actionMessage.value = if (ioOffline) {
                        OFFLINE_WRITE_BLOCKED_MESSAGE
                    } else {
                        "删除费用失败，请稍后重试。"
                    }
                }
                is Either.Right -> {
                    _budgetState.update {
                        it.copy(
                            isSaving = false,
                            deletingExpense = null,
                            showExpenseEditor = false,
                            editingExpense = null,
                            isOfflineFallback = false,
                        )
                    }
                    loadBudget(tripId)
                }
            }
        }
    }

    // ── F5 行前清单模板导入（追加模式，严禁覆盖已有清单条目） ──

    fun openPackingTemplatePicker(targetChecklistId: String? = null) {
        val defaultTarget = targetChecklistId ?: _uiState.value.collection?.checklists?.firstOrNull()?.id
        val current = _templateSheetState.value
        _templateSheetState.value = current.copy(
            isVisible = true,
            selectedTemplateIds = emptySet(),
            targetChecklistId = defaultTarget,
            errorMessage = null,
        )
        if (current.templates.isEmpty() && chinaRepository != null) {
            loadPackingTemplates()
        }
    }

    fun dismissPackingTemplatePicker() {
        _templateSheetState.update { it.copy(isVisible = false, errorMessage = null) }
    }

    fun selectTargetChecklist(checklistId: String) {
        _templateSheetState.update { it.copy(targetChecklistId = checklistId) }
    }

    fun loadPackingTemplates() {
        val repo = chinaRepository ?: return
        _templateSheetState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = repo.getPackingTemplates()) {
                is Either.Left -> _templateSheetState.update {
                    it.copy(isLoading = false, errorMessage = "获取行前清单模板失败，请重试。")
                }
                is Either.Right -> _templateSheetState.update {
                    it.copy(isLoading = false, templates = result.value, errorMessage = null)
                }
            }
        }
    }

    fun togglePackingTemplate(templateId: String) {
        _templateSheetState.update { current ->
            val updated = if (templateId in current.selectedTemplateIds) {
                current.selectedTemplateIds - templateId
            } else {
                current.selectedTemplateIds + templateId
            }
            current.copy(selectedTemplateIds = updated)
        }
    }

    fun confirmAppendPackingTemplates() {
        if (notifyOfflineWriteBlocked()) return
        val collection = _uiState.value.collection ?: return
        val saver = saveChecklistUseCase ?: return
        val sheet = _templateSheetState.value
        val selected = sheet.templates.filter { it.id in sheet.selectedTemplateIds }
        if (selected.isEmpty() || sheet.isAppending) return

        val targetChecklist = collection.checklists.firstOrNull { it.id == sheet.targetChecklistId }
            ?: collection.checklists.firstOrNull()
        val existingItems = targetChecklist?.items?.map { it.name to it.isChecked }.orEmpty()
        val mergedItems = appendPackingTemplateItems(
            existingItems = existingItems,
            selectedTemplates = selected,
        )
        val addedCount = (mergedItems.size - existingItems.size).coerceAtLeast(0)
        val checklistName = targetChecklist?.name ?: "行前清单"

        _templateSheetState.update { it.copy(isAppending = true) }
        viewModelScope.launch {
            when (
                val result = saver(
                    checklistId = targetChecklist?.id,
                    collectionId = collection.id,
                    name = checklistName,
                    items = mergedItems,
                    date = targetChecklist?.date?.substringBefore('T')?.takeIf { it.isNotBlank() },
                    isPublic = targetChecklist?.isPublic ?: collection.isPublic,
                )
            ) {
                is Either.Left -> {
                    _templateSheetState.update { it.copy(isAppending = false) }
                    _actionMessage.value = if (result.value == CANT_REACH_SERVER) {
                        OFFLINE_WRITE_BLOCKED_MESSAGE
                    } else {
                        "导入清单模板失败：${result.value}"
                    }
                }
                is Either.Right -> {
                    _templateSheetState.update {
                        it.copy(
                            isVisible = false,
                            isAppending = false,
                            selectedTemplateIds = emptySet(),
                        )
                    }
                    _actionMessage.value = if (addedCount > 0) {
                        "已向「$checklistName」追加 $addedCount 项清单"
                    } else {
                        "所选模板条目均已在「$checklistName」中，未覆盖已有内容"
                    }
                    loadCollection(collection.id, force = true)
                }
            }
        }
    }

    private fun mapWriteFailureMessage(rawMessage: String): String =
        if (rawMessage == CANT_REACH_SERVER) OFFLINE_WRITE_BLOCKED_MESSAGE else rawMessage

    private fun handleWriteUseCaseError(rawMessage: String) {
        if (rawMessage == CANT_REACH_SERVER) {
            _deleteState.update { DeleteState.Idle }
            _actionMessage.value = OFFLINE_WRITE_BLOCKED_MESSAGE
        } else {
            _deleteState.update { DeleteState.Error(rawMessage) }
        }
    }

    companion object {
        internal const val DETAIL_CACHE_TTL_MS = 2 * 60 * 1000L
        const val OFFLINE_NOTICE_MESSAGE = "当前处于离线状态，正在展示最近缓存内容"
        const val OFFLINE_WRITE_BLOCKED_MESSAGE = "当前无网络，联网后可保存修改"
    }
}

@OptIn(ExperimentalTime::class)
private fun defaultChinaToday(): LocalDate =
    kotlin.time.Clock.System.now()
        .toLocalDateTime(runCatching { TimeZone.of("Asia/Shanghai") }.getOrDefault(TimeZone.currentSystemDefault()))
        .date
