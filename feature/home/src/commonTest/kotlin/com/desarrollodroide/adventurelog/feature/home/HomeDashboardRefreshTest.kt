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
import com.desarrollodroide.adventurelog.core.model.ChinaWeather
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.core.testing.FakeServerSession
import com.desarrollodroide.adventurelog.core.testing.FakeUserRepository
import com.desarrollodroide.adventurelog.core.testing.LocationsRepositoryStub
import com.desarrollodroide.adventurelog.feature.home.model.HomeUiState
import com.desarrollodroide.adventurelog.feature.home.viewmodel.HomeViewModel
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
    ) : ChinaRepositoryStub() {
        var dashboardCalls = 0
        val weatherCalls = mutableListOf<Pair<String?, String?>>()

        override suspend fun getHomeDashboard(): Either<ApiResponse, ChinaHomeDashboard> =
            dashboardAnswer.also { dashboardCalls++ }

        override suspend fun getWeather(adcode: String?, city: String?): Either<ApiResponse, ChinaWeather> {
            weatherCalls += adcode to city
            return weatherAnswer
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

    private fun viewModel(server: Server, cache: OfflineSnapshotCache? = null) = HomeViewModel(
        getLocationsUseCase = GetLocationsUseCase(object : LocationsRepositoryStub() {}),
        chinaRepository = server,
        logoutUseCase = LogoutUseCase(FakeUserRepository(), FakeServerSession()),
        userRepository = FakeUserRepository(),
        initializeSessionUseCase = InitializeSessionUseCase(FakeUserRepository(), FakeServerSession()),
        endRejectedSessionsUseCase = EndRejectedSessionsUseCase(
            FakeServerSession(),
            LogoutUseCase(FakeUserRepository(), FakeServerSession()),
        ),
        snapshotCache = cache,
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
    fun `unchanged snapshot version marks an offline fallback`() = runTest(dispatcher) {
        val cache = OfflineSnapshotCache(store = MemorySnapshotStore(), clock = { 100L })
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

    private companion object {
        val testWeather = ChinaWeather(provider = "amap", city = "大理")
    }
}
