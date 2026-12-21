package com.desarrollodroide.adventurelog.feature.world

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRecord
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRequest
import com.desarrollodroide.adventurelog.core.model.FootprintSummary
import com.desarrollodroide.adventurelog.core.model.FootprintTopProvince
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord
import com.desarrollodroide.adventurelog.core.testing.ChinaRepositoryStub
import com.desarrollodroide.adventurelog.feature.world.ui.state.FootprintSection
import com.desarrollodroide.adventurelog.feature.world.ui.state.ScenicFilter
import com.desarrollodroide.adventurelog.feature.world.ui.state.WorldUiState
import com.desarrollodroide.adventurelog.feature.world.ui.state.toShareText
import com.desarrollodroide.adventurelog.feature.world.viewmodel.WorldViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** F3 中国式足迹打卡中心的 ViewModel 行为。 */
class WorldViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private class FakeFootprintRepository(
        scenic: List<ScenicSpotRecord> = defaultScenicSpots(),
        rail: List<TransportLineRecord> = defaultRailLines(),
        roads: List<TransportLineRecord> = defaultNationalRoads(),
    ) : ChinaRepositoryStub() {

        var scenicSpots: List<ScenicSpotRecord> = scenic
        var railLines: List<TransportLineRecord> = rail
        var nationalRoads: List<TransportLineRecord> = roads

        var baseSummary: FootprintSummary = FootprintSummary(
            provincesCount = 3,
            provincesTotal = 34,
            citiesCount = 5,
            districtsCount = 8,
            litProvinceAdcodes = listOf("510000", "530000", "110000"),
        )

        val annualReports: Map<Int, AnnualFootprintReport> = mapOf(
            2026 to AnnualFootprintReport(
                year = 2026,
                newProvincesCount = 3,
                newCitiesCount = 5,
                newDistrictsCount = 8,
                newScenicCount = 2,
                newLinesCount = 3,
                travelDays = 14,
                topProvinces = listOf(
                    FootprintTopProvince("510000", "四川省", 5, 6),
                    FootprintTopProvince("530000", "云南省", 3, 3),
                ),
            ),
            2025 to AnnualFootprintReport(
                year = 2025,
                newProvincesCount = 1,
                newCitiesCount = 2,
                newDistrictsCount = 2,
                newScenicCount = 1,
                newLinesCount = 1,
                travelDays = 6,
                topProvinces = listOf(FootprintTopProvince("530000", "云南省", 3, 3)),
            ),
            2024 to AnnualFootprintReport(year = 2024, travelDays = 2),
        )

        val scenicCalls = mutableListOf<Triple<String?, String?, Boolean?>>()
        val transportKinds = mutableListOf<String>()
        val checkInRequests = mutableListOf<FootprintCheckInRequest>()
        val deletedCheckInIds = mutableListOf<String>()
        val annualYears = mutableListOf<Int?>()
        var nextCheckInError: ApiResponse? = null
        private var nextId = 1

        private fun currentSummary(): FootprintSummary = baseSummary.copy(
            scenic5aCount = scenicSpots.count { it.checkedIn && it.level.equals("5A", ignoreCase = true) },
            scenic4aCount = scenicSpots.count { it.checkedIn && it.level.equals("4A", ignoreCase = true) },
            railLinesCount = railLines.count { it.checkedIn },
            nationalRoadsCount = nationalRoads.count { it.checkedIn },
        )

        override suspend fun getFootprintSummary(): Either<ApiResponse, FootprintSummary> =
            Either.Right(currentSummary())

        override suspend fun getScenicFootprints(
            level: String?,
            province: String?,
            checkedIn: Boolean?,
        ): Either<ApiResponse, List<ScenicSpotRecord>> {
            scenicCalls += Triple(level, province, checkedIn)
            val filtered = scenicSpots.filter { spot ->
                (level == null || spot.level.equals(level, ignoreCase = true)) &&
                    (checkedIn == null || spot.checkedIn == checkedIn)
            }
            return Either.Right(filtered)
        }

        override suspend fun getTransportFootprints(kind: String): Either<ApiResponse, List<TransportLineRecord>> {
            transportKinds += kind
            return when (kind) {
                "rail_line" -> Either.Right(railLines)
                "national_road" -> Either.Right(nationalRoads)
                else -> Either.Left(ApiResponse.HttpError)
            }
        }

        override suspend fun createFootprintCheckIn(
            request: FootprintCheckInRequest,
        ): Either<ApiResponse, FootprintCheckInRecord> {
            checkInRequests += request
            nextCheckInError?.let { return Either.Left(it) }
            val id = "checkin-${nextId++}"
            val date = "2026-12-19"
            when (request.kind) {
                "scenic" -> scenicSpots = scenicSpots.map { spot ->
                    if (spot.id == request.targetCode) {
                        spot.copy(checkedIn = true, checkInId = id, checkInDate = date)
                    } else {
                        spot
                    }
                }
                "rail_line" -> railLines = railLines.map { line ->
                    if (line.code == request.targetCode) {
                        line.copy(checkedIn = true, checkInId = id, checkInDate = date)
                    } else {
                        line
                    }
                }
                "national_road" -> nationalRoads = nationalRoads.map { line ->
                    if (line.code == request.targetCode) {
                        line.copy(checkedIn = true, checkInId = id, checkInDate = date)
                    } else {
                        line
                    }
                }
            }
            return Either.Right(
                FootprintCheckInRecord(
                    id = id,
                    kind = request.kind,
                    targetCode = request.targetCode,
                    visitedDate = date,
                )
            )
        }

        override suspend fun deleteFootprintCheckIn(checkInId: String): Either<ApiResponse, Unit> {
            deletedCheckInIds += checkInId
            nextCheckInError?.let { return Either.Left(it) }
            scenicSpots = scenicSpots.map {
                if (it.checkInId == checkInId) it.copy(checkedIn = false, checkInId = null, checkInDate = null) else it
            }
            railLines = railLines.map {
                if (it.checkInId == checkInId) it.copy(checkedIn = false, checkInId = null, checkInDate = null) else it
            }
            nationalRoads = nationalRoads.map {
                if (it.checkInId == checkInId) it.copy(checkedIn = false, checkInId = null, checkInDate = null) else it
            }
            return Either.Right(Unit)
        }

        override suspend fun getAnnualFootprintReport(year: Int?): Either<ApiResponse, AnnualFootprintReport> {
            annualYears += year
            val resolved = year ?: 2026
            return Either.Right(annualReports[resolved] ?: AnnualFootprintReport(year = resolved))
        }
    }

    private fun viewModel(repo: FakeFootprintRepository, year: Int = 2026) = WorldViewModel(
        chinaRepository = repo,
        currentYearProvider = { year },
    )

    @Test
    fun loadsSummaryAndDefaultSectionThenLazyLoadsAndCachesOtherSections() = runTest(dispatcher) {
        val repo = FakeFootprintRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(3, state.summary?.provincesCount)
        assertEquals(34, state.summary?.provincesTotal)
        assertEquals(5, state.summary?.citiesCount)
        assertEquals(8, state.summary?.districtsCount)
        assertEquals(4, state.scenicSpots.size)
        assertTrue(state.railLines.isEmpty())
        assertTrue(state.nationalRoads.isEmpty())
        assertNull(state.annualReport)
        assertEquals(Triple<String?, String?, Boolean?>(null, null, null), repo.scenicCalls.single())
        assertTrue(repo.transportKinds.isEmpty())
        assertTrue(repo.annualYears.isEmpty())

        vm.onSectionSelected(FootprintSection.RAIL)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.railLines.size)
        assertEquals(listOf("rail_line"), repo.transportKinds)

        vm.onSectionSelected(FootprintSection.ROAD)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.nationalRoads.size)
        assertEquals(listOf("rail_line", "national_road"), repo.transportKinds)

        vm.onSectionSelected(FootprintSection.ANNUAL)
        advanceUntilIdle()
        assertEquals(14, vm.uiState.value.annualReport?.travelDays)
        assertEquals<List<Int?>>(listOf(2026), repo.annualYears)

        vm.onSectionSelected(FootprintSection.RAIL)
        advanceUntilIdle()
        assertEquals(listOf("rail_line", "national_road"), repo.transportKinds)

        val current = vm.uiState.value
        assertFalse(current.summaryLoading)
        assertFalse(current.scenicLoading)
        assertFalse(current.railLoading)
        assertFalse(current.nationalRoadsLoading)
        assertFalse(current.annualLoading)
        assertNull(current.summaryError)
        assertNull(current.scenicError)
        assertNull(current.railError)
        assertNull(current.nationalRoadsError)
        assertNull(current.annualError)
    }

    @Test
    fun scenicFiltersQueryTheRepositoryAndKeepOnlyMatchingSpots() = runTest(dispatcher) {
        val repo = FakeFootprintRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()
        assertEquals(4, vm.uiState.value.scenicSpots.size)

        vm.onScenicFilterSelected(ScenicFilter.LEVEL_5A)
        advanceUntilIdle()
        assertEquals(Triple<String?, String?, Boolean?>("5A", null, null), repo.scenicCalls.last())
        assertEquals(ScenicFilter.LEVEL_5A, vm.uiState.value.scenicFilter)
        assertEquals(2, vm.uiState.value.scenicSpots.size)
        assertTrue(vm.uiState.value.scenicSpots.all { it.level == "5A" })

        vm.onScenicFilterSelected(ScenicFilter.LEVEL_4A)
        advanceUntilIdle()
        assertEquals(Triple<String?, String?, Boolean?>("4A", null, null), repo.scenicCalls.last())
        assertEquals(2, vm.uiState.value.scenicSpots.size)
        assertTrue(vm.uiState.value.scenicSpots.all { it.level == "4A" })

        vm.onScenicFilterSelected(ScenicFilter.CHECKED_IN)
        advanceUntilIdle()
        assertEquals(Triple<String?, String?, Boolean?>(null, null, true), repo.scenicCalls.last())
        assertTrue(vm.uiState.value.scenicSpots.isNotEmpty())
        assertTrue(vm.uiState.value.scenicSpots.all { it.checkedIn })

        vm.onScenicFilterSelected(ScenicFilter.ALL)
        advanceUntilIdle()
        assertEquals(Triple<String?, String?, Boolean?>(null, null, null), repo.scenicCalls.last())
        assertEquals(4, vm.uiState.value.scenicSpots.size)

        // 重复点击当前筛选不应重复请求。
        val calls = repo.scenicCalls.size
        vm.onScenicFilterSelected(ScenicFilter.ALL)
        advanceUntilIdle()
        assertEquals(calls, repo.scenicCalls.size)

        vm.onSectionSelected(FootprintSection.RAIL)
        assertEquals(FootprintSection.RAIL, vm.uiState.value.selectedSection)
        vm.onSectionSelected(FootprintSection.ROAD)
        assertEquals(FootprintSection.ROAD, vm.uiState.value.selectedSection)
        vm.onSectionSelected(FootprintSection.ANNUAL)
        assertEquals(FootprintSection.ANNUAL, vm.uiState.value.selectedSection)
        advanceUntilIdle()
    }

    @Test
    fun scenicCheckInAndUndoUpdateTheListAndOverviewCounts() = runTest(dispatcher) {
        val repo = FakeFootprintRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()
        val target = vm.uiState.value.scenicSpots.first { it.id == "SC-5A-2" }
        assertFalse(target.checkedIn)
        assertEquals(1, vm.uiState.value.summary?.scenic5aCount)

        vm.onToggleScenicCheckIn(target)
        advanceUntilIdle()

        val checkIn = repo.checkInRequests.single()
        assertEquals("scenic", checkIn.kind)
        assertEquals("SC-5A-2", checkIn.targetCode)

        val checked = vm.uiState.value.scenicSpots.first { it.id == "SC-5A-2" }
        assertTrue(checked.checkedIn)
        assertNotNull(checked.checkInId)
        assertEquals("2026-12-19", checked.checkInDate)
        assertEquals(2, vm.uiState.value.summary?.scenic5aCount)
        assertTrue(vm.uiState.value.pendingTargets.isEmpty())
        assertNull(vm.uiState.value.notice)

        vm.onToggleScenicCheckIn(checked)
        advanceUntilIdle()

        assertEquals(listOf("checkin-1"), repo.deletedCheckInIds)
        val unchecked = vm.uiState.value.scenicSpots.first { it.id == "SC-5A-2" }
        assertFalse(unchecked.checkedIn)
        assertNull(unchecked.checkInId)
        assertNull(unchecked.checkInDate)
        assertEquals(1, vm.uiState.value.summary?.scenic5aCount)
        assertTrue(vm.uiState.value.pendingTargets.isEmpty())
    }

    @Test
    fun cancellingFromTheCheckedInFilterRemovesTheSpotAndUpdatesCounts() = runTest(dispatcher) {
        val repo = FakeFootprintRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()

        vm.onScenicFilterSelected(ScenicFilter.CHECKED_IN)
        advanceUntilIdle()
        val checked = vm.uiState.value.scenicSpots.first { it.id == "SC-5A-1" }
        val before = vm.uiState.value.scenicSpots.size
        assertEquals(2, before)
        assertEquals(1, vm.uiState.value.summary?.scenic5aCount)

        vm.onToggleScenicCheckIn(checked)
        advanceUntilIdle()

        assertEquals(before - 1, vm.uiState.value.scenicSpots.size)
        assertTrue(vm.uiState.value.scenicSpots.none { it.id == "SC-5A-1" })
        assertEquals(0, vm.uiState.value.summary?.scenic5aCount)
        assertEquals(listOf("checkin-seed-1"), repo.deletedCheckInIds)
    }

    @Test
    fun railAndRoadCheckInsUseTheirOwnKindsAndUpdateOverview() = runTest(dispatcher) {
        val repo = FakeFootprintRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()
        vm.onSectionSelected(FootprintSection.RAIL)
        advanceUntilIdle()
        vm.onSectionSelected(FootprintSection.ROAD)
        advanceUntilIdle()
        val rail = vm.uiState.value.railLines.first { it.code == "HSR_CHENGYU" }
        val road = vm.uiState.value.nationalRoads.first { it.code == "G317" }
        assertFalse(rail.checkedIn)
        assertFalse(road.checkedIn)

        vm.onToggleRailLine(rail)
        advanceUntilIdle()
        assertEquals("rail_line" to "HSR_CHENGYU", repo.checkInRequests.last().let { it.kind to it.targetCode })
        assertTrue(vm.uiState.value.railLines.first { it.code == "HSR_CHENGYU" }.checkedIn)
        assertNotNull(vm.uiState.value.railLines.first { it.code == "HSR_CHENGYU" }.checkInId)
        assertEquals(2, vm.uiState.value.summary?.railLinesCount)
        assertEquals(1, vm.uiState.value.summary?.nationalRoadsCount)

        val railChecked = vm.uiState.value.railLines.first { it.code == "HSR_CHENGYU" }
        vm.onToggleRailLine(railChecked)
        advanceUntilIdle()
        assertEquals("checkin-1", repo.deletedCheckInIds.last())
        assertFalse(vm.uiState.value.railLines.first { it.code == "HSR_CHENGYU" }.checkedIn)
        assertEquals(1, vm.uiState.value.summary?.railLinesCount)

        vm.onToggleNationalRoad(road)
        advanceUntilIdle()
        assertEquals("national_road" to "G317", repo.checkInRequests.last().let { it.kind to it.targetCode })
        assertTrue(vm.uiState.value.nationalRoads.first { it.code == "G317" }.checkedIn)
        assertEquals(2, vm.uiState.value.summary?.nationalRoadsCount)
        assertEquals(1, vm.uiState.value.summary?.railLinesCount)

        val roadChecked = vm.uiState.value.nationalRoads.first { it.code == "G317" }
        vm.onToggleNationalRoad(roadChecked)
        advanceUntilIdle()
        assertEquals("checkin-2", repo.deletedCheckInIds.last())
        assertFalse(vm.uiState.value.nationalRoads.first { it.code == "G317" }.checkedIn)
        assertEquals(1, vm.uiState.value.summary?.nationalRoadsCount)
        assertTrue(vm.uiState.value.pendingTargets.isEmpty())
    }

    @Test
    fun switchingYearsReloadsTheAnnualReport() = runTest(dispatcher) {
        val repo = FakeFootprintRepository()
        val vm = viewModel(repo, year = 2026)
        advanceUntilIdle()
        vm.onSectionSelected(FootprintSection.ANNUAL)
        advanceUntilIdle()
        assertEquals(2026, vm.uiState.value.reportYear)
        assertEquals(2026, vm.uiState.value.annualReport?.year)
        assertEquals<List<Int?>>(listOf(2026), repo.annualYears)

        vm.onPreviousYear()
        advanceUntilIdle()
        assertEquals(2025, vm.uiState.value.reportYear)
        assertEquals(2025, vm.uiState.value.annualReport?.year)
        assertEquals(6, vm.uiState.value.annualReport?.travelDays)
        assertEquals<List<Int?>>(listOf(2026, 2025), repo.annualYears)

        vm.onYearSelected(2024)
        advanceUntilIdle()
        assertEquals(2024, vm.uiState.value.reportYear)
        assertEquals(2, vm.uiState.value.annualReport?.travelDays)
        assertEquals<List<Int?>>(listOf(2026, 2025, 2024), repo.annualYears)

        vm.onNextYear()
        advanceUntilIdle()
        assertEquals(2025, vm.uiState.value.reportYear)
        assertEquals(2025, vm.uiState.value.annualReport?.year)

        // 未来年份被收敛到当前年份。
        vm.onYearSelected(2030)
        advanceUntilIdle()
        assertEquals(2026, vm.uiState.value.reportYear)
        assertEquals(2026, vm.uiState.value.annualReport?.year)

        // 已是当前年份，再点下一年不应发起请求。
        val callsAtLatestYear = repo.annualYears.size
        vm.onNextYear()
        advanceUntilIdle()
        assertEquals(callsAtLatestYear, repo.annualYears.size)
        assertEquals(2026, vm.uiState.value.reportYear)

        // 过早年份被收敛到允许的最早年份。
        vm.onYearSelected(1999)
        advanceUntilIdle()
        assertEquals(WorldUiState.MIN_REPORT_YEAR, vm.uiState.value.reportYear)
        assertEquals(WorldUiState.MIN_REPORT_YEAR, vm.uiState.value.annualReport?.year)
    }

    @Test
    fun aFailedCheckInLeavesTheSpotUntouchedAndShowsChineseError() = runTest(dispatcher) {
        val repo = FakeFootprintRepository().apply { nextCheckInError = ApiResponse.IOException }
        val vm = viewModel(repo)
        advanceUntilIdle()
        val target = vm.uiState.value.scenicSpots.first { it.id == "SC-5A-2" }

        vm.onToggleScenicCheckIn(target)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.scenicSpots.first { it.id == "SC-5A-2" }.checkedIn)
        assertEquals(1, vm.uiState.value.summary?.scenic5aCount)
        assertEquals("网络连接失败，请检查网络后重试", vm.uiState.value.notice)
        assertTrue(vm.uiState.value.pendingTargets.isEmpty())

        vm.onDismissNotice()
        assertNull(vm.uiState.value.notice)
    }

    @Test
    fun refreshReloadsOnlyOverviewAndCurrentSection() = runTest(dispatcher) {
        val repo = FakeFootprintRepository()
        val vm = viewModel(repo)
        advanceUntilIdle()
        val scenicCallsAfterInit = repo.scenicCalls.size

        vm.onRefresh()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(scenicCallsAfterInit + 1, repo.scenicCalls.size)
        assertTrue(repo.annualYears.isEmpty())
        assertTrue(repo.transportKinds.isEmpty())
        assertEquals(4, vm.uiState.value.scenicSpots.size)
        assertTrue(vm.uiState.value.railLines.isEmpty())
        assertTrue(vm.uiState.value.nationalRoads.isEmpty())
    }

    @Test
    fun shareTextContainsOnlyAggregatesAndProvinceNames() {
        val report = AnnualFootprintReport(
            year = 2026,
            newProvincesCount = 3,
            newCitiesCount = 5,
            newDistrictsCount = 8,
            newScenicCount = 2,
            newLinesCount = 4,
            travelDays = 14,
            topProvinces = listOf(
                FootprintTopProvince("510000", "四川省", 5, 6),
                FootprintTopProvince("530000", "云南省", 3, 3),
                FootprintTopProvince("110000", "北京市", 2, 2),
                FootprintTopProvince("310000", "上海市", 1, 1),
            ),
        )

        val text = report.toShareText()

        assertTrue(text.contains("2026"))
        assertTrue(text.contains("新增省份 3 个"))
        assertTrue(text.contains("新增城市 5 个"))
        assertTrue(text.contains("打卡景区 2 个"))
        assertTrue(text.contains("点亮线路 4 条"))
        assertTrue(text.contains("全年出行 14 天"))
        assertTrue(text.contains("四川省"))
        assertTrue(text.contains("云南省"))
        assertTrue(text.contains("北京市"))
        assertFalse(text.contains("上海市"))
        assertFalse(text.contains("住址"))
        assertFalse(text.contains("地址"))
        assertFalse(text.contains("坐标"))
    }

    private companion object {
        fun defaultScenicSpots() = listOf(
            ScenicSpotRecord(
                id = "SC-5A-1",
                name = "九寨沟风景名胜区",
                level = "5A",
                provinceAdcode = "510000",
                regionText = "四川省 / 阿坝藏族羌族自治州",
                checkedIn = true,
                checkInId = "checkin-seed-1",
                checkInDate = "2026-05-01",
            ),
            ScenicSpotRecord(
                id = "SC-5A-2",
                name = "峨眉山风景名胜区",
                level = "5A",
                provinceAdcode = "510000",
                regionText = "四川省 / 乐山市",
            ),
            ScenicSpotRecord(
                id = "SC-4A-1",
                name = "宽窄巷子",
                level = "4A",
                provinceAdcode = "510000",
                regionText = "四川省 / 成都市",
            ),
            ScenicSpotRecord(
                id = "SC-4A-2",
                name = "蜀南竹海",
                level = "4A",
                provinceAdcode = "510000",
                regionText = "四川省 / 宜宾市",
                checkedIn = true,
                checkInId = "checkin-seed-2",
                checkInDate = "2026-07-12",
            ),
        )

        fun defaultRailLines() = listOf(
            TransportLineRecord(
                code = "HSR_JINGHU",
                name = "京沪高速铁路",
                kind = "rail_line",
                startCity = "北京",
                endCity = "上海",
                checkedIn = true,
                checkInId = "checkin-seed-3",
                checkInDate = "2026-03-02",
            ),
            TransportLineRecord(
                code = "HSR_CHENGYU",
                name = "成渝高速铁路",
                kind = "rail_line",
                startCity = "成都",
                endCity = "重庆",
            ),
        )

        fun defaultNationalRoads() = listOf(
            TransportLineRecord(
                code = "G318",
                name = "沪聂线",
                kind = "national_road",
                regionHint = "华东、华中、西南",
                checkedIn = true,
                checkInId = "checkin-seed-4",
                checkInDate = "2026-08-01",
            ),
            TransportLineRecord(
                code = "G317",
                name = "成那线",
                kind = "national_road",
                regionHint = "西南、西北",
            ),
        )
    }
}
