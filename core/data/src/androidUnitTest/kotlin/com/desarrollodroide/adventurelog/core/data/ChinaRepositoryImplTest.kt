package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotStore
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.network.api.ChinaApi
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaHomeDashboardDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaNextTripSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplateDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPackingTemplatesResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPoiItemDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaPoiSearchResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaReverseGeocodeResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaTripExtResponseDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherLiveDTO
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaWeatherResponseDTO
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

        override suspend fun getTripExt(kind: String, id: String) =
            ChinaTripExtResponseDTO(id = id, chinaExt = JsonObject(emptyMap()))

        override suspend fun patchTripExt(kind: String, id: String, payload: JsonObject) =
            ChinaTripExtResponseDTO(id = id, chinaExt = payload)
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
        assertTrue(store.entries.isNotEmpty())

        repo.clearAccountData()
        assertTrue(store.entries.isEmpty())
        assertNull(cache.get<ChinaHomeDashboardDTO>(ChinaRepositoryImpl.HOME_DASHBOARD_KEY))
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
}
