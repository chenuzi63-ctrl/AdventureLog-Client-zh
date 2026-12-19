package com.desarrollodroide.adventurelog.core.network.ktor

import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorChinaApi
import com.desarrollodroide.adventurelog.core.network.model.china.toDomain
import com.desarrollodroide.adventurelog.core.network.model.china.toJsonObject
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KtorChinaApiTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun client(
        handler: io.ktor.client.engine.mock.MockRequestHandler,
    ): HttpClient = HttpClient(MockEngine(handler)) {
        install(ContentNegotiation) {
            json(defaultJson)
        }
    }

    @Test
    fun `searchPoi sends query city pagination and auth headers and decodes degraded osm fallback`() = runTest {
        var capturedPath = ""
        var capturedQuery = ""
        var capturedCity = ""
        var capturedPage = ""
        var capturedSize = ""
        var capturedToken = ""
        var capturedMobile = ""

        val api = KtorChinaApi(
            httpClient = client { req ->
                capturedPath = req.url.encodedPath
                capturedQuery = req.url.parameters["q"].orEmpty()
                capturedCity = req.url.parameters["city"].orEmpty()
                capturedPage = req.url.parameters["page"].orEmpty()
                capturedSize = req.url.parameters["size"].orEmpty()
                capturedToken = req.headers[SESSION_TOKEN_HEADER].orEmpty()
                capturedMobile = req.headers["X-Is-Mobile"].orEmpty()
                respond(
                    content = """
                        {
                          "provider": "osm",
                          "degraded": true,
                          "message": "高德搜索暂不可用，已自动切换至备用数据源",
                          "results": [
                            {
                              "id": "way/123",
                              "name": "故宫博物院",
                              "display_name": "北京市东城区景山前街4号",
                              "lat": 39.916345,
                              "lon": 116.397155,
                              "category": "scenic",
                              "provider": "osm"
                            }
                          ]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            },
            sessionProvider = { SessionInfo("https://api.example.com/", "tok_abc") },
        )

        val response = api.searchPoi(query = " 故宫 ", city = "北京市", page = 2, size = 15)

        assertEquals("/api/china/map/search/", capturedPath)
        assertEquals("故宫", capturedQuery)
        assertEquals("北京市", capturedCity)
        assertEquals("2", capturedPage)
        assertEquals("15", capturedSize)
        assertEquals("tok_abc", capturedToken)
        assertEquals("true", capturedMobile)
        assertTrue(response.degraded)
        assertEquals("osm", response.provider)
        assertEquals("故宫博物院", response.results.single().name)
        assertEquals("scenic", response.results.single().category)
    }

    @Test
    fun `reverseGeocode hits reverse endpoint and maps response`() = runTest {
        var capturedPath = ""
        var capturedLat = ""
        var capturedLon = ""

        val api = KtorChinaApi(
            httpClient = client { req ->
                capturedPath = req.url.encodedPath
                capturedLat = req.url.parameters["lat"].orEmpty()
                capturedLon = req.url.parameters["lon"].orEmpty()
                respond(
                    content = """
                        {
                          "provider": "amap",
                          "degraded": false,
                          "display_name": "云南省玉溪市红塔区玉兴路街道",
                          "province": "云南省",
                          "city": "玉溪市",
                          "district": "红塔区",
                          "street": "玉兴路街道",
                          "adcode": "530402",
                          "lat": 24.35123,
                          "lon": 102.54891
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            },
            sessionProvider = { SessionInfo("https://api.example.com", "tok") },
        )

        val res = api.reverseGeocode(24.35123, 102.54891)

        assertEquals("/api/china/map/reverse/", capturedPath)
        assertEquals("24.35123", capturedLat)
        assertEquals("102.54891", capturedLon)
        assertFalse(res.degraded)
        assertEquals("530402", res.adcode)
        assertEquals("玉溪市", res.city)
    }

    @Test
    fun `weather packingTemplates and homeDashboard decode server payloads`() = runTest {
        val api = KtorChinaApi(
            httpClient = client { req ->
                val body = when (req.url.encodedPath) {
                    "/api/china/weather/" -> """
                        {
                          "provider": "amap",
                          "resolved_adcode": "530400",
                          "city": "玉溪市",
                          "fallback_used": true,
                          "updated_at": "2026-12-19T10:00:00+08:00",
                          "live": {"weather": "多云", "temperature_c": 16, "humidity_pct": 52},
                          "forecasts": [{"date": "2026-12-19", "week": "周六", "day_weather": "晴", "high_c": 20, "low_c": 7}]
                        }
                    """
                    "/api/china/packing-templates/" -> """
                        {"templates": [{"id": "tpl_docs", "name": "证件与基础", "category": "general", "items": ["身份证"]}]}
                    """
                    "/api/china/home-dashboard/" -> """
                        {
                          "next_trip": {"trip_id": "t1", "title": "云南行", "status": "upcoming", "days_offset": 5, "checklist_done": 2, "checklist_total": 6},
                          "upcoming_schedule": [{"type": "transport", "id": "tr1", "trip_id": "t1", "title": "G79"}],
                          "budget_summary": {"trip_id": "t1", "currency": "CNY", "total_budget_cents": 500000, "total_spent_cents": 120000, "remaining_cents": 380000, "is_over_budget": false},
                          "footprint_summary": {"visited_provinces": 3, "visited_cities": 8, "visited_locations": 25},
                          "generated_at": "2026-12-19T12:00:00+08:00"
                        }
                    """
                    else -> error("Unexpected path: ${req.url.encodedPath}")
                }
                respond(body.trimIndent(), HttpStatusCode.OK, jsonHeaders)
            },
            sessionProvider = { SessionInfo("https://api.example.com", "tok") },
        )

        val weather = api.getWeather(adcode = "530402", city = "玉溪市")
        assertEquals("530400", weather.resolvedAdcode)
        assertTrue(weather.fallbackUsed)
        assertEquals(16, weather.live?.temperatureC)
        assertEquals("晴", weather.forecasts.single().dayWeather)

        val templates = api.getPackingTemplates()
        assertEquals("tpl_docs", templates.templates.single().id)

        val dashboard = api.getHomeDashboard()
        assertEquals("云南行", dashboard.nextTrip?.title)
        assertEquals("G79", dashboard.upcomingSchedule.single().title)
        assertEquals(500000L, dashboard.budgetSummary?.totalBudgetCents)
        assertEquals(25, dashboard.footprintSummary?.visitedLocations)
    }

    @Test
    fun `getTripExt and patchTripExt wrap payload under china_ext and decode typed domain`() = runTest {
        var patchMethod: HttpMethod? = null
        var patchBody = ""
        var capturedPath = ""

        val api = KtorChinaApi(
            httpClient = client { req ->
                capturedPath = req.url.encodedPath
                if (req.method == HttpMethod.Patch) {
                    patchMethod = req.method
                    patchBody = (req.body as TextContent).text
                }
                respond(
                    content = """
                        {
                          "id": "uuid-1",
                          "china_ext": {
                            "transport_mode": "high_speed_rail",
                            "terminal_or_waiting_area": "北京南站 二楼候车厅",
                            "gate": "12A",
                            "seat": "05车 12F"
                          }
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )
            },
            sessionProvider = { SessionInfo("https://api.example.com", "tok") },
        )

        val fetched = api.getTripExt("transportation", "uuid-1").toDomain(ChinaTripExtKind.TRANSPORTATION)
        assertEquals("/api/china/trip-ext/transportation/uuid-1/", capturedPath)
        val fetchedData = fetched.data as ChinaTripExtData.Transportation
        assertEquals("high_speed_rail", fetchedData.transportMode)
        assertEquals("12A", fetchedData.gate)

        val patched = api.patchTripExt(
            kind = "transportation",
            id = "uuid-1",
            payload = ChinaTripExtData.Transportation(gate = "12A", seat = "05车 12F").toJsonObject(),
        )
        assertEquals(HttpMethod.Patch, patchMethod)
        val sentRoot = defaultJson.parseToJsonElement(patchBody).jsonObject
        val sentExt = sentRoot["china_ext"]!!.jsonObject
        assertEquals("12A", sentExt["gate"]!!.jsonPrimitive.content)
        assertEquals("05车 12F", sentExt["seat"]!!.jsonPrimitive.content)
        assertEquals("uuid-1", patched.id)
    }

    @Test
    fun `uninitialized baseUrl throws IllegalStateException and non-2xx throws HttpException`() = runTest {
        val uninitApi = KtorChinaApi(
            httpClient = client { respond("{}", HttpStatusCode.OK, jsonHeaders) },
            sessionProvider = { SessionInfo("", null) },
        )
        assertFailsWith<IllegalStateException> { uninitApi.getPackingTemplates() }

        val failingApi = KtorChinaApi(
            httpClient = client { respond("{}", HttpStatusCode.ServiceUnavailable, jsonHeaders) },
            sessionProvider = { SessionInfo("https://api.example.com", "tok") },
        )
        val error = assertFailsWith<HttpException> { failingApi.getHomeDashboard() }
        assertEquals(503, error.code)
    }
}
