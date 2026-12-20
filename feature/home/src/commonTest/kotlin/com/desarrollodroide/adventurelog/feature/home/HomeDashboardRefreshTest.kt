package com.desarrollodroide.adventurelog.feature.home

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotStore
import com.desarrollodroide.adventurelog.core.domain.usecase.EndRejectedSessionsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.GetLocationsUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.InitializeSessionUseCase
import com.desarrollodroide.adventurelog.core.domain.usecase.LogoutUseCase
import com.desarrollodroide.adventurelog.core.model.ChinaFootprintSummary
import com.desarrollodroide.adventurelog.core.model.ChinaHomeDashboard
import com.desarrollodroide.adventurelog.core.model.ChinaNextTripSummary
import com.desarrollodroide.adventurelog.core.model.ChinaReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.FakeServerSession
import com.desarrollodroide.adventurelog.core.testing.FakeUserRepository
import com.desarrollodroide.adventurelog.core.testing.LocationsRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.testLocation
import com.desarrollodroide.adventurelog.feature.home.model.HomeUiState
import com.desarrollodroide.adventurelog.feature.home.viewmodel.HomeViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 首屏聚合、天气降级与保留下拉刷新的完整 ViewModel 测试。 */
class HomeDashboardRefreshTest {

    private val dispatcher = StandardTestDispatcher()

    private class Server(
        var dashboardAnswer: Either<ApiResponse, ChinaHomeDashboard>,
        var weatherAnswer: Either<ApiResponse, ChinaWeather> = Either.Right(testWeather),
        var adcodeWeatherAnswer: Either<ApiResponse, ChinaWeather> = Either.Right(testWeather),
        var reverseAnswer: Either<ApiResponse, ChinaReverseGeocodeResult> = Either.Right(
            ChinaReverseGeocodeResult(
                provider = "amap",
                degraded = false,
                adcode = "532801",
                city = "景洪市",
                lat = 22.0,
                lon = 100.8,
            )
        ),
    ) : ChinaRepositoryStub() {
        var dashboardCalls = 0
        val weatherCalls = mutableListOf<Pair<String?, String?>>()

        val reverseCalls = mutableListOf<Pair<Double, Double>>()

        override suspend fun getHomeDashboard(): Either<ApiResponse, ChinaHomeDashboard> =
            dashboardAnswer.also { dashboardCalls++ }

        override suspend fun getWeather(adcode: String?, city: String?): Either<ApiResponse, ChinaWeather> {
            weatherCalls += adcode to city
            return if (adcode == null) weatherAnswer else adcodeWeatherAnswer
        }

        override suspend fun reverseGeocode(
            lat: Double,
            lon: Double,
        ): Either<ApiResponse, ChinaReverseGeocodeResult> {
            reverseCalls += lat to lon
            return reverseAnswer
        }
    }

    private class FakeLocationsRepository(
        private val locations: List<Location>,
        private val gate: CompletableDeferred<Unit>? = null,
        private val error: ApiResponse? = null,
    ) : LocationsRepositoryStub() {
        override suspend fun getAllLocations(): Either<ApiResponse, List<Location>> {
            gate?.await()
            return error?.let { Either.Left(it) } ?: Either.Right(locations)
        }
    }

    private class MemorySnapshotStore : OfflineSnapshotStore {
        val values = mutableMapOf<String, String>()
        override fun readText(sanitizedKey: String): String? = values[sanitizedKey]
        override fun writeTextAtomically(sanitizedKey: String, content: String) { values[sanitizedKey] = content }
        override fun delete(sanitizedKey: String): Boolean = values.remove(sanitizedKey) != null
        override fun deleteAll() { values.clear() }
    }

    private fun dashboard(
        title: String = "云南行",
        destination: String? = "大理",
        status: String = "upcoming",
        daysOffset: Int = 5,
    ) = ChinaHomeDashboard(
        nextTrip = ChinaNextTripSummary(
            tripId = "trip-1",
            title = title,
            destination = destination,
            status = status,
            daysOffset = daysOffset,
        ),
        footprintSummary = ChinaFootprintSummary(visitedProvinces = 3, visitedCities = 8, visitedLocations = 25),
    )

    private fun viewModel(
        server: Server,
        cache: OfflineSnapshotCache? = null,
        locations: List<Location> = emptyList(),
        locationsGate: CompletableDeferred<Unit>? = null,
        locationsError: ApiResponse? = null,
        currentTimeMillis: () -> Long = { 0L },
    ) = HomeViewModel(
        getLocationsUseCase = GetLocationsUseCase(
            FakeLocationsRepository(locations, locationsGate, locationsError),
        ),
        chinaRepository = server,
        logoutUseCase = LogoutUseCase(FakeUserRepository(), FakeServerSession()),
        userRepository = FakeUserRepository(),
        initializeSessionUseCase = InitializeSessionUseCase(FakeUserRepository(), FakeServerSession()),
        endRejectedSessionsUseCase = EndRejectedSessionsUseCase(
            FakeServerSession(),
            LogoutUseCase(FakeUserRepository(), FakeServerSession()),
        ),
        snapshotCache = cache,
        currentTimeMillis = currentTimeMillis,
    )

    private fun HomeViewModel.success() = assertIs<HomeUiState.Success>(uiState.value)

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `first load maps dashboard and resolves destination weather`() = runTest(dispatcher) {
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server)
        testScheduler.advanceUntilIdle()

        val state = vm.success()
        assertEquals("云南行", state.dashboard.nextTrip?.title)
        assertEquals(3, state.dashboard.footprintSummary?.visitedProvinces)
        assertEquals(testWeather, state.weather)
        assertEquals(listOf<Pair<String?, String?>>(null to "大理"), server.weatherCalls)
        assertFalse(state.weatherLoadFailed)
    }

    @Test
    fun `numeric destination is queried as adcode`() = runTest(dispatcher) {
        val server = Server(Either.Right(dashboard(destination = "530102")))
        val vm = viewModel(server)
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Pair<String?, String?>>("530102" to null), server.weatherCalls)
        assertEquals(testWeather, vm.success().weather)
    }

    @Test
    fun `no trip is a valid empty state and does not request weather`() = runTest(dispatcher) {
        val server = Server(Either.Right(ChinaHomeDashboard()))
        val vm = viewModel(server)
        testScheduler.advanceUntilIdle()

        val state = vm.success()
        assertNull(state.dashboard.nextTrip)
        assertTrue(server.weatherCalls.isEmpty())
        assertFalse(state.isWeatherLoading)
    }

    @Test
    fun `weather failure keeps the dashboard visible`() = runTest(dispatcher) {
        val server = Server(
            dashboardAnswer = Either.Right(dashboard()),
            weatherAnswer = Either.Left(ApiResponse.IOException),
        )
        val vm = viewModel(server)
        testScheduler.advanceUntilIdle()

        val state = vm.success()
        assertEquals("云南行", state.dashboard.nextTrip?.title)
        assertNull(state.weather)
        assertTrue(state.weatherLoadFailed)
        assertFalse(state.isWeatherLoading)
    }

    @Test
    fun `pull to refresh replaces the dashboard with the latest answer`() = runTest(dispatcher) {
        val server = Server(Either.Right(dashboard(title = "云南行")))
        val vm = viewModel(server)
        testScheduler.advanceUntilIdle()

        server.dashboardAnswer = Either.Right(dashboard(title = "川西行"))
        vm.refreshDashboard()
        testScheduler.advanceUntilIdle()

        assertEquals("川西行", vm.success().dashboard.nextTrip?.title)
        assertEquals(2, server.dashboardCalls)
        assertFalse(vm.success().isRefreshing)
    }

    @Test
    fun `failed refresh keeps dashboard and weather on screen`() = runTest(dispatcher) {
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server)
        testScheduler.advanceUntilIdle()

        server.dashboardAnswer = Either.Left(ApiResponse.IOException)
        vm.refreshDashboard()
        testScheduler.advanceUntilIdle()

        val state = vm.success()
        assertEquals("云南行", state.dashboard.nextTrip?.title)
        assertEquals(testWeather, state.weather)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `home appearing during first load does not ask twice`() = runTest(dispatcher) {
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server)

        vm.refreshDashboard()
        testScheduler.advanceUntilIdle()

        assertEquals(1, server.dashboardCalls)
    }

    @Test
    fun `home reentry within fifteen minutes reuses dashboard and weather`() = runTest(dispatcher) {
        var now = 0L
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, currentTimeMillis = { now })
        testScheduler.advanceUntilIdle()

        now = 14 * 60 * 1000L
        vm.loadDashboard()
        testScheduler.advanceUntilIdle()

        assertEquals(1, server.dashboardCalls)
        assertEquals(1, server.weatherCalls.size)
    }

    @Test
    fun `home reentry after fifteen minutes refreshes dashboard and weather`() = runTest(dispatcher) {
        var now = 0L
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, currentTimeMillis = { now })
        testScheduler.advanceUntilIdle()

        now = 15 * 60 * 1000L
        vm.loadDashboard()
        testScheduler.advanceUntilIdle()

        assertEquals(2, server.dashboardCalls)
        assertEquals(2, server.weatherCalls.size)
    }

    @Test
    fun `pull refresh bypasses cache and debounces for thirty seconds`() = runTest(dispatcher) {
        var now = 0L
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, currentTimeMillis = { now })
        testScheduler.advanceUntilIdle()

        vm.refreshDashboard()
        testScheduler.advanceUntilIdle()
        vm.refreshDashboard()
        now = 29_999L
        vm.refreshDashboard()
        testScheduler.advanceUntilIdle()

        assertEquals(2, server.dashboardCalls)

        now = 30_000L
        vm.refreshDashboard()
        testScheduler.advanceUntilIdle()

        assertEquals(3, server.dashboardCalls)
        assertEquals(3, server.weatherCalls.size)
    }

    @Test
    fun `manual weather refresh bypasses cache and debounces for thirty seconds`() = runTest(dispatcher) {
        var now = 0L
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, currentTimeMillis = { now })
        testScheduler.advanceUntilIdle()

        vm.refreshWeather()
        testScheduler.advanceUntilIdle()
        vm.refreshWeather()
        now = 29_999L
        vm.refreshWeather()
        testScheduler.advanceUntilIdle()

        assertEquals(2, server.weatherCalls.size)

        now = 30_000L
        vm.refreshWeather()
        testScheduler.advanceUntilIdle()

        assertEquals(1, server.dashboardCalls)
        assertEquals(3, server.weatherCalls.size)
    }

    @Test
    fun `automatic dashboard refresh reuses independently fresh weather`() = runTest(dispatcher) {
        var now = 0L
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, currentTimeMillis = { now })
        testScheduler.advanceUntilIdle()

        now = 14 * 60 * 1000L
        vm.refreshWeather()
        testScheduler.advanceUntilIdle()
        now = 15 * 60 * 1000L
        vm.loadDashboard()
        testScheduler.advanceUntilIdle()

        assertEquals(2, server.dashboardCalls)
        assertEquals(2, server.weatherCalls.size)
        assertEquals(testWeather, vm.success().weather)
    }

    @Test
    fun `unchanged snapshot version marks an offline fallback`() = runTest(dispatcher) {
        val cache = OfflineSnapshotCache(store = MemorySnapshotStore(), clock = { 100L }, ioDispatcher = dispatcher)
        cache.put("home_dashboard", JsonPrimitive("cached"))
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, cache)
        testScheduler.advanceUntilIdle()

        assertTrue(vm.success().isOfflineSnapshot)
    }

    @Test
    fun `weather retry does not request the dashboard again`() = runTest(dispatcher) {
        val server = Server(
            dashboardAnswer = Either.Right(dashboard()),
            weatherAnswer = Either.Left(ApiResponse.IOException),
        )
        val vm = viewModel(server)
        testScheduler.advanceUntilIdle()
        server.weatherAnswer = Either.Right(testWeather)

        vm.refreshWeather()
        testScheduler.advanceUntilIdle()

        assertEquals(1, server.dashboardCalls)
        assertEquals(2, server.weatherCalls.size)
        assertEquals(testWeather, vm.success().weather)
        assertFalse(vm.success().weatherLoadFailed)
    }

    @Test
    fun `city weather failure retries with reverse geocoded trip adcode`() = runTest(dispatcher) {
        val tripLocation = testLocation("景洪酒店", id = "loc-1").copy(
            collections = listOf("trip-1"),
            latitude = "22.0",
            longitude = "100.8",
        )
        val server = Server(
            dashboardAnswer = Either.Right(dashboard(destination = "晴天度假酒店(西双版纳景洪告庄店)")),
            weatherAnswer = Either.Left(ApiResponse.HttpError),
        )
        val vm = viewModel(server, locations = listOf(tripLocation))
        testScheduler.advanceUntilIdle()

        assertEquals(listOf(22.0 to 100.8), server.reverseCalls)
        assertEquals(
            listOf(null to "晴天度假酒店(西双版纳景洪告庄店)", "532801" to null),
            server.weatherCalls,
        )
        assertEquals(testWeather, vm.success().weather)
        assertFalse(vm.success().weatherLoadFailed)
    }

    @Test
    fun `missing destination still resolves weather from the first valid trip coordinates`() = runTest(dispatcher) {
        val invalid = listOf(
            "91" to "100.8",
            "NaN" to "100.8",
            "22.0" to "181",
            "22.0" to "Infinity",
        ).mapIndexed { index, coords ->
            testLocation("无效坐标 $index", id = "loc-invalid-$index").copy(
                collections = listOf("trip-1"),
                latitude = coords.first,
                longitude = coords.second,
            )
        }
        val otherTrip = testLocation("其他行程", id = "loc-2").copy(
            collections = listOf("trip-2"),
            latitude = "1",
            longitude = "2",
        )
        val valid = testLocation("景洪酒店", id = "loc-1").copy(
            collections = listOf("trip-1"),
            latitude = "22.0",
            longitude = "100.8",
        )
        val server = Server(Either.Right(dashboard(destination = null)))
        val vm = viewModel(server, locations = invalid + listOf(otherTrip, valid))
        testScheduler.advanceUntilIdle()

        assertEquals(listOf(22.0 to 100.8), server.reverseCalls)
        assertEquals(listOf<Pair<String?, String?>>("532801" to null), server.weatherCalls)
        assertEquals(testWeather, vm.success().weather)
    }

    @Test
    fun `slow location loading does not hold back the main dashboard`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val locations = List(6) { index -> testLocation("地点 $index", id = "loc-$index") }
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, locations = locations, locationsGate = gate)

        testScheduler.runCurrent()
        val firstContent = vm.success()
        assertEquals("云南行", firstContent.dashboard.nextTrip?.title)
        assertNull(firstContent.dashboard.footprintSummary?.totalLocations)
        assertTrue(firstContent.isLocationCountLoading)
        assertTrue(firstContent.isWeatherLoading)
        assertTrue(server.weatherCalls.isEmpty())

        gate.complete(Unit)
        testScheduler.advanceUntilIdle()

        assertEquals(6, vm.success().dashboard.footprintSummary?.totalLocations)
        assertFalse(vm.success().isLocationCountLoading)
        assertEquals(testWeather, vm.success().weather)
    }

    @Test
    fun `home location total uses all locations instead of visited footprint count`() = runTest(dispatcher) {
        val locations = List(6) { index -> testLocation("地点 $index", id = "loc-$index") }
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, locations = locations)
        testScheduler.advanceUntilIdle()

        assertEquals(25, vm.success().dashboard.footprintSummary?.visitedLocations)
        assertEquals(6, vm.success().dashboard.footprintSummary?.totalLocations)
    }

    @Test
    fun `failed location loading never reuses visited count as the actual total`() = runTest(dispatcher) {
        val server = Server(Either.Right(dashboard()))
        val vm = viewModel(server, locationsError = ApiResponse.IOException)
        testScheduler.advanceUntilIdle()

        val state = vm.success()
        assertEquals(25, state.dashboard.footprintSummary?.visitedLocations)
        assertNull(state.dashboard.footprintSummary?.totalLocations)
        assertFalse(state.isLocationCountLoading)
    }

    private companion object {
        val testWeather = ChinaWeather(provider = "amap", city = "大理")
    }
}
