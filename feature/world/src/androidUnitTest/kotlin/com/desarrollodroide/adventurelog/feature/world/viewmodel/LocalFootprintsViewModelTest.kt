package com.desarrollodroide.adventurelog.feature.world.viewmodel

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.LocalChinaExtRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintService
import com.desarrollodroide.adventurelog.core.data.local.LocalSpatialMatcher
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintCheckinRecord
import kotlin.test.assertFalse
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LocalFootprintsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: AdventureLogLocalDatabase
    private lateinit var repository: LocalChinaExtRepository
    private lateinit var catalogLoader: ChinaStaticCatalogLoader
    private lateinit var footprintService: LocalFootprintService

    private fun resolveAssetsDir(): File =
        generateSequence(File("").absoluteFile) { it.parentFile }
            .map { it.resolve("composeApp/src/androidMain/assets/china_static") }
            .first { it.isDirectory }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        AdventureLogLocalDatabase.Schema.create(driver)
        database = AdventureLogLocalDatabase(driver)
        repository = LocalChinaExtRepository(database, testDispatcher)
        val assets = resolveAssetsDir()
        catalogLoader = ChinaStaticCatalogLoader { assets.resolve(it).inputStream() }
        val matcher = LocalSpatialMatcher { catalogLoader.provinces }
        footprintService = LocalFootprintService(repository, matcher, testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
        Dispatchers.resetMain()
    }

    @Test
    fun offlineRegionCoordinateCatalogCheckinsAndDeleteRefreshStats() = runTest(testDispatcher) {
        var nextTime = 1_700_000_000_000L
        var seq = 0
        val viewModel = LocalFootprintsViewModel(
            footprintService = footprintService,
            chinaExtRepository = repository,
            catalogLoader = catalogLoader,
            ioDispatcher = testDispatcher,
            computeDispatcher = testDispatcher,
            nowProvider = { nextTime += 1000L; nextTime },
            idGenerator = { seq += 1; "checkin-$seq" },
        )
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.stats.totalCheckins)
        assertEquals(34, viewModel.uiState.value.stats.totalProvinces)
        assertTrue(viewModel.uiState.value.scenicSpots.isNotEmpty())
        assertTrue(viewModel.uiState.value.railLines.isNotEmpty())
        assertTrue(viewModel.uiState.value.nationalRoads.isNotEmpty())

        var regionDone = false
        viewModel.addRegionCheckin("510107") { regionDone = true }
        advanceUntilIdle()
        assertTrue(regionDone)
        assertEquals(1, viewModel.uiState.value.stats.provinceCount)
        assertEquals(1, viewModel.uiState.value.stats.cityCount)
        assertEquals(1, viewModel.uiState.value.stats.districtCount)

        viewModel.addRegionCheckin("北京市")
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.stats.provinceCount)

        var coordDone = false
        viewModel.addCoordinateCheckin("31.2304", "121.4737") { coordDone = true }
        advanceUntilIdle()
        assertTrue(coordDone)
        assertEquals(3, viewModel.uiState.value.stats.provinceCount)
        assertNull(viewModel.uiState.value.formError)

        viewModel.addCoordinateCheckin("35.6762", "139.6503")
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.formError)
        assertEquals(3, viewModel.uiState.value.stats.provinceCount)

        viewModel.addScenicCheckin(viewModel.uiState.value.scenicSpots.first())
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.stats.scenicCount)

        viewModel.addRailCheckin(viewModel.uiState.value.railLines.first())
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.stats.railCount)

        viewModel.addHighwayCheckin(viewModel.uiState.value.nationalRoads.first())
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.stats.highwayCount)

        val beforeDelete = viewModel.uiState.value.stats.totalCheckins
        assertEquals(6, beforeDelete)

        val targetId = viewModel.uiState.value.checkins.first { it.adcode == "510107" }.id
        viewModel.deleteCheckin(targetId)
        advanceUntilIdle()
        assertEquals(beforeDelete - 1, viewModel.uiState.value.stats.totalCheckins)
        assertEquals(0, viewModel.uiState.value.stats.districtCount)
    }

    @Test
    fun invalidSixDigitAdcodeProvincePrefixIsRejectedAndValid34ProvincesAccepted() = runTest(testDispatcher) {
        val viewModel = LocalFootprintsViewModel(
            footprintService = footprintService,
            chinaExtRepository = repository,
            catalogLoader = catalogLoader,
            ioDispatcher = testDispatcher,
            computeDispatcher = testDispatcher,
        )
        advanceUntilIdle()

        assertEquals(34, LocalFootprintsViewModel.VALID_PROVINCE_PREFIXES.size)
        assertFalse(LocalFootprintsViewModel.isValidChinaAdcode("000000"))
        assertFalse(LocalFootprintsViewModel.isValidChinaAdcode("999999"))
        assertFalse(LocalFootprintsViewModel.isValidChinaAdcode("190101"))
        assertTrue(LocalFootprintsViewModel.isValidChinaAdcode("510107"))
        assertTrue(LocalFootprintsViewModel.isValidChinaAdcode("710000"))
        assertTrue(LocalFootprintsViewModel.isValidChinaAdcode("810000"))
        assertTrue(LocalFootprintsViewModel.isValidChinaAdcode("820000"))

        var invalidSucceeded = false
        viewModel.addRegionCheckin("990101") { invalidSucceeded = true }
        advanceUntilIdle()

        assertFalse(invalidSucceeded)
        assertNotNull(viewModel.uiState.value.formError)
        assertEquals(0, viewModel.uiState.value.stats.totalCheckins)

        var validSucceeded = false
        viewModel.addRegionCheckin("141028") { validSucceeded = true }
        advanceUntilIdle()

        assertTrue(validSucceeded)
        assertNull(viewModel.uiState.value.formError)
        assertEquals(1, viewModel.uiState.value.stats.totalCheckins)
    }

    @Test
    fun observeCheckinsErrorSupportsExplicitRetryResubscription() = runTest(testDispatcher) {
        var attempts = 0
        val record = LocalFootprintCheckinRecord(
            id = "retry-1",
            adcode = "110101",
            provinceCode = "110000",
            cityCode = "110100",
            districtCode = "110101",
            checkedAt = 1_700_000_000_000L,
            source = "manual_region",
        )
        val viewModel = LocalFootprintsViewModel(
            footprintService = footprintService,
            chinaExtRepository = repository,
            catalogLoader = catalogLoader,
            ioDispatcher = testDispatcher,
            computeDispatcher = testDispatcher,
            observeCheckinsFlow = {
                flow {
                    attempts += 1
                    if (attempts == 1) {
                        throw IllegalStateException("模拟数据库短暂异常")
                    }
                    emit(listOf(record))
                }
            },
        )
        advanceUntilIdle()

        assertEquals(1, attempts)
        assertEquals("模拟数据库短暂异常", viewModel.uiState.value.observeError)
        assertEquals(0, viewModel.uiState.value.stats.totalCheckins)

        viewModel.retryObserveCheckins()
        advanceUntilIdle()

        assertEquals(2, attempts)
        assertNull(viewModel.uiState.value.observeError)
        assertEquals(1, viewModel.uiState.value.stats.totalCheckins)
        assertEquals(1, viewModel.uiState.value.stats.provinceCount)
    }
}
