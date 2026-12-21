package com.desarrollodroide.adventurelog.feature.locations

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateCategoryUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.CreateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetCategoriesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.ReverseGeocodeUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SearchLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationImagesUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationTrailsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.SyncLocationVisitsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UpdateLocationUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.UploadImageUseCase
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.core.model.ChinaPoiCategoryLabels
import com.desarrollodroide.adventurelog.core.model.ChinaPoiItem
import com.desarrollodroide.adventurelog.core.model.ChinaPoiSearchResult
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.testing.CategoriesRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.FakeUserRepository
import com.desarrollodroide.adventurelog.core.testing.GeocodeRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.ImagesRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.LocationsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.TrailsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.VisitsRepositoryStub
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.AddEditAdventureViewModel
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LOCATION_SEARCH_CACHE_TTL_MS
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LOCATION_SEARCH_DEBOUNCE_MS
import com.desarrollodroide.adventurelog.feature.ui.util.ImageBytesProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChinaPoiSearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun before() = Dispatchers.setMain(dispatcher)
    @AfterTest fun after() = Dispatchers.resetMain()

    private object NoImages : ImageBytesProvider {
        override suspend fun getImageBytes(uri: String): ByteArray? = null
        override fun getFileName(uri: String): String = uri
        override suspend fun downloadImageFromUrl(url: String): ByteArray? = null
    }

    private class RecordingChinaRepository : ChinaRepositoryStub() {
        val calls = mutableListOf<Pair<String, String?>>()
        var nextSearchResult: Either<ApiResponse, ChinaPoiSearchResult> = Either.Right(
            ChinaPoiSearchResult(provider = "amap", degraded = false, results = emptyList()),
        )
        var nextReverseResult: Either<ApiResponse, ChinaReverseGeocodeResult> = Either.Right(
            ChinaReverseGeocodeResult(
                provider = "amap",
                degraded = false,
                displayName = "北京市东城区景山前街4号",
                city = "北京市",
                district = "东城区",
                lat = 39.916345,
                lon = 116.397155,
            ),
        )

        override suspend fun searchPoi(
            query: String,
            city: String?,
            page: Int,
            size: Int,
        ): Either<ApiResponse, ChinaPoiSearchResult> {
            calls += query to city
            return nextSearchResult
        }

        override suspend fun reverseGeocode(lat: Double, lon: Double): Either<ApiResponse, ChinaReverseGeocodeResult> =
            nextReverseResult
    }

    private fun viewModel(
        chinaRepo: RecordingChinaRepository,
        currentTimeMillis: () -> Long = { 0L },
    ): AddEditAdventureViewModel {
        val places = object : LocationsRepositoryStub() {}
        val images = object : ImagesRepositoryStub() {}
        return AddEditAdventureViewModel(
            createLocationUseCase = CreateLocationUseCase(places, object : com.desarrollodroide.adventurelog.core.testing.CollectionsRepositoryStub() {}),
            updateLocationUseCase = UpdateLocationUseCase(places),
            getLocationUseCase = GetLocationUseCase(places),
            getCategoriesUseCase = GetCategoriesUseCase(object : CategoriesRepositoryStub() {
                override suspend fun getCategories(): Either<ApiResponse, List<Category>> = Either.Right(emptyList())
            }),
            searchLocationsUseCase = SearchLocationsUseCase(object : GeocodeRepositoryStub() {}),
            reverseGeocodeUseCase = ReverseGeocodeUseCase(object : GeocodeRepositoryStub() {}),
            createCategoryUseCase = CreateCategoryUseCase(object : CategoriesRepositoryStub() {}),
            uploadImageUseCase = UploadImageUseCase(images),
            syncLocationVisitsUseCase = SyncLocationVisitsUseCase(object : VisitsRepositoryStub() {}),
            syncLocationTrailsUseCase = SyncLocationTrailsUseCase(object : TrailsRepositoryStub() {}),
            syncLocationImagesUseCase = SyncLocationImagesUseCase(images),
            imageBytesProvider = NoImages,
            userRepository = FakeUserRepository(),
            chinaRepository = chinaRepo,
            currentTimeMillis = currentTimeMillis,
        )
    }

    @Test
    fun `chinese two-character query and city filter hit ChinaRepository and surface degraded banner`() = runTest(dispatcher) {
        val chinaRepo = RecordingChinaRepository().apply {
            nextSearchResult = Either.Right(
                ChinaPoiSearchResult(
                    provider = "osm",
                    degraded = true,
                    message = "高德搜索暂不可用，已自动切换至备用数据源",
                    results = listOf(
                        ChinaPoiItem(
                            id = "way/1",
                            name = "故宫博物院",
                            displayName = "北京市东城区景山前街4号",
                            lat = 39.916345,
                            lon = 116.397155,
                            category = "scenic",
                            provider = "osm",
                        ),
                    ),
                ),
            )
        }
        val vm = viewModel(chinaRepo)
        advanceUntilIdle()

        vm.searchLocations(query = "故宫", city = "北京市")
        advanceTimeBy(LOCATION_SEARCH_DEBOUNCE_MS + 1)
        runCurrent()

        assertEquals(listOf<Pair<String, String?>>("故宫" to "北京市"), chinaRepo.calls)
        val state = vm.uiState.value
        assertTrue(state.locationSearchDegraded)
        assertEquals("高德搜索暂不可用，已自动切换至备用数据源", state.locationSearchDegradedMessage)
        assertEquals("故宫博物院", state.locationSearchResults.single().name)
        assertEquals("scenic", state.locationSearchResults.single().category)
        assertEquals("osm", state.locationSearchResults.single().poweredBy)

        // Switching back to healthy AMap response clears the degraded state.
        chinaRepo.nextSearchResult = Either.Right(
            ChinaPoiSearchResult(provider = "amap", degraded = false, results = emptyList()),
        )
        vm.searchLocations(query = "天坛")
        advanceTimeBy(LOCATION_SEARCH_DEBOUNCE_MS + 1)
        runCurrent()

        assertEquals(Pair<String, String?>("天坛", "北京市"), chinaRepo.calls.last())
        assertFalse(vm.uiState.value.locationSearchDegraded)
        assertNull(vm.uiState.value.locationSearchDegradedMessage)

        vm.clearLocationSearch()
        assertTrue(vm.uiState.value.locationSearchResults.isEmpty())
    }

    @Test
    fun `manual search cancels automatic debounce and successful query city pair is cached`() = runTest(dispatcher) {
        val chinaRepo = RecordingChinaRepository()
        var now = 1_000L
        val vm = viewModel(chinaRepo) { now }
        advanceUntilIdle()

        vm.searchLocations(query = "故宫", city = "北京市")
        runCurrent()
        assertTrue(chinaRepo.calls.isEmpty(), "automatic search did not debounce")

        vm.searchLocationsNow(query = "故宫", city = "北京市")
        advanceUntilIdle()
        assertEquals(listOf<Pair<String, String?>>("故宫" to "北京市"), chinaRepo.calls)

        // The cancelled automatic request must not fire later, and the same pair uses memory.
        vm.searchLocations(query = "故宫", city = "北京市")
        advanceTimeBy(LOCATION_SEARCH_DEBOUNCE_MS + 1)
        runCurrent()
        assertEquals(1, chinaRepo.calls.size)

        vm.searchLocationsNow(query = "故宫", city = "上海市")
        advanceUntilIdle()
        assertEquals(2, chinaRepo.calls.size, "city must be part of the cache key")

        now += LOCATION_SEARCH_CACHE_TTL_MS + 1
        vm.searchLocationsNow(query = "故宫", city = "上海市")
        advanceUntilIdle()
        assertEquals(3, chinaRepo.calls.size, "an expired cache entry was reused")
    }

    @Test
    fun `reverseGeocode uses ChinaRepository and maps display name`() = runTest(dispatcher) {
        val chinaRepo = RecordingChinaRepository()
        val vm = viewModel(chinaRepo)
        advanceUntilIdle()

        vm.reverseGeocode(39.916345, 116.397155)
        advanceUntilIdle()

        assertEquals("北京市东城区景山前街4号", vm.uiState.value.reverseGeocodeResult?.displayName)
        assertEquals("北京市", vm.uiState.value.reverseGeocodeResult?.city)
    }

    @Test
    fun `category and provider labels match ChinaPoiSearchResultItem contract`() {
        assertEquals("景区", ChinaPoiCategoryLabels.labelFor("scenic"))
        assertEquals("美食", ChinaPoiCategoryLabels.labelFor("food"))
        assertEquals("住宿", ChinaPoiCategoryLabels.labelFor("lodging"))
        assertEquals("车站", ChinaPoiCategoryLabels.labelFor("station"))
        assertEquals("机场", ChinaPoiCategoryLabels.labelFor("airport"))
        assertEquals("地铁", ChinaPoiCategoryLabels.labelFor("metro"))
        assertEquals("其他", ChinaPoiCategoryLabels.labelFor("unknown"))
        assertEquals("高德", ChinaPoiCategoryLabels.providerLabelFor("amap"))
        assertEquals("OSM", ChinaPoiCategoryLabels.providerLabelFor("osm"))
    }
}
