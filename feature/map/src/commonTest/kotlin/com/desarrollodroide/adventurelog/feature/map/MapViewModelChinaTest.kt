package com.desarrollodroide.adventurelog.feature.map

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotStore
import com.desarrollodroide.adventurelog.core.domain.repository.AccountError
import com.desarrollodroide.adventurelog.core.domain.usecase.GetAllLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetVisitedCitiesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetVisitedRegionsUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaPoiCategoryLabels
import com.desarrollodroide.adventurelog.core.model.ChinaPoiItem
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.MapStyles
import com.desarrollodroide.adventurelog.core.model.UserDetails
import com.desarrollodroide.adventurelog.core.testing.AccountRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.CountriesRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.FakeUserRepository
import com.desarrollodroide.adventurelog.core.testing.LocationsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.testUser
import com.desarrollodroide.adventurelog.feature.map.viewmodel.MapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MapViewModelChinaTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun before() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun after() = Dispatchers.resetMain()

    private class MemorySnapshotStore : OfflineSnapshotStore {
        private val map = mutableMapOf<String, String>()
        override fun readText(sanitizedKey: String): String? = map[sanitizedKey]
        override fun writeTextAtomically(sanitizedKey: String, content: String) {
            map[sanitizedKey] = content
        }
        override fun delete(sanitizedKey: String): Boolean = map.remove(sanitizedKey) != null
        override fun deleteAll() = map.clear()
    }

    private class EmptyCountries : CountriesRepositoryStub() {
        override suspend fun getVisitedRegions() = Either.Right(emptyList<com.desarrollodroide.adventurelog.core.model.VisitedRegion>())
        override suspend fun getVisitedCities() = Either.Right(emptyList<com.desarrollodroide.adventurelog.core.model.VisitedCity>())
    }

    private fun place(name: String, lat: String = "39.9163", lon: String = "116.3972", visited: Boolean = true) =
        Location(
            id = name,
            name = name,
            createdAt = "2026-01-01",
            updatedAt = "2026-01-01",
            latitude = lat,
            longitude = lon,
            isVisited = visited,
            user = testUser,
        )

    @Test
    fun offlineSnapshotCachesSuccessAndFallsBackOnNetworkError() = runTest(dispatcher) {
        val cache = OfflineSnapshotCache(
            store = MemorySnapshotStore(),
            clock = { 1000L },
            ioDispatcher = dispatcher,
        )
        var answer: Either<ApiResponse, List<Location>> = Either.Right(
            listOf(place("故宫博物院", visited = true), place("西湖", lat = "30.2431", lon = "120.1456", visited = false)),
        )
        val locationsRepo = object : LocationsRepositoryStub() {
            override suspend fun getAllLocations() = answer
        }
        val countries = EmptyCountries()
        val vm = MapViewModel(
            getAllLocationsUseCase = GetAllLocationsUseCase(locationsRepo),
            getVisitedRegionsUseCase = GetVisitedRegionsUseCase(countries),
            getVisitedCitiesUseCase = GetVisitedCitiesUseCase(countries),
            snapshotCache = cache,
        )
        testScheduler.advanceUntilIdle()

        assertFalse(vm.uiState.value.isOfflineSnapshot)
        assertEquals(2, vm.uiState.value.locations.size)

        // 模拟断网刷新：回退到本地离线快照，零错误阻塞
        answer = Either.Left(ApiResponse.IOException)
        vm.refresh()
        testScheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.isOfflineSnapshot)
        assertNull(vm.uiState.value.error)
        assertEquals(listOf("故宫博物院", "西湖"), vm.uiState.value.locations.map { it.name })
        assertEquals(1, vm.uiState.value.filters.visitedCount)
        assertEquals(1, vm.uiState.value.filters.plannedCount)
    }

    @Test
    fun searchPoiPopulatesResultsHandlesDegradedAndClearsCleanly() = runTest(dispatcher) {
        val poi = ChinaPoiItem(
            id = "poi-1",
            name = "故宫博物院",
            displayName = "北京市东城区景山前街4号",
            lat = 39.9163,
            lon = 116.3972,
            category = "scenic",
            provider = "osm",
        )
        val chinaRepo = object : ChinaRepositoryStub() {
            override suspend fun searchPoi(query: String, city: String?, page: Int, size: Int) =
                Either.Right(
                    ChinaPoiSearchResult(
                        provider = "osm",
                        degraded = true,
                        message = null,
                        results = listOf(poi),
                    ),
                )
        }
        val locationsRepo = object : LocationsRepositoryStub() {
            override suspend fun getAllLocations() = Either.Right(emptyList<Location>())
        }
        val countries = EmptyCountries()
        val vm = MapViewModel(
            getAllLocationsUseCase = GetAllLocationsUseCase(locationsRepo),
            getVisitedRegionsUseCase = GetVisitedRegionsUseCase(countries),
            getVisitedCitiesUseCase = GetVisitedCitiesUseCase(countries),
            chinaRepository = chinaRepo,
        )
        testScheduler.advanceUntilIdle()

        vm.onPoiQueryChange("故宫")
        vm.searchPoi()
        testScheduler.advanceUntilIdle()

        assertEquals(1, vm.uiState.value.poiResults.size)
        assertEquals("故宫博物院", vm.uiState.value.poiResults.first().name)
        assertTrue(vm.uiState.value.poiDegraded)
        assertEquals(ChinaPoiCategoryLabels.DEFAULT_DEGRADED_MESSAGE, vm.uiState.value.poiDegradedMessage)

        vm.clearPoiSearch()
        assertEquals("", vm.uiState.value.poiQuery)
        assertTrue(vm.uiState.value.poiResults.isEmpty())
        assertFalse(vm.uiState.value.poiDegraded)
    }

    @Test
    fun repeatedPoiSearchReusesSuccessfulQueryCityResultUntilCacheExpires() = runTest(dispatcher) {
        val calls = mutableListOf<Pair<String, String?>>()
        val chinaRepo = object : ChinaRepositoryStub() {
            override suspend fun searchPoi(query: String, city: String?, page: Int, size: Int) =
                Either.Right(ChinaPoiSearchResult(provider = "amap", degraded = false, results = emptyList()))
                    .also { calls += query to city }
        }
        val locationsRepo = object : LocationsRepositoryStub() {
            override suspend fun getAllLocations() = Either.Right(emptyList<Location>())
        }
        val countries = EmptyCountries()
        var now = 1_000L
        val vm = MapViewModel(
            getAllLocationsUseCase = GetAllLocationsUseCase(locationsRepo),
            getVisitedRegionsUseCase = GetVisitedRegionsUseCase(countries),
            getVisitedCitiesUseCase = GetVisitedCitiesUseCase(countries),
            chinaRepository = chinaRepo,
            currentTimeMillis = { now },
        )
        testScheduler.advanceUntilIdle()

        vm.searchPoi("故宫", city = "北京市")
        testScheduler.advanceUntilIdle()
        vm.searchPoi("故宫", city = "北京市")
        testScheduler.advanceUntilIdle()
        assertEquals(listOf<Pair<String, String?>>("故宫" to "北京市"), calls)

        vm.searchPoi("故宫", city = "上海市")
        testScheduler.advanceUntilIdle()
        assertEquals(2, calls.size)

        now += MapViewModel.POI_CACHE_TTL_MS + 1
        vm.searchPoi("故宫", city = "上海市")
        testScheduler.advanceUntilIdle()
        assertEquals(3, calls.size)
    }

    @Test
    fun selectMapStylePersistsViaAccountRepositoryAndRevertsOnServerRefusal() = runTest(dispatcher) {
        var requestedStyle: String? = null
        var shouldRefuse = false
        val accountRepo = object : AccountRepositoryStub() {
            override suspend fun updateProfile(
                username: String?,
                firstName: String?,
                lastName: String?,
                publicProfile: Boolean?,
                measurementSystem: String?,
                defaultCurrency: String?,
                mapStyle: String?,
            ): Either<AccountError, UserDetails> {
                requestedStyle = mapStyle
                return if (shouldRefuse) {
                    Either.Left(AccountError("Could not update that, try again later", serverRefused = true))
                } else {
                    Either.Right(testUser.copy(mapStyle = mapStyle ?: MapStyles.DEFAULT))
                }
            }
        }
        val locationsRepo = object : LocationsRepositoryStub() {
            override suspend fun getAllLocations() = Either.Right(emptyList<Location>())
        }
        val countries = EmptyCountries()
        val vm = MapViewModel(
            getAllLocationsUseCase = GetAllLocationsUseCase(locationsRepo),
            getVisitedRegionsUseCase = GetVisitedRegionsUseCase(countries),
            getVisitedCitiesUseCase = GetVisitedCitiesUseCase(countries),
            accountRepository = accountRepo,
            userRepository = FakeUserRepository(session = testUser.copy(mapStyle = MapStyles.DEFAULT)),
        )
        testScheduler.advanceUntilIdle()

        assertEquals(MapStyles.DEFAULT, vm.uiState.value.activeMapStyleCode)

        vm.selectMapStyle(MapStyles.SATELLITE)
        testScheduler.advanceUntilIdle()

        assertEquals(MapStyles.SATELLITE, requestedStyle)
        assertEquals(MapStyles.SATELLITE, vm.uiState.value.activeMapStyleCode)
        assertEquals("已切换至高德卫星图", vm.uiState.value.mapStyleFeedback)

        shouldRefuse = true
        vm.selectMapStyle(MapStyles.OPENFREEMAP)
        testScheduler.advanceUntilIdle()

        assertEquals(MapStyles.SATELLITE, vm.uiState.value.activeMapStyleCode)
        assertEquals("更新失败，请稍后重试。", vm.uiState.value.mapStyleFeedback)
    }
}
