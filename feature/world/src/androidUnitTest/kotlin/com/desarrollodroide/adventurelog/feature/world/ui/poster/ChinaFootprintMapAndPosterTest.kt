package com.desarrollodroide.adventurelog.feature.world.ui.poster

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.adventurelog.china.ui.share.SHARE_CARDS_CACHE_DIR
import com.adventurelog.china.ui.share.shareCardCacheFile
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.LocalChinaExtRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintService
import com.desarrollodroide.adventurelog.core.data.local.LocalSpatialMatcher
import com.desarrollodroide.adventurelog.core.data.local.Wgs84Point
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.feature.world.viewmodel.LocalFootprintsViewModel
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class ChinaFootprintMapAndPosterTest {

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
    fun litProvinceSetMappingAndProvinceSelectionFilterWorkOffline() = runTest(testDispatcher) {
        var nextTime = 1_767_225_600_000L
        var seq = 0
        val viewModel = LocalFootprintsViewModel(
            footprintService = footprintService,
            chinaExtRepository = repository,
            catalogLoader = catalogLoader,
            ioDispatcher = testDispatcher,
            nowProvider = { nextTime += 1000L; nextTime },
            idGenerator = { seq += 1; "fp-$seq" },
        )
        advanceUntilIdle()

        assertEquals(34, viewModel.uiState.value.provincePolygons.map { it.province.adcode }.toSet().size)
        assertTrue(viewModel.uiState.value.litProvinceAdcodes.isEmpty())

        viewModel.addRegionCheckin("510107") // 四川省成都市武侯区 -> 510000
        advanceUntilIdle()
        viewModel.addRegionCheckin("北京市") // 110000
        advanceUntilIdle()
        viewModel.addCoordinateCheckin("31.2304", "121.4737") // 上海市 -> 310000
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(setOf("510000", "110000", "310000"), state.litProvinceAdcodes)
        assertEquals(1, state.provinceCheckinCounts["510000"])
        assertEquals(1, state.provinceCheckinCounts["110000"])
        assertEquals(1, state.provinceCheckinCounts["310000"])

        // 选择已点亮省份筛选打卡
        viewModel.selectProvince("510000")
        assertEquals("510000", viewModel.uiState.value.selectedProvinceAdcode)
        assertEquals(1, viewModel.uiState.value.filteredCheckins.size)
        assertEquals("510107", viewModel.uiState.value.filteredCheckins.first().adcode)

        // 再次点击同一省份取消筛选
        viewModel.selectProvince("510000")
        assertNull(viewModel.uiState.value.selectedProvinceAdcode)
        assertEquals(3, viewModel.uiState.value.filteredCheckins.size)

        // 未点亮省份不会覆盖当前选择
        viewModel.selectProvince("440000")
        assertNull(viewModel.uiState.value.selectedProvinceAdcode)
    }

    @Test
    fun mapProjectionAndHitTestResolveRealProvincePolygons() {
        val polygons = catalogLoader.provinces
        val bounds = computeChinaMapBounds(polygons)
        val viewport = computeChinaMapViewport(bounds, widthPx = 1000f, heightPx = 760f, paddingPx = 8f)

        val (beijingX, beijingY) = projectChinaPoint(
            point = Wgs84Point(lng = 116.4074, lat = 39.9042),
            bounds = bounds,
            viewport = viewport,
        )
        val beijingHit = hitTestChinaProvince(
            tapX = beijingX,
            tapY = beijingY,
            polygons = polygons,
            bounds = bounds,
            widthPx = 1000f,
            heightPx = 760f,
            paddingPx = 8f,
        )
        assertNotNull(beijingHit)
        assertEquals("110000", beijingHit.adcode)

        val (chengduX, chengduY) = projectChinaPoint(
            point = Wgs84Point(lng = 104.0665, lat = 30.5728),
            bounds = bounds,
            viewport = viewport,
        )
        val sichuanHit = hitTestChinaProvince(
            tapX = chengduX,
            tapY = chengduY,
            polygons = polygons,
            bounds = bounds,
            widthPx = 1000f,
            heightPx = 760f,
            paddingPx = 8f,
        )
        assertNotNull(sichuanHit)
        assertEquals("510000", sichuanHit.adcode)
    }

    @Test
    fun annualFootprintPosterDataAssemblyContainsStatsProvincesAndSignature() = runTest(testDispatcher) {
        var nextTime = 1_767_225_600_000L // 2026-01-01 UTC
        var seq = 0
        val viewModel = LocalFootprintsViewModel(
            footprintService = footprintService,
            chinaExtRepository = repository,
            catalogLoader = catalogLoader,
            ioDispatcher = testDispatcher,
            nowProvider = { nextTime += 60_000L; nextTime },
            idGenerator = { seq += 1; "poster-$seq" },
        )
        advanceUntilIdle()

        viewModel.addRegionCheckin("北京市")
        advanceUntilIdle()
        viewModel.addRegionCheckin("510107")
        advanceUntilIdle()
        viewModel.addScenicCheckin(viewModel.uiState.value.scenicSpots.first())
        advanceUntilIdle()
        viewModel.addRailCheckin(viewModel.uiState.value.railLines.first())
        advanceUntilIdle()
        viewModel.addHighwayCheckin(viewModel.uiState.value.nationalRoads.first())
        advanceUntilIdle()

        val posterData = buildLocalFootprintPosterData(
            state = viewModel.uiState.value,
            nowMillis = 1_798_300_800_000L, // 2026-12-27
        )
        assertEquals("2026 中国足迹长图", posterData.title)
        assertEquals(FOOTPRINT_POSTER_FOOTER, posterData.footerText)
        assertTrue(posterData.litProvinceAdcodes.containsAll(setOf("110000", "510000")))
        assertTrue(posterData.litProvinceNames.isNotEmpty())
        assertEquals(5, posterData.featuredCheckins.size)
        assertEquals(1, posterData.stats.scenicCount)
        assertEquals(1, posterData.stats.railCount)
        assertEquals(1, posterData.stats.highwayCount)

        val shareText = buildLocalFootprintPosterShareText(posterData)
        assertTrue(shareText.contains(FOOTPRINT_POSTER_FOOTER))
        assertTrue(shareText.contains("省级"))
        assertFalse(shareText.contains("QR", ignoreCase = true))
        assertFalse(shareText.contains("PDF", ignoreCase = true))

        val cacheFile = shareCardCacheFile(
            cacheDir = File("/tmp/cache"),
            fileName = localFootprintPosterFileName(123456L),
        )
        assertEquals(SHARE_CARDS_CACHE_DIR, cacheFile.parentFile?.name)
        assertEquals("footprint_poster_123456.png", cacheFile.name)
    }
}
