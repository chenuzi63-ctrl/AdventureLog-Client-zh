package com.desarrollodroide.adventurelog.feature.locations.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.desarrollodroide.adventurelog.core.data.LocalCategoryRepository
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaAttachmentRepository
import com.desarrollodroide.adventurelog.core.data.LocalMediaStorage
import com.desarrollodroide.adventurelog.core.data.LocalVisitRepository
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.GeocodingSource
import com.desarrollodroide.adventurelog.core.data.local.LocalChinaExtRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintCheckinRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintService
import com.desarrollodroide.adventurelog.core.data.local.LocalPoiResult
import com.desarrollodroide.adventurelog.core.data.local.LocalReverseGeocodeResult
import com.desarrollodroide.adventurelog.core.data.local.LocalSpatialMatcher
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import java.io.File
import java.nio.file.Files
import java.util.TimeZone as JvmTimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class LocalPlacesP1FixesTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: AdventureLogLocalDatabase
    private lateinit var tempDir: File
    private lateinit var mediaStorage: LocalMediaStorage
    private lateinit var locationRepo: LocalLocationRepository
    private lateinit var categoryRepo: LocalCategoryRepository
    private lateinit var visitRepo: LocalVisitRepository
    private lateinit var mediaRepo: LocalMediaAttachmentRepository
    private lateinit var chinaExtRepo: LocalChinaExtRepository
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
        tempDir = Files.createTempDirectory("local_places_p1_test").toFile()
        mediaStorage = LocalMediaStorage(tempDir)
        categoryRepo = LocalCategoryRepository(database)
        visitRepo = LocalVisitRepository(database, mediaStorage)
        mediaRepo = LocalMediaAttachmentRepository(database, mediaStorage)
        locationRepo = LocalLocationRepository(database, mediaStorage)
        chinaExtRepo = LocalChinaExtRepository(database, testDispatcher)
        val assets = resolveAssetsDir()
        catalogLoader = ChinaStaticCatalogLoader { assets.resolve(it).inputStream() }
        val matcher = LocalSpatialMatcher { catalogLoader.provinces }
        footprintService = LocalFootprintService(chinaExtRepo, matcher, testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
        tempDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    @Test
    fun jvmSystemDefaultTimeZoneFixesBeijingEarlyMorningDate() {
        val original = JvmTimeZone.getDefault()
        try {
            // 2026-04-30T16:30:00Z == 2026-05-01 00:30:00 Asia/Shanghai
            val utcInstantMillis = 1_777_566_600_000L

            JvmTimeZone.setDefault(JvmTimeZone.getTimeZone("UTC"))
            assertEquals("2026-04-30", formatEpochMillisAsIsoDate(utcInstantMillis))

            JvmTimeZone.setDefault(JvmTimeZone.getTimeZone("Asia/Shanghai"))
            assertEquals("2026-05-01", formatEpochMillisAsIsoDate(utcInstantMillis))
            val parsedMay1 = assertNotNull(parseIsoDateToEpochMillis("2026-05-01"))
            assertEquals("2026-05-01", formatEpochMillisAsIsoDate(parsedMay1))
        } finally {
            JvmTimeZone.setDefault(original)
        }
    }

    @Test
    fun mergePoiCandidatesKeepsSameNameAcrossProvincesSuchAsHukouWaterfall() {
        val shanxiHukou = LocalPoiCandidate(
            id = "amap-shanxi-hukou",
            name = "壶口瀑布",
            address = "山西省临汾市吉县壶口镇",
            displayName = "壶口瀑布 · 山西省临汾市吉县",
            latitude = 36.1480,
            longitude = 110.4460,
            adcode = "141028",
            source = LocalPoiCandidateSource.AMAP,
        )
        val shaanxiHukou = LocalPoiCandidate(
            id = "local-shaanxi-hukou",
            name = "壶口瀑布",
            address = "陕西省延安市宜川县壶口镇",
            displayName = "壶口瀑布 · 陕西省延安市宜川县",
            latitude = 36.1476,
            longitude = 110.4445,
            adcode = "610630",
            source = LocalPoiCandidateSource.LOCAL,
        )
        val shanxiDuplicate = LocalPoiCandidate(
            id = "local-shanxi-hukou",
            name = "壶口瀑布",
            address = "山西省临汾市吉县",
            displayName = "壶口瀑布（5A）· 山西省临汾市吉县",
            latitude = 36.1481,
            longitude = 110.4462,
            adcode = "141028",
            source = LocalPoiCandidateSource.LOCAL,
        )

        val merged = mergePoiCandidates(
            online = listOf(shanxiHukou),
            local = listOf(shanxiDuplicate, shaanxiHukou),
        )

        assertEquals(2, merged.size)
        assertTrue(merged.any { it.adcode == "141028" })
        assertTrue(merged.any { it.adcode == "610630" })
    }

    @Test
    fun searchPoiEmitsLocalCatalogImmediatelyBeforeSlowOnlineResponseAndMergesIncrementally() =
        runTest(testDispatcher) {
            val onlineDeferred = CompletableDeferred<Result<List<LocalPoiResult>>>()
            val vm = LocalPlacesViewModel(
                locationRepository = locationRepo,
                categoryRepository = categoryRepo,
                visitRepository = visitRepo,
                mediaAttachmentRepository = mediaRepo,
                mediaStorage = mediaStorage,
                footprintService = footprintService,
                staticCatalogLoader = catalogLoader,
                ioDispatcher = testDispatcher,
                chinaExtRepository = chinaExtRepo,
                poiSearcher = { _, _ -> onlineDeferred.await() },
            )
            advanceUntilIdle()

            vm.searchPoi("杭州")
            runCurrent()

            val intermediate = vm.poiSearchState.value
            assertTrue(intermediate.isSearching, "online search should still be running")
            assertTrue(intermediate.results.isNotEmpty(), "local static candidates must emit immediately")
            assertTrue(intermediate.results.all { it.source == LocalPoiCandidateSource.LOCAL })

            onlineDeferred.complete(
                Result.success(
                    listOf(
                        LocalPoiResult(
                            id = "amap-hz-station",
                            name = "杭州东站",
                            address = "浙江省杭州市上城区天城路1号",
                            displayName = "杭州东站 · 浙江省杭州市上城区",
                            latitude = 30.2910,
                            longitude = 120.2130,
                            adcode = "330102",
                            source = GeocodingSource.AMAP,
                        ),
                    ),
                ),
            )
            advanceUntilIdle()

            val finalState = vm.poiSearchState.value
            assertFalse(finalState.isSearching)
            assertEquals("杭州东站", finalState.results.first().name)
            assertTrue(finalState.results.any { it.source == LocalPoiCandidateSource.LOCAL })
        }

    @Test
    fun reverseGeocodeGenerationGuardDropsStaleResponseAfterManualCoordChange() =
        runTest(testDispatcher) {
            val firstGeo = CompletableDeferred<Result<LocalReverseGeocodeResult>>()
            val vm = LocalPlacesViewModel(
                locationRepository = locationRepo,
                categoryRepository = categoryRepo,
                visitRepository = visitRepo,
                mediaAttachmentRepository = mediaRepo,
                mediaStorage = mediaStorage,
                ioDispatcher = testDispatcher,
                chinaExtRepository = chinaExtRepo,
                reverseGeocoder = { _, _ -> firstGeo.await() },
            )
            advanceUntilIdle()

            var appliedResult: LocalReverseGeocodeResult? = null
            vm.reverseGeocode(
                latitude = 30.25,
                longitude = 120.14,
                shouldApply = { _, _ -> true },
                onResult = { appliedResult = it },
            )
            runCurrent()
            assertTrue(vm.poiSearchState.value.isReverseGeocoding)

            vm.invalidateReverseGeocode()
            assertFalse(vm.poiSearchState.value.isReverseGeocoding)

            firstGeo.complete(
                Result.success(
                    LocalReverseGeocodeResult(
                        latitude = 30.25,
                        longitude = 120.14,
                        displayName = "浙江省杭州市西湖区",
                        adcode = "330106",
                        source = GeocodingSource.AMAP,
                        fetchedAtEpochMs = 1_700_000_000_000L,
                    ),
                ),
            )
            advanceUntilIdle()

            assertNull(appliedResult, "stale reverse geocode result must not overwrite edited coordinates")
        }

    @Test
    fun savePlaceIdempotencyAndAutoFootprintSyncConsistency() = runTest(testDispatcher) {
        val vm = LocalPlacesViewModel(
            locationRepository = locationRepo,
            categoryRepository = categoryRepo,
            visitRepository = visitRepo,
            mediaAttachmentRepository = mediaRepo,
            mediaStorage = mediaStorage,
            footprintService = footprintService,
            ioDispatcher = testDispatcher,
            chinaExtRepository = chinaExtRepo,
        )
        advanceUntilIdle()

        chinaExtRepo.upsertCheckin(
            LocalFootprintCheckinRecord(
                id = "manual-1",
                adcode = "330106",
                provinceCode = "330000",
                cityCode = "330100",
                districtCode = "330106",
                checkedAt = 1_700_000_000_000L,
                source = "manual_region",
            ),
        )

        val stableDraft = LocalPlaceEditorDraft(
            id = "place-stable-1",
            name = "西湖",
            address = "浙江省杭州市西湖区",
            latitudeText = "30.25",
            longitudeText = "120.14",
            adcode = "330106",
            isVisited = false,
            isNew = true,
        )
        vm.savePlace(stableDraft)
        assertTrue(vm.uiState.value.isSaving)
        vm.savePlace(stableDraft)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isSaving)
        assertEquals(1, vm.uiState.value.places.size)
        assertNull(chinaExtRepo.getCheckin("place-place-stable-1"))

        val historicalDate = "2025-05-01"
        val expectedHistoricalMillis = assertNotNull(parseIsoDateToEpochMillis(historicalDate))
        vm.addVisit("place-stable-1", historicalDate, "五一出行")
        advanceUntilIdle()

        val autoCheckinAfterVisit = assertNotNull(chinaExtRepo.getCheckin("place-place-stable-1"))
        assertEquals(expectedHistoricalMillis, autoCheckinAfterVisit.checkedAt)

        vm.savePlace(
            vm.uiState.value.places.first().toEditorDraft().copy(description = "更新后的备注"),
        )
        advanceUntilIdle()

        val autoCheckinAfterEdit = assertNotNull(chinaExtRepo.getCheckin("place-place-stable-1"))
        assertEquals(expectedHistoricalMillis, autoCheckinAfterEdit.checkedAt)

        val visitId = visitRepo.list("place-stable-1").single().id
        vm.deleteVisit("place-stable-1", visitId)
        advanceUntilIdle()

        assertNull(chinaExtRepo.getCheckin("place-place-stable-1"))
        assertNotNull(chinaExtRepo.getCheckin("manual-1"))
        assertFalse(vm.uiState.value.places.single().isVisited)

        vm.toggleVisited("place-stable-1")
        advanceUntilIdle()
        assertNotNull(chinaExtRepo.getCheckin("place-place-stable-1"))

        vm.toggleVisited("place-stable-1")
        advanceUntilIdle()
        assertNull(chinaExtRepo.getCheckin("place-place-stable-1"))
        assertNotNull(chinaExtRepo.getCheckin("manual-1"))
    }
}
