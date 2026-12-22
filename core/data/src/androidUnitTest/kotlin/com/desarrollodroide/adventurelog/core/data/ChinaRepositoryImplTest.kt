package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotStore
import com.desarrollodroide.adventurelog.core.model.AnnualFootprintReport
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRecord
import com.desarrollodroide.adventurelog.core.model.FootprintCheckInRequest
import com.desarrollodroide.adventurelog.core.model.FootprintSummary
import com.desarrollodroide.adventurelog.core.model.ScenicSpotRecord
import com.desarrollodroide.adventurelog.core.model.TransportLineRecord
import com.desarrollodroide.adventurelog.core.model.TripBudgetSummary
import com.desarrollodroide.adventurelog.core.model.TripBudgetUpdateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.core.model.TripExpenseCreateRequest
import com.desarrollodroide.adventurelog.core.model.TripExpenseUpdateRequest
import com.desarrollodroide.adventurelog.core.network.api.ChinaApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.model.china.AnnualFootprintReportDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaHomeDashboardDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaNextTripSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplateDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplatesResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPoiItemDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPoiSearchResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaReverseGeocodeResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.CollectionTripExtensionsDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaTripExtResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherLiveDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintCheckInDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintCheckInRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintTopProvinceDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ScenicSpotListResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ScenicSpotRecordDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TransportLineListResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TransportLineRecordDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripBudgetCategoryStatDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripBudgetSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripBudgetUpdateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseCreateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseListResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseUpdateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.response.CollectionDTO
import com.desarrollodroide.adventurelog.core.testing.AdventureLogNetworkStub
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChinaRepositoryImplTest {

    private class MemoryStore : OfflineSnapshotStore {
        val entries = mutableMapOf<String, String>()
        override fun readText(sanitizedKey: String): String? = entries[sanitizedKey]
        override fun writeTextAtomically(sanitizedKey: String, content: String) {
            entries[sanitizedKey] = content
        }
        override fun delete(sanitizedKey: String): Boolean = entries.remove(sanitizedKey) != null
        override fun deleteAll() {
            entries.clear()
        }
    }

    private class FakeChinaApi : ChinaApi {
        var weatherCalls = 0
        var packingCalls = 0
        var dashboardCalls = 0
        var budgetCalls = 0
        var expenseListCalls = 0
        var createExpenseCalls = 0
        var patchExpenseCalls = 0
        var deleteExpenseCalls = 0
        var footprintSummaryCalls = 0
        var scenicCalls = 0
        var transportCalls = 0
        var checkInCalls = 0
        var deleteCheckInCalls = 0
        var annualCalls = 0

        var lastBudgetPatch: TripBudgetUpdateRequestDTO? = null
        var lastExpenseCreate: TripExpenseCreateRequestDTO? = null
        var lastExpenseUpdate: TripExpenseUpdateRequestDTO? = null
        var lastExpenseUpdateId: String? = null
        var lastDeletedExpenseId: String? = null
        var lastScenicArgs: Triple<String?, String?, Boolean?>? = null
        var lastTransportKind: String? = null
        var lastCheckInRequest: FootprintCheckInRequestDTO? = null
        var lastDeletedCheckInId: String? = null
        var lastAnnualYear: Int? = null
        var lastAnnualYearWasCalled = false

        var weatherResponder: () -> ChinaWeatherResponseDTO = {
            ChinaWeatherResponseDTO(
                city = "玉溪市",
                resolvedAdcode = "530400",
                live = ChinaWeatherLiveDTO(weather = "晴", temperatureC = 18),
            )
        }
        var packingResponder: () -> ChinaPackingTemplatesResponseDTO = {
            ChinaPackingTemplatesResponseDTO(
                templates = listOf(ChinaPackingTemplateDTO(id = "tpl_1", name = "证件与基础", items = listOf("身份证"))),
            )
        }
        var dashboardResponder: () -> ChinaHomeDashboardDTO = {
            ChinaHomeDashboardDTO(
                nextTrip = ChinaNextTripSummaryDTO(tripId = "trip-1", title = "大理五日游"),
            )
        }
        var budgetResponder: () -> TripBudgetSummaryDTO = {
            TripBudgetSummaryDTO(tripId = "trip-9", totalBudgetCents = 10000L)
        }
        var expensesResponder: () -> TripExpenseListResponseDTO = {
            TripExpenseListResponseDTO(tripId = "trip-9", count = 0, results = emptyList())
        }
        var createExpenseResponder: () -> TripExpenseDTO = {
            TripExpenseDTO(id = 43L, title = "火锅", amountCents = 6600L, category = "food", spentDate = "2026-12-18")
        }
        var patchExpenseResponder: () -> TripExpenseDTO = {
            TripExpenseDTO(id = 42L, title = "购物", amountCents = 2000L, category = "shopping", spentDate = "2026-12-19")
        }
        var footprintSummaryResponder: () -> FootprintSummaryDTO = {
            FootprintSummaryDTO(provincesCount = 2, provinceAdcodes = listOf("510000", "530000"))
        }
        var scenicResponder: () -> ScenicSpotListResponseDTO = { ScenicSpotListResponseDTO() }
        var transportResponder: (String) -> TransportLineListResponseDTO = { kind ->
            TransportLineListResponseDTO(kind = kind)
        }
        var checkInResponder: (FootprintCheckInRequestDTO) -> FootprintCheckInDTO = { request ->
            FootprintCheckInDTO(
                id = 7L,
                kind = request.kind,
                targetCode = request.targetCode,
                visitedDate = request.visitedDate ?: "2026-12-19",
                note = request.note.orEmpty(),
            )
        }
        var annualResponder: (Int?) -> AnnualFootprintReportDTO = { year ->
            AnnualFootprintReportDTO(year = year ?: 2026)
        }

        override suspend fun searchPoi(query: String, city: String?, page: Int, size: Int) =
            ChinaPoiSearchResponseDTO(
                provider = "osm",
                degraded = true,
                message = "高德搜索暂不可用，已自动切换至备用数据源",
                results = listOf(
                    ChinaPoiItemDTO(
                        id = "p1",
                        name = query,
                        displayName = "${city.orEmpty()}测试地址",
                        lat = 39.916345,
                        lon = 116.397155,
                        category = "scenic",
                        provider = "osm",
                    ),
                ),
            )

        override suspend fun reverseGeocode(lat: Double, lon: Double) =
            ChinaReverseGeocodeResponseDTO(displayName = "北京市东城区", lat = lat, lon = lon)

        override suspend fun getWeather(adcode: String?, city: String?): ChinaWeatherResponseDTO {
            weatherCalls++
            return weatherResponder()
        }

        override suspend fun getPackingTemplates(): ChinaPackingTemplatesResponseDTO {
            packingCalls++
            return packingResponder()
        }

        override suspend fun getHomeDashboard(): ChinaHomeDashboardDTO {
            dashboardCalls++
            return dashboardResponder()
        }

        override suspend fun getCollectionTripExtensions(collectionId: String): CollectionTripExtensionsDTO =
            CollectionTripExtensionsDTO()

        override suspend fun getTripExt(kind: String, id: String) =
            ChinaTripExtResponseDTO(id = id, chinaExt = JsonObject(emptyMap()))

        override suspend fun patchTripExt(kind: String, id: String, payload: JsonObject) =
            ChinaTripExtResponseDTO(id = id, chinaExt = payload)

        override suspend fun getTripBudget(tripId: String): TripBudgetSummaryDTO {
            budgetCalls++
            return budgetResponder()
        }

        override suspend fun patchTripBudget(
            tripId: String,
            payload: TripBudgetUpdateRequestDTO,
        ): TripBudgetSummaryDTO {
            budgetCalls++
            lastBudgetPatch = payload
            return budgetResponder()
        }

        override suspend fun getTripExpenses(tripId: String): TripExpenseListResponseDTO {
            expenseListCalls++
            return expensesResponder()
        }

        override suspend fun createTripExpense(
            tripId: String,
            payload: TripExpenseCreateRequestDTO,
        ): TripExpenseDTO {
            createExpenseCalls++
            lastExpenseCreate = payload
            return createExpenseResponder()
        }

        override suspend fun patchTripExpense(
            tripId: String,
            expenseId: String,
            payload: TripExpenseUpdateRequestDTO,
        ): TripExpenseDTO {
            patchExpenseCalls++
            lastExpenseUpdateId = expenseId
            lastExpenseUpdate = payload
            return patchExpenseResponder()
        }

        override suspend fun deleteTripExpense(tripId: String, expenseId: String) {
            deleteExpenseCalls++
            lastDeletedExpenseId = expenseId
        }

        override suspend fun getFootprintSummary(): FootprintSummaryDTO {
            footprintSummaryCalls++
            return footprintSummaryResponder()
        }

        override suspend fun getScenicFootprints(
            level: String?,
            province: String?,
            checkedIn: Boolean?,
        ): ScenicSpotListResponseDTO {
            scenicCalls++
            lastScenicArgs = Triple(level, province, checkedIn)
            return scenicResponder()
        }

        override suspend fun getTransportFootprints(kind: String): TransportLineListResponseDTO {
            transportCalls++
            lastTransportKind = kind
            return transportResponder(kind)
        }

        override suspend fun createFootprintCheckIn(
            payload: FootprintCheckInRequestDTO,
        ): FootprintCheckInDTO {
            checkInCalls++
            lastCheckInRequest = payload
            return checkInResponder(payload)
        }

        override suspend fun deleteFootprintCheckIn(checkInId: String) {
            deleteCheckInCalls++
            lastDeletedCheckInId = checkInId
        }

        override suspend fun getAnnualFootprintReport(year: Int?): AnnualFootprintReportDTO {
            annualCalls++
            lastAnnualYear = year
            lastAnnualYearWasCalled = true
            return annualResponder(year)
        }
    }

    private val dispatcher = StandardTestDispatcher()

    @Test
    fun `weather reuses fresh snapshot within TTL and degrades to stale on IO failure`() = runTest(dispatcher) {
        var now = 1_000_000L
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { now })
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, cache, dispatcher)

        val first = assertIs<Either.Right<*>>(repo.getWeather(adcode = "530400"))
        assertEquals(1, api.weatherCalls)
        assertTrue(first.value.toString().contains("玉溪市"))

        // Within 30-minute TTL -> served from cache without calling API
        now += 10 * 60 * 1000L
        repo.getWeather(adcode = "530400")
        assertEquals(1, api.weatherCalls)

        // Past TTL with IO failure -> degrades to stale cached snapshot
        now += ChinaRepositoryImpl.WEATHER_CACHE_TTL_MS
        api.weatherResponder = { throw IOException("offline") }
        val degraded = repo.getWeather(adcode = "530400")
        assertEquals(2, api.weatherCalls)
        assertIs<Either.Right<*>>(degraded)
    }

    @Test
    fun `homeDashboard is network-first and falls back to offline snapshot on IO error`() = runTest(dispatcher) {
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { 1000L })
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, cache, dispatcher)

        val first = repo.getHomeDashboard()
        assertEquals("大理五日游", (first as Either.Right).value.nextTrip?.title)
        assertEquals(1, api.dashboardCalls)

        // Second call hits network first (not blindly cached)
        api.dashboardResponder = {
            ChinaHomeDashboardDTO(nextTrip = ChinaNextTripSummaryDTO(tripId = "trip-2", title = "丽江三日游"))
        }
        val second = repo.getHomeDashboard()
        assertEquals("丽江三日游", (second as Either.Right).value.nextTrip?.title)
        assertEquals(2, api.dashboardCalls)

        // Offline falls back to the latest snapshot ("丽江三日游")
        api.dashboardResponder = { throw IOException("no network") }
        val offline = repo.getHomeDashboard()
        assertEquals("丽江三日游", (offline as Either.Right).value.nextTrip?.title)
    }

    @Test
    fun `auth errors 401 and 403 never serve stale cached dashboard`() = runTest(dispatcher) {
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { 1000L })
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, cache, dispatcher)

        assertIs<Either.Right<*>>(repo.getHomeDashboard())

        api.dashboardResponder = { throw HttpException(401, "unauthorized") }
        assertEquals(ApiResponse.InvalidCredentials, (repo.getHomeDashboard() as Either.Left).value)

        api.dashboardResponder = { throw HttpException(403, "forbidden") }
        assertEquals(ApiResponse.Forbidden, (repo.getHomeDashboard() as Either.Left).value)
    }

    @Test
    fun `clearAccountData wipes all persisted snapshots`() = runTest(dispatcher) {
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { 1000L })
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, cache, dispatcher)

        repo.getHomeDashboard()
        repo.getPackingTemplates()
        repo.getFootprintSummary()
        repo.getTripBudget("trip-9")
        repo.getTripExpenses("trip-9")
        assertTrue(store.entries.isNotEmpty())

        repo.clearAccountData()
        assertTrue(store.entries.isEmpty())
        assertNull(cache.get<ChinaHomeDashboardDTO>(ChinaRepositoryImpl.HOME_DASHBOARD_KEY))
        assertNull(cache.get<FootprintSummaryDTO>(ChinaRepositoryImpl.FOOTPRINT_SUMMARY_KEY))
        assertNull(cache.get<TripBudgetSummaryDTO>(ChinaRepositoryImpl.tripBudgetCacheKey("trip-9")!!))
        assertNull(cache.get<TripExpenseListResponseDTO>(ChinaRepositoryImpl.tripExpensesCacheKey("trip-9")!!))
    }

    @Test
    fun `patchTripExt and searchPoi map domain models cleanly`() = runTest(dispatcher) {
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, null, dispatcher)

        val search = (repo.searchPoi("故宫", "北京市") as Either.Right).value
        assertTrue(search.degraded)
        assertEquals("osm", search.provider)
        assertEquals("故宫", search.results.single().name)

        val patched = (repo.patchTripExt(
            ChinaTripExtKind.LODGING,
            "lodg-1",
            ChinaTripExtData.Lodging(roomType = "大床房", phone = "010-12345678"),
        ) as Either.Right).value
        val lodging = assertIs<ChinaTripExtData.Lodging>(patched.data)
        assertEquals("大床房", lodging.roomType)
        assertEquals("010-12345678", lodging.phone)
    }

    @Test
    fun `footprint summary falls back to latest snapshot offline but never on 401 or 403`() = runTest(dispatcher) {
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { 1000L })
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, cache, dispatcher)

        api.footprintSummaryResponder = {
            FootprintSummaryDTO(
                provincesCount = 3,
                provincesTotal = 34,
                citiesCount = 8,
                districtsCount = 11,
                scenic5aCount = 2,
                scenic4aCount = 6,
                railLinesCount = 1,
                nationalRoadsCount = 4,
                provinceAdcodes = listOf("510000", "530000", "110000"),
            )
        }
        val first = assertIs<Either.Right<FootprintSummary>>(repo.getFootprintSummary()).value
        assertEquals(3, first.provincesCount)
        assertEquals(listOf("510000", "530000", "110000"), first.litProvinceAdcodes)
        assertEquals(1, api.footprintSummaryCalls)

        // Summary is network-first: a second successful call refreshes the stored snapshot.
        api.footprintSummaryResponder = {
            FootprintSummaryDTO(
                provincesCount = 5,
                citiesCount = 12,
                districtsCount = 17,
                scenic5aCount = 4,
                scenic4aCount = 9,
                railLinesCount = 2,
                nationalRoadsCount = 6,
                provinceAdcodes = listOf("510000", "530000", "110000", "310000", "440000"),
            )
        }
        val second = assertIs<Either.Right<FootprintSummary>>(repo.getFootprintSummary()).value
        assertEquals(5, second.provincesCount)
        assertEquals(2, api.footprintSummaryCalls)

        // Offline returns the most recently persisted snapshot, including lit province adcodes.
        api.footprintSummaryResponder = { throw IOException("offline") }
        val offline = assertIs<Either.Right<FootprintSummary>>(repo.getFootprintSummary()).value
        assertEquals(3, api.footprintSummaryCalls)
        assertEquals(5, offline.provincesCount)
        assertEquals(12, offline.citiesCount)
        assertEquals(4, offline.scenic5aCount)
        assertEquals(2, offline.railLinesCount)
        assertEquals(6, offline.nationalRoadsCount)
        assertEquals(
            listOf("510000", "530000", "110000", "310000", "440000"),
            offline.litProvinceAdcodes,
        )

        // 401/403 must surface as auth errors and never serve the cached snapshot.
        api.footprintSummaryResponder = { throw HttpException(401, "unauthorized") }
        val unauthorized = assertIs<Either.Left<ApiResponse>>(repo.getFootprintSummary())
        assertEquals(ApiResponse.InvalidCredentials, unauthorized.value)
        assertEquals(4, api.footprintSummaryCalls)

        api.footprintSummaryResponder = { throw HttpException(403, "forbidden") }
        val forbidden = assertIs<Either.Left<ApiResponse>>(repo.getFootprintSummary())
        assertEquals(ApiResponse.Forbidden, forbidden.value)
        assertEquals(5, api.footprintSummaryCalls)

        // The snapshot is still intact for a later offline read.
        val cached = cache.get<FootprintSummaryDTO>(
            ChinaRepositoryImpl.FOOTPRINT_SUMMARY_KEY,
            FootprintSummaryDTO.serializer(),
            ttlMs = null,
        )
        assertEquals(5, cached?.provincesCount)
    }

    @Test
    fun `trip budget maps integer cents category stats and patch request fields`() = runTest(dispatcher) {
        val api = FakeChinaApi()
        val largeSpent = 9_007_199_254_740_993L
        api.budgetResponder = {
            TripBudgetSummaryDTO(
                tripId = "trip-9",
                currency = "CNY",
                totalBudgetCents = 10_001L,
                totalSpentCents = largeSpent + 66L,
                remainingCents = 10_001L - (largeSpent + 66L),
                isOverBudget = true,
                byCategory = listOf(
                    TripBudgetCategoryStatDTO(
                        category = "food",
                        totalSpentCents = 7001L,
                        limitCents = 7000L,
                        remainingCents = -1L,
                        isOverLimit = true,
                    ),
                    TripBudgetCategoryStatDTO(
                        category = "transport",
                        totalSpentCents = largeSpent,
                        limitCents = null,
                        remainingCents = null,
                        isOverLimit = false,
                    ),
                ),
                categoryLimitsJson = mapOf("food" to 7000L),
                note = "含纪念品",
                updatedAt = "2026-12-19T12:00:00+08:00",
            )
        }
        val repo = ChinaRepositoryImpl(api, null, dispatcher)

        val summary = assertIs<Either.Right<TripBudgetSummary>>(repo.getTripBudget("trip-9")).value
        assertEquals(10_001L, summary.totalBudgetCents)
        assertEquals(largeSpent + 66L, summary.totalSpentCents)
        assertEquals(10_001L - (largeSpent + 66L), summary.remainingCents)
        assertTrue(summary.isOverBudget)
        assertEquals(mapOf("food" to 7000L), summary.categoryLimitsJson)
        assertEquals("含纪念品", summary.note)
        assertEquals("2026-12-19T12:00:00+08:00", summary.updatedAt)

        val food = summary.byCategory.first()
        assertEquals("food", food.category)
        assertEquals(7001L, food.spentCents)
        assertEquals(7000L, food.limitCents)
        assertEquals(-1L, food.remainingCents)
        assertTrue(food.isOverLimit)

        val transport = summary.byCategory.last()
        assertEquals(largeSpent, transport.spentCents)
        assertNull(transport.limitCents)
        assertNull(transport.remainingCents)
        assertEquals(false, transport.isOverLimit)

        val patchResult = repo.patchTripBudget(
            "trip-9",
            TripBudgetUpdateRequest(
                totalBudgetCents = 12_345L,
                categoryLimitsJson = mapOf("food" to 8000L, "transport" to 4000L),
                note = "调整后的备注",
            ),
        )
        assertIs<Either.Right<TripBudgetSummary>>(patchResult)
        assertEquals(2, api.budgetCalls)
        val sent = api.lastBudgetPatch!!
        assertEquals(12_345L, sent.totalBudgetCents)
        assertEquals(mapOf("food" to 8000L, "transport" to 4000L), sent.categoryLimitsJson)
        assertEquals("调整后的备注", sent.note)
    }

    @Test
    fun `trip expenses map list create patch and delete requests and responses`() = runTest(dispatcher) {
        val api = FakeChinaApi()
        api.expensesResponder = {
            TripExpenseListResponseDTO(
                tripId = "trip-9",
                count = 1,
                results = listOf(
                    TripExpenseDTO(
                        id = 42L,
                        tripId = "trip-9",
                        title = "高铁票",
                        amountCents = 1234L,
                        category = "transport",
                        spentDate = "2026-12-19",
                        note = "二等座",
                        locationId = "loc-uuid",
                    ),
                ),
            )
        }
        api.createExpenseResponder = {
            TripExpenseDTO(
                id = 43L,
                tripId = "trip-9",
                title = "火锅",
                amountCents = 6600L,
                category = "food",
                spentDate = "2026-12-18",
                note = "两人餐",
                locationId = null,
            )
        }
        api.patchExpenseResponder = {
            TripExpenseDTO(
                id = 42L,
                tripId = "trip-9",
                title = "购物",
                amountCents = 2000L,
                category = "shopping",
                spentDate = "2026-12-19",
                note = "二等座",
                locationId = null,
            )
        }
        val repo = ChinaRepositoryImpl(api, null, dispatcher)

        val listed = assertIs<Either.Right<List<TripExpense>>>(repo.getTripExpenses("trip-9")).value
        assertEquals(1, listed.size)
        val expense = listed.single()
        assertEquals("42", expense.id)
        assertEquals("高铁票", expense.title)
        assertEquals(1234L, expense.amountCents)
        assertEquals("transport", expense.category)
        assertEquals("2026-12-19", expense.spentDate)
        assertEquals("二等座", expense.note)
        assertEquals("loc-uuid", expense.locationId)
        assertEquals(1, api.expenseListCalls)

        val created = assertIs<Either.Right<TripExpense>>(
            repo.createTripExpense(
                "trip-9",
                TripExpenseCreateRequest(
                    title = "火锅",
                    amountCents = 6600L,
                    category = "food",
                    spentDate = "2026-12-18",
                    note = "两人餐",
                    locationId = null,
                ),
            ),
        ).value
        assertEquals("43", created.id)
        assertEquals(6600L, created.amountCents)
        val sentCreate = api.lastExpenseCreate!!
        assertEquals("火锅", sentCreate.title)
        assertEquals(6600L, sentCreate.amountCents)
        assertEquals("food", sentCreate.category)
        assertEquals("2026-12-18", sentCreate.spentDate)
        assertEquals("两人餐", sentCreate.note)
        assertNull(sentCreate.locationId)
        assertEquals(1, api.createExpenseCalls)

        val patched = assertIs<Either.Right<TripExpense>>(
            repo.patchTripExpense(
                "trip-9",
                "42",
                TripExpenseUpdateRequest(
                    title = "购物",
                    amountCents = 2000L,
                    category = "shopping",
                    clearLocation = true,
                ),
            ),
        ).value
        assertEquals("42", patched.id)
        assertEquals("shopping", patched.category)
        assertEquals(2000L, patched.amountCents)
        assertEquals("42", api.lastExpenseUpdateId)
        val sentPatch = api.lastExpenseUpdate!!
        assertEquals("购物", sentPatch.title)
        assertEquals(2000L, sentPatch.amountCents)
        assertEquals("shopping", sentPatch.category)
        assertNull(sentPatch.spentDate)
        assertNull(sentPatch.note)
        assertTrue(sentPatch.clearLocation)
        assertEquals(1, api.patchExpenseCalls)

        val deleted = repo.deleteTripExpense("trip-9", "42")
        assertIs<Either.Right<Unit>>(deleted)
        assertEquals(1, api.deleteExpenseCalls)
        assertEquals("42", api.lastDeletedExpenseId)
    }

    @Test
    fun `footprint records and annual report map domain fields and forward filters`() = runTest(dispatcher) {
        val api = FakeChinaApi()
        api.scenicResponder = {
            ScenicSpotListResponseDTO(
                count = 1,
                results = listOf(
                    ScenicSpotRecordDTO(
                        code = "SC5A",
                        name = "九寨沟",
                        level = "5A",
                        provinceAdcode = "510000",
                        cityAdcode = "513200",
                        regionText = "四川省阿坝州",
                        checkedIn = true,
                        visitCount = 2,
                        lastVisitedDate = "2026-01-03",
                    ),
                ),
            )
        }
        api.transportResponder = { kind ->
            TransportLineListResponseDTO(
                kind = kind,
                count = 1,
                results = listOf(
                    TransportLineRecordDTO(
                        code = if (kind == "rail_line") "HSR_JINGHU" else "G318",
                        name = if (kind == "rail_line") "京沪高速铁路" else "沪聂线",
                        kind = kind,
                        startCity = if (kind == "rail_line") "北京" else null,
                        endCity = if (kind == "rail_line") "上海" else null,
                        regionHint = if (kind == "rail_line") null else "华东、华中、西南",
                        checkedIn = kind == "rail_line",
                        visitCount = if (kind == "rail_line") 1 else 0,
                        lastVisitedDate = if (kind == "rail_line") "2026-01-03" else null,
                    ),
                ),
            )
        }
        api.annualResponder = { year ->
            AnnualFootprintReportDTO(
                year = year ?: 2026,
                newProvincesCount = 2,
                newCitiesCount = 3,
                newDistrictsCount = 4,
                newScenicCount = 5,
                newRailLinesCount = 2,
                newNationalRoadsCount = 1,
                topProvinces = listOf(
                    FootprintTopProvinceDTO(
                        adcode = "510000",
                        name = "四川省",
                        visitDays = 5,
                        visitCount = 7,
                    ),
                ),
                travelDays = 12,
            )
        }
        val repo = ChinaRepositoryImpl(api, null, dispatcher)

        val spots = assertIs<Either.Right<List<ScenicSpotRecord>>>(
            repo.getScenicFootprints(level = "5A", province = "510000", checkedIn = true),
        ).value
        assertEquals(Triple<String?, String?, Boolean?>("5A", "510000", true), api.lastScenicArgs)
        val spot = spots.single()
        assertEquals("SC5A", spot.id)
        assertEquals("SC5A", spot.code)
        assertEquals("九寨沟", spot.name)
        assertEquals("5A", spot.level)
        assertEquals("510000", spot.provinceAdcode)
        assertEquals("513200", spot.cityAdcode)
        assertEquals("四川省阿坝州", spot.regionText)
        assertTrue(spot.checkedIn)
        assertNull(spot.checkInId)
        assertEquals("2026-01-03", spot.checkInDate)
        assertEquals(1, api.scenicCalls)

        val rail = assertIs<Either.Right<List<TransportLineRecord>>>(
            repo.getTransportFootprints(" rail_line "),
        ).value.single()
        assertEquals("rail_line", api.lastTransportKind)
        assertEquals("HSR_JINGHU", rail.code)
        assertEquals("rail_line", rail.kind)
        assertEquals("北京", rail.startCity)
        assertEquals("上海", rail.endCity)
        assertNull(rail.regionHint)
        assertTrue(rail.checkedIn)
        assertEquals("2026-01-03", rail.checkInDate)

        val road = assertIs<Either.Right<List<TransportLineRecord>>>(
            repo.getTransportFootprints("national_road"),
        ).value.single()
        assertEquals("G318", road.code)
        assertEquals("national_road", road.kind)
        assertNull(road.startCity)
        assertNull(road.endCity)
        assertEquals("华东、华中、西南", road.regionHint)
        assertEquals(false, road.checkedIn)
        assertNull(road.checkInDate)
        assertEquals(2, api.transportCalls)

        val checkIn = assertIs<Either.Right<FootprintCheckInRecord>>(
            repo.createFootprintCheckIn(
                FootprintCheckInRequest(
                    kind = "scenic",
                    targetCode = "SC5A",
                    visitedDate = "2026-01-02",
                    note = "第一次打卡",
                ),
            ),
        ).value
        val sentCheckIn = api.lastCheckInRequest!!
        assertEquals("scenic", sentCheckIn.kind)
        assertEquals("SC5A", sentCheckIn.targetCode)
        assertEquals("2026-01-02", sentCheckIn.visitedDate)
        assertEquals("第一次打卡", sentCheckIn.note)
        assertNull(sentCheckIn.locationId)
        assertEquals("7", checkIn.id)
        assertEquals("manual", checkIn.source)
        assertEquals("SC5A", checkIn.targetCode)
        assertEquals("第一次打卡", checkIn.note)

        assertIs<Either.Right<Unit>>(repo.deleteFootprintCheckIn("7"))
        assertEquals("7", api.lastDeletedCheckInId)

        val report = assertIs<Either.Right<AnnualFootprintReport>>(
            repo.getAnnualFootprintReport(2026),
        ).value
        assertEquals(2026, api.lastAnnualYear)
        assertTrue(api.lastAnnualYearWasCalled)
        assertEquals(2026, report.year)
        assertEquals(2, report.newProvincesCount)
        assertEquals(3, report.newCitiesCount)
        assertEquals(4, report.newDistrictsCount)
        assertEquals(5, report.newScenicCount)
        assertEquals(3, report.newLinesCount)
        assertEquals(12, report.travelDays)
        assertEquals("510000", report.topProvinces.single().adcode)
        assertEquals("四川省", report.topProvinces.single().name)
        assertEquals(5, report.topProvinces.single().visitDays)
        assertEquals(7, report.topProvinces.single().visitCount)
    }

    @Test
    fun `trip budget is network-first, falls back to latest snapshot offline, and never serves cache on 401 or 403`() = runTest(dispatcher) {
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { 1000L }, ioDispatcher = dispatcher)
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, cache, dispatcher)

        api.budgetResponder = {
            TripBudgetSummaryDTO(
                tripId = "trip-9",
                totalBudgetCents = 50_000L,
                totalSpentCents = 12_000L,
                remainingCents = 38_000L,
                note = "初版预算",
            )
        }
        val first = assertIs<Either.Right<TripBudgetSummary>>(repo.getTripBudget("trip-9")).value
        assertEquals(50_000L, first.totalBudgetCents)
        assertEquals("初版预算", first.note)
        assertEquals(1, api.budgetCalls)

        // Network-first: second online call hits server and refreshes the stored snapshot
        api.budgetResponder = {
            TripBudgetSummaryDTO(
                tripId = "trip-9",
                totalBudgetCents = 88_000L,
                totalSpentCents = 23_400L,
                remainingCents = 64_600L,
                note = "更新后预算",
            )
        }
        val second = assertIs<Either.Right<TripBudgetSummary>>(repo.getTripBudget("trip-9")).value
        assertEquals(88_000L, second.totalBudgetCents)
        assertEquals("更新后预算", second.note)
        assertEquals(2, api.budgetCalls)

        // Offline IOException falls back to the latest snapshot
        val probeBeforeOffline = cache.probe(ChinaRepositoryImpl.tripBudgetCacheKey("trip-9")!!)
        api.budgetResponder = { throw IOException("offline") }
        val offline = assertIs<Either.Right<TripBudgetSummary>>(repo.getTripBudget("trip-9")).value
        assertEquals(3, api.budgetCalls)
        assertEquals(88_000L, offline.totalBudgetCents)
        assertEquals(23_400L, offline.totalSpentCents)
        assertEquals("更新后预算", offline.note)
        assertTrue(cache.didFallbackToSnapshot(probeBeforeOffline))

        // Non-auth HTTP 502 error also degrades to the latest snapshot
        api.budgetResponder = { throw HttpException(502, "bad gateway") }
        val degradedHttp = assertIs<Either.Right<TripBudgetSummary>>(repo.getTripBudget("trip-9")).value
        assertEquals(4, api.budgetCalls)
        assertEquals(88_000L, degradedHttp.totalBudgetCents)

        // Another trip without snapshot returns IOException without cross-trip cache leakage
        api.budgetResponder = { throw IOException("offline") }
        val otherTrip = assertIs<Either.Left<ApiResponse>>(repo.getTripBudget("trip-other"))
        assertEquals(ApiResponse.IOException, otherTrip.value)

        // 401 and 403 MUST NEVER fall back to cached budget snapshot
        api.budgetResponder = { throw HttpException(401, "unauthorized") }
        val unauthorized = assertIs<Either.Left<ApiResponse>>(repo.getTripBudget("trip-9"))
        assertEquals(ApiResponse.InvalidCredentials, unauthorized.value)

        api.budgetResponder = { throw HttpException(403, "forbidden") }
        val forbidden = assertIs<Either.Left<ApiResponse>>(repo.getTripBudget("trip-9"))
        assertEquals(ApiResponse.Forbidden, forbidden.value)
    }

    @Test
    fun `trip expenses list is network-first, falls back to latest snapshot offline, and never serves cache on 401 or 403`() = runTest(dispatcher) {
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { 1000L }, ioDispatcher = dispatcher)
        val api = FakeChinaApi()
        val repo = ChinaRepositoryImpl(api, cache, dispatcher)

        api.expensesResponder = {
            TripExpenseListResponseDTO(
                tripId = "trip-9",
                count = 1,
                results = listOf(
                    TripExpenseDTO(
                        id = 10L,
                        tripId = "trip-9",
                        title = "高铁票",
                        amountCents = 12_300L,
                        category = "transport",
                        spentDate = "2026-12-20",
                    ),
                ),
            )
        }
        val first = assertIs<Either.Right<List<TripExpense>>>(repo.getTripExpenses("trip-9")).value
        assertEquals(listOf("高铁票"), first.map { it.title })
        assertEquals(1, api.expenseListCalls)

        // Network-first: second online call refreshes the stored snapshot
        api.expensesResponder = {
            TripExpenseListResponseDTO(
                tripId = "trip-9",
                count = 2,
                results = listOf(
                    TripExpenseDTO(
                        id = 10L,
                        tripId = "trip-9",
                        title = "高铁票",
                        amountCents = 12_300L,
                        category = "transport",
                        spentDate = "2026-12-20",
                    ),
                    TripExpenseDTO(
                        id = 11L,
                        tripId = "trip-9",
                        title = "洱海民宿",
                        amountCents = 45_000L,
                        category = "lodging",
                        spentDate = "2026-12-20",
                    ),
                ),
            )
        }
        val second = assertIs<Either.Right<List<TripExpense>>>(repo.getTripExpenses("trip-9")).value
        assertEquals(listOf("高铁票", "洱海民宿"), second.map { it.title })
        assertEquals(2, api.expenseListCalls)

        // Offline IOException falls back to the latest 2-item snapshot
        val probeBeforeOffline = cache.probe(ChinaRepositoryImpl.tripExpensesCacheKey("trip-9")!!)
        api.expensesResponder = { throw IOException("offline") }
        val offline = assertIs<Either.Right<List<TripExpense>>>(repo.getTripExpenses("trip-9")).value
        assertEquals(3, api.expenseListCalls)
        assertEquals(listOf("高铁票", "洱海民宿"), offline.map { it.title })
        assertEquals(57_300L, offline.sumOf { it.amountCents })
        assertTrue(cache.didFallbackToSnapshot(probeBeforeOffline))

        // Non-auth HTTP 500 error also falls back to snapshot
        api.expensesResponder = { throw HttpException(500, "internal error") }
        val degradedHttp = assertIs<Either.Right<List<TripExpense>>>(repo.getTripExpenses("trip-9")).value
        assertEquals(2, degradedHttp.size)

        // Another trip without snapshot returns IOException
        api.expensesResponder = { throw IOException("offline") }
        val otherTrip = assertIs<Either.Left<ApiResponse>>(repo.getTripExpenses("trip-other"))
        assertEquals(ApiResponse.IOException, otherTrip.value)

        // 401 and 403 MUST NEVER fall back to cached expenses snapshot
        api.expensesResponder = { throw HttpException(401, "unauthorized") }
        val unauthorized = assertIs<Either.Left<ApiResponse>>(repo.getTripExpenses("trip-9"))
        assertEquals(ApiResponse.InvalidCredentials, unauthorized.value)

        api.expensesResponder = { throw HttpException(403, "forbidden") }
        val forbidden = assertIs<Either.Left<ApiResponse>>(repo.getTripExpenses("trip-9"))
        assertEquals(ApiResponse.Forbidden, forbidden.value)
    }

    @Test
    fun `collection detail falls back to offline snapshot on IO error but never on 401 or 403`() = runTest(dispatcher) {
        val store = MemoryStore()
        val cache = OfflineSnapshotCache(store = store, clock = { 1000L }, ioDispatcher = dispatcher)
        var responder: () -> CollectionDTO = {
            CollectionDTO(id = "trip-9", name = "大理五日游", description = "初版行程")
        }
        val network = object : AdventureLogNetworkStub() {
            override suspend fun getCollectionDetail(collectionId: String): CollectionDTO = responder()
        }
        val repo = CollectionsRepositoryImpl(networkDataSource = network, snapshotCache = cache)

        val first = assertIs<Either.Right<*>>(repo.getCollection("trip-9"))
        assertTrue(first.value.toString().contains("初版行程"))

        responder = { CollectionDTO(id = "trip-9", name = "大理五日游", description = "更新版行程") }
        val second = assertIs<Either.Right<*>>(repo.getCollection("trip-9"))
        assertTrue(second.value.toString().contains("更新版行程"))

        responder = { throw IOException("offline") }
        val offline = assertIs<Either.Right<*>>(repo.getCollection("trip-9"))
        assertTrue(offline.value.toString().contains("更新版行程"))

        responder = { throw HttpException(401, "unauthorized") }
        assertEquals(ApiResponse.InvalidCredentials, assertIs<Either.Left<ApiResponse>>(repo.getCollection("trip-9")).value)

        responder = { throw HttpException(403, "forbidden") }
        assertEquals(ApiResponse.Forbidden, assertIs<Either.Left<ApiResponse>>(repo.getCollection("trip-9")).value)
    }
}
