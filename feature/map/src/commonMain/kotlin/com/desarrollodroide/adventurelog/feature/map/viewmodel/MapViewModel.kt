package com.desarrollodroide.adventurelog.feature.map.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.domain.repository.AccountRepository
import com.desarrollodroide.adventurelog.core.domain.repository.ChinaRepository
import com.desarrollodroide.adventurelog.core.domain.repository.UserRepository
import com.desarrollodroide.adventurelog.core.domain.usecase.GetAllLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetVisitedCitiesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetVisitedRegionsUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaPoiCategoryLabels
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.MapStyles
import com.desarrollodroide.adventurelog.core.model.userTags
import com.desarrollodroide.adventurelog.feature.map.localizeMapMessage
import com.desarrollodroide.adventurelog.feature.map.ui.state.MapFilters
import com.desarrollodroide.adventurelog.feature.map.ui.state.MapUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlin.time.Clock

class MapViewModel(
    private val getAllLocationsUseCase: GetAllLocationsUseCase,
    private val getVisitedRegionsUseCase: GetVisitedRegionsUseCase,
    private val getVisitedCitiesUseCase: GetVisitedCitiesUseCase,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val chinaRepository: ChinaRepository? = null,
    private val accountRepository: AccountRepository? = null,
    private val userRepository: UserRepository? = null,
    private val snapshotCache: OfflineSnapshotCache? = null,
    private val currentTimeMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {

    private val logger = Logger.withTag("MapViewModel")
    private val _uiState = MutableStateFlow(
        MapUiState(
            filters = restoredFilters(),
            activeMapStyleCode = userRepository?.activeSession?.mapStyle?.takeIf { it.isNotBlank() }
                ?: MapStyles.DEFAULT,
        ),
    )
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private data class PoiSearchKey(val query: String, val city: String?)
    private data class CachedPoiSearch(
        val key: PoiSearchKey,
        val result: ChinaPoiSearchResult,
        val succeededAt: Long,
    )

    private var poiSearchJob: Job? = null
    private var activePoiSearchKey: PoiSearchKey? = null
    private var lastSuccessfulPoiSearch: CachedPoiSearch? = null

    /**
     * What the filter sheet had chosen, as it was before the process died. Chosen filters came back
     * as the defaults after a `ui.py kill`. Only the choices are kept: the counts are
     * facts and are loaded again.
     */
    private fun restoredFilters(): MapFilters {
        val defaults = MapFilters()
        return defaults.copy(
            showVisited = savedStateHandle.get<Boolean>(KEY_VISITED) ?: defaults.showVisited,
            showPlanned = savedStateHandle.get<Boolean>(KEY_PLANNED) ?: defaults.showPlanned,
            showRegions = savedStateHandle.get<Boolean>(KEY_REGIONS) ?: defaults.showRegions,
            showCities = savedStateHandle.get<Boolean>(KEY_CITIES) ?: defaults.showCities,
            selectedCategories = savedStateHandle.get<String>(KEY_CATEGORIES)
                ?.split(SEPARATOR)?.filter { it.isNotEmpty() }?.toSet() ?: defaults.selectedCategories
        )
    }

    private fun saveFilters(filters: MapFilters) {
        savedStateHandle[KEY_VISITED] = filters.showVisited
        savedStateHandle[KEY_PLANNED] = filters.showPlanned
        savedStateHandle[KEY_REGIONS] = filters.showRegions
        savedStateHandle[KEY_CITIES] = filters.showCities
        savedStateHandle[KEY_CATEGORIES] = filters.selectedCategories.joinToString(SEPARATOR)
    }

    private fun updateFilters(change: (MapFilters) -> MapFilters) {
        _uiState.update { it.copy(filters = change(it.filters)) }
        saveFilters(_uiState.value.filters)
    }

    internal companion object {
        const val KEY_VISITED = "map_show_visited"
        const val KEY_PLANNED = "map_show_planned"
        const val KEY_REGIONS = "map_show_regions"
        const val KEY_CITIES = "map_show_cities"
        const val KEY_CATEGORIES = "map_categories"
        const val SEPARATOR = "\u001F"
        const val MAP_LOCATIONS_SNAPSHOT_KEY = "map_locations_snapshot"
        internal const val POI_CACHE_TTL_MS = 5 * 60 * 1000L
    }

    init {
        observeUserMapStyle()
        loadAllAdventures()
        loadVisitedRegions()
        loadVisitedCities()
    }

    private fun observeUserMapStyle() {
        val repo = userRepository ?: return
        viewModelScope.launch {
            repo.getUserSession().collect { user ->
                val styleCode = user?.mapStyle?.takeIf { it.isNotBlank() } ?: MapStyles.DEFAULT
                _uiState.update { state ->
                    if (state.isUpdatingMapStyle) state else state.copy(activeMapStyleCode = styleCode)
                }
            }
        }
    }

    private fun loadVisitedCities() {
        viewModelScope.launch {
            when (val result = getVisitedCitiesUseCase()) {
                is Either.Left -> logger.e { "Error loading visited cities: ${result.value}" }
                is Either.Right -> {
                    val cities = result.value
                    logger.d { "Loaded ${cities.size} visited cities" }
                    _uiState.update { state ->
                        state.copy(
                            visitedCities = cities,
                            filters = state.filters.copy(cityCount = cities.size)
                        )
                    }
                }
            }
        }
    }

    fun toggleShowCities() = updateFilters { it.copy(showCities = !it.showCities) }

    private fun loadVisitedRegions() {
        viewModelScope.launch {
            logger.d { "Loading visited regions for map..." }

            when (val result = getVisitedRegionsUseCase()) {
                is Either.Left -> {
                    logger.e { "Error loading visited regions: ${result.value}" }
                }
                is Either.Right -> {
                    val visitedRegions = result.value
                    logger.d { "Successfully loaded ${visitedRegions.size} visited regions" }

                    // The count is these regions. It came from the account's stats, whose use case
                    // answers a failure with an all-zero UserStats, so a slow server showed
                    // "0 Regions" as a fact. These carry a real outcome.
                    _uiState.update { state ->
                        state.copy(
                            visitedRegions = visitedRegions,
                            regionsLoaded = true,
                            filters = state.filters.copy(regionCount = visitedRegions.size)
                        )
                    }
                }
            }
        }
    }

    private fun loadAllAdventures() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            logger.d { "Loading all adventures for map..." }

            when (val result = getAllLocationsUseCase()) {
                is Either.Left -> {
                    logger.e { "Error loading adventures: ${result.value}" }
                    val cached = snapshotCache?.getSnapshot(
                        key = MAP_LOCATIONS_SNAPSHOT_KEY,
                        serializer = ListSerializer(Location.serializer()),
                    )?.data
                    if (!cached.isNullOrEmpty()) {
                        logger.d { "Serving ${cached.size} cached locations from offline snapshot" }
                        applyLoadedAdventures(cached, fromOfflineSnapshot = true)
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isOfflineSnapshot = false,
                                error = "Failed to load places"
                            )
                        }
                    }
                }
                is Either.Right -> {
                    val adventures = result.value
                    logger.d { "Successfully loaded ${adventures.size} adventures for map" }
                    val validLocations = applyLoadedAdventures(adventures, fromOfflineSnapshot = false)
                    if (validLocations.isNotEmpty()) {
                        snapshotCache?.put(
                            key = MAP_LOCATIONS_SNAPSHOT_KEY,
                            value = validLocations,
                            serializer = ListSerializer(Location.serializer()),
                        )
                    }
                }
            }
        }
    }

    private fun applyLoadedAdventures(
        adventures: List<Location>,
        fromOfflineSnapshot: Boolean,
    ): List<Location> {
        // Filter adventures with valid location
        val adventuresWithLocation = adventures.filter {
            !it.latitude.isNullOrBlank() && !it.longitude.isNullOrBlank() &&
                it.latitude != "0.0" && it.longitude != "0.0"
        }

        // Both counts come from the same set - the places the map actually draws -
        // so they add up to what is on screen, which is what the card's footnote
        // promises.
        val visitedCount = adventuresWithLocation.count { it.isVisited }
        val plannedCount = adventuresWithLocation.count { !it.isVisited }

        // Counted over the places the map draws, so the numbers on the chips match
        // what selecting one actually leaves behind.
        val categoryCounts = adventuresWithLocation
            .mapNotNull { it.category?.displayName?.takeIf(String::isNotBlank) }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }

        // Get unique activity types for filters
        val activityTypes = adventuresWithLocation
            .flatMap { it.tags.userTags() }
            .distinct()
            .sorted()

        logger.d { "Map statistics: total=${adventures.size}, onMap=${adventuresWithLocation.size}, visited=$visitedCount, planned=$plannedCount" }

        _uiState.update { state ->
            state.copy(
                locations = adventuresWithLocation,
                activityTypes = activityTypes,
                categoryCounts = categoryCounts,
                filters = state.filters.copy(
                    visitedCount = visitedCount,
                    plannedCount = plannedCount
                ),
                isLoading = false,
                isOfflineSnapshot = fromOfflineSnapshot,
                error = null
            )
        }
        return adventuresWithLocation
    }

    fun toggleVisitedFilter() = updateFilters { it.copy(showVisited = !it.showVisited) }

    fun togglePlannedFilter() = updateFilters { it.copy(showPlanned = !it.showPlanned) }

    fun toggleShowRegions() = updateFilters { it.copy(showRegions = !it.showRegions) }

    fun toggleCategory(category: String) = updateFilters { filters ->
        filters.copy(
            selectedCategories = if (category in filters.selectedCategories) {
                filters.selectedCategories - category
            } else {
                filters.selectedCategories + category
            }
        )
    }

    fun toggleActivityTypeFilter(activityType: String) {
        _uiState.update { state ->
            val selectedActivityTypes = state.filters.selectedActivityTypes.toMutableSet()
            if (activityType in selectedActivityTypes) {
                selectedActivityTypes.remove(activityType)
            } else {
                selectedActivityTypes.add(activityType)
            }

            state.copy(
                filters = state.filters.copy(
                    selectedActivityTypes = selectedActivityTypes
                )
            )
        }
    }

    /** Back to showing everything, which is not the same as every switch off. */
    fun clearFilters() = updateFilters {
        it.copy(
            selectedActivityTypes = emptySet(),
            selectedCategories = emptySet(),
            showVisited = true,
            showPlanned = true
        )
    }

    fun onPoiQueryChange(query: String) {
        _uiState.update { state ->
            if (query.isBlank()) {
                poiSearchJob?.cancel()
                state.copy(
                    poiQuery = query,
                    poiResults = emptyList(),
                    isSearchingPoi = false,
                    poiDegraded = false,
                    poiDegradedMessage = null,
                    poiSearchError = null,
                )
            } else {
                state.copy(poiQuery = query, poiSearchError = null)
            }
        }
    }

    fun searchPoi(query: String = _uiState.value.poiQuery, city: String? = null) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            clearPoiSearch()
            return
        }
        val repo = chinaRepository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    poiQuery = query,
                    isSearchingPoi = false,
                    poiResults = emptyList(),
                    poiSearchError = "国内 POI 搜索服务暂不可用，请稍后重试。",
                )
            }
            return
        }

        val key = PoiSearchKey(trimmed, city?.trim()?.takeIf { it.isNotEmpty() })
        if (poiSearchJob?.isActive == true && activePoiSearchKey == key) return
        poiSearchJob?.cancel()
        activePoiSearchKey = key

        val cached = lastSuccessfulPoiSearch?.takeIf {
            it.key == key && (currentTimeMillis() - it.succeededAt) in 0..POI_CACHE_TTL_MS
        }
        if (cached != null) {
            showPoiResult(query, cached.result)
            return
        }

        poiSearchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    poiQuery = query,
                    isSearchingPoi = true,
                    poiSearchError = null,
                )
            }
            when (val result = repo.searchPoi(query = key.query, city = key.city)) {
                is Either.Left -> {
                    if (activePoiSearchKey != key) return@launch
                    logger.e { "POI search failed: ${result.value}" }
                    _uiState.update {
                        it.copy(
                            isSearchingPoi = false,
                            poiResults = emptyList(),
                            poiDegraded = false,
                            poiDegradedMessage = null,
                            poiSearchError = "POI 搜索失败，请检查网络连接后重试。",
                        )
                    }
                }
                is Either.Right -> {
                    if (activePoiSearchKey != key) return@launch
                    lastSuccessfulPoiSearch = CachedPoiSearch(
                        key = key,
                        result = result.value,
                        succeededAt = currentTimeMillis(),
                    )
                    showPoiResult(query, result.value)
                }
            }
        }
    }

    private fun showPoiResult(query: String, data: ChinaPoiSearchResult) {
        _uiState.update {
            it.copy(
                poiQuery = query,
                isSearchingPoi = false,
                poiResults = data.results,
                poiDegraded = data.degraded,
                poiDegradedMessage = if (data.degraded) {
                    data.message?.takeIf { msg -> msg.isNotBlank() }
                        ?: ChinaPoiCategoryLabels.DEFAULT_DEGRADED_MESSAGE
                } else null,
                poiSearchError = null,
            )
        }
    }

    fun clearPoiSearch() {
        poiSearchJob?.cancel()
        _uiState.update {
            it.copy(
                poiQuery = "",
                poiResults = emptyList(),
                isSearchingPoi = false,
                poiDegraded = false,
                poiDegradedMessage = null,
                poiSearchError = null,
            )
        }
    }

    fun selectMapStyle(code: String) {
        val previous = _uiState.value.activeMapStyleCode
        if (code == previous && !_uiState.value.isUpdatingMapStyle) return
        val repo = accountRepository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    activeMapStyleCode = code,
                    isUpdatingMapStyle = false,
                    mapStyleFeedback = "已切换至${MapStyles.labelFor(code)}",
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeMapStyleCode = code,
                    isUpdatingMapStyle = true,
                    mapStyleFeedback = null,
                )
            }
            when (val result = repo.updateProfile(mapStyle = code)) {
                is Either.Left -> {
                    logger.e { "Failed to update map style: ${result.value.message}" }
                    val message = localizeMapMessage(result.value.message).ifBlank { "切换底图失败，请稍后重试。" }
                    _uiState.update {
                        it.copy(
                            activeMapStyleCode = if (result.value.serverRefused) previous else code,
                            isUpdatingMapStyle = false,
                            mapStyleFeedback = message,
                        )
                    }
                }
                is Either.Right -> {
                    val applied = result.value.mapStyle.takeIf { it.isNotBlank() } ?: code
                    _uiState.update {
                        it.copy(
                            activeMapStyleCode = applied,
                            isUpdatingMapStyle = false,
                            mapStyleFeedback = "已切换至${MapStyles.labelFor(applied)}",
                        )
                    }
                }
            }
        }
    }

    fun clearMapStyleFeedback() {
        _uiState.update { it.copy(mapStyleFeedback = null) }
    }

    fun refresh() {
        loadAllAdventures()
        loadVisitedRegions()
        loadVisitedCities()
    }
}
