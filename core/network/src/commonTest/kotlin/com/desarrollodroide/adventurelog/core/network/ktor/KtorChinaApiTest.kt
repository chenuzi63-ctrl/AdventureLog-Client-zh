package com.desarrollodroide.adventurelog.core.network.ktor

import com.desarrollodroide.adventurelog.core.model.ChinaTripExtData
import com.desarrollodroide.adventurelog.core.model.ChinaTripExtKind
import com.desarrollodroide.adventurelog.core.network.ktor.api.KtorChinaApi
import com.desarrollodroide.adventurelog.core.network.model.china.ChinaFootprintSummaryDTO
import com.desarrollodroide.adventurelog.core.network.model.china.FootprintCheckInRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripBudgetUpdateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseCreateRequestDTO
import com.desarrollodroide.adventurelog.core.network.model.china.TripExpenseUpdateRequestDTO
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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KtorChinaApiTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    @Test
    fun `home footprint keeps an unknown location total separate from visited count`() {
        val footprint = ChinaFootprintSummaryDTO(
            visitedLocations = 1,
            districtsCount = 1,
        ).toDomain()

        assertEquals(1, footprint.visitedLocations)
        assertEquals(1, footprint.districtsCount)
        assertNull(footprint.totalLocations)
    }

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
                          "footprint_summary": {"provinces_count": 2, "provinces_total": 34, "cities_count": 5, "districts_count": 7, "scenic_5a_count": 3, "scenic_4a_count": 4, "rail_lines_count": 2, "national_roads_count": 1, "province_adcodes": ["510000", "530000"]},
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

        val dashboard = api.getHomeDashboard().toDomain()
        assertEquals("云南行", dashboard.nextTrip?.title)
        assertEquals("G79", dashboard.upcomingSchedule.single().title)
        assertEquals(500000L, dashboard.budgetSummary?.totalBudgetCents)
        assertEquals(2, dashboard.footprintSummary?.visitedProvinces)
        assertEquals(34, dashboard.footprintSummary?.provincesTotal)
        assertEquals(5, dashboard.footprintSummary?.visitedCities)
        assertEquals(7, dashboard.footprintSummary?.districtsCount)
        assertEquals(3, dashboard.footprintSummary?.scenic5aCount)
        assertEquals(4, dashboard.footprintSummary?.scenic4aCount)
        assertEquals(2, dashboard.footprintSummary?.railLinesCount)
        assertEquals(1, dashboard.footprintSummary?.nationalRoadsCount)
        assertEquals(listOf("510000", "530000"), dashboard.footprintSummary?.provinceAdcodes)
        assertEquals(0, dashboard.footprintSummary?.visitedLocations)
        assertNull(dashboard.footprintSummary?.totalLocations)
    }

    @Test
    fun `collection trip extensions decode grouped entries and missing groups`() = runTest {
        var body = """
            {
              "transportation":{"t":{"id":"t","china_ext":{"gate":"A1"}}},
              "lodging":{"h":{"id":"h","china_ext":{"phone":"123"}}},
              "location":{"l":{"id":"l","china_ext":{"opening_hours":"9-5"}}}
            }
        """.trimIndent()
        val api = KtorChinaApi(
            httpClient = client { req ->
                assertEquals(HttpMethod.Get, req.method)
                assertEquals("/api/china/collections/trip-1/trip-ext/", req.url.encodedPath)
                respond(content = body, status = HttpStatusCode.OK, headers = jsonHeaders)
            },
            sessionProvider = { SessionInfo("https://api.example.com", "tok") },
        )
        val batch = api.getCollectionTripExtensions("trip-1")
        assertEquals("A1", batch.transportation.getValue("t").chinaExt.getValue("gate").jsonPrimitive.content)
        assertEquals("123", batch.lodging.getValue("h").chinaExt.getValue("phone").jsonPrimitive.content)
        assertEquals("9-5", batch.location.getValue("l").chinaExt.getValue("opening_hours").jsonPrimitive.content)

        body = "{}"
        val empty = api.getCollectionTripExtensions("trip-1")
        assertEquals(0, empty.transportation.size + empty.lodging.size + empty.location.size)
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
            payload = ChinaTripExtData.Transportation(gate = "12A", seat = "05车 12F")
                .toJsonObject(includeNulls = true),
        )
        assertEquals(HttpMethod.Patch, patchMethod)
        val sentRoot = defaultJson.parseToJsonElement(patchBody).jsonObject
        val sentExt = sentRoot["china_ext"]!!.jsonObject
        assertEquals("12A", sentExt["gate"]!!.jsonPrimitive.content)
        assertEquals("05车 12F", sentExt["seat"]!!.jsonPrimitive.content)
        assertEquals(JsonNull, sentExt["boarding_time"])
        assertEquals(JsonNull, sentExt["transport_mode"])
        assertEquals("uuid-1", patched.id)
    }

    @Test
    fun `trip ext POST encoding stays sparse unless PATCH explicitly requests nulls`() {
        val sparse = ChinaTripExtData.Transportation(gate = "12A").toJsonObject()
        val raw = ChinaTripExtData.Raw(mapOf("gate" to "12A", "seat" to null)).toJsonObject()

        assertEquals(setOf("gate"), sparse.keys)
        assertEquals(setOf("gate"), raw.keys)
        assertEquals(JsonNull, ChinaTripExtData.Raw(mapOf("seat" to null))
            .toJsonObject(includeNulls = true)["seat"])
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

    @Test
    fun `trip budget get and patch send auth and encode sparse integer-cent bodies`() = runTest {
        var getMethod: HttpMethod? = null
        var getPath = ""
        var getToken = ""
        var patchMethod: HttpMethod? = null
        var patchPath = ""
        var patchToken = ""
        val patchBodies = mutableListOf<String>()

        val budgetJson = """
            {
              "trip_id": "trip-123",
              "currency": "CNY",
              "total_budget_cents": 10000,
              "total_spent_cents": 12345,
              "remaining_cents": -2345,
              "is_over_budget": true,
              "by_category": [
                {
                  "category": "transport",
                  "total_spent_cents": 9007199254740993,
                  "limit_cents": null,
                  "remaining_cents": null,
                  "is_over_limit": false
                },
                {
                  "category": "food",
                  "total_spent_cents": 8000,
                  "limit_cents": 7000,
                  "remaining_cents": -1000,
                  "is_over_limit": true
                }
              ],
              "category_limits_json": {"food": 7000},
              "note": "含纪念品",
              "updated_at": "2026-12-19T12:00:00+08:00"
            }
        """.trimIndent()

        val api = KtorChinaApi(
            httpClient = client { req ->
                when (req.method) {
                    HttpMethod.Get -> {
                        getMethod = req.method
                        getPath = req.url.encodedPath
                        getToken = req.headers[SESSION_TOKEN_HEADER].orEmpty()
                        respond(budgetJson, HttpStatusCode.OK, jsonHeaders)
                    }
                    HttpMethod.Patch -> {
                        patchMethod = req.method
                        patchPath = req.url.encodedPath
                        patchToken = req.headers[SESSION_TOKEN_HEADER].orEmpty()
                        patchBodies += (req.body as TextContent).text
                        respond(budgetJson, HttpStatusCode.OK, jsonHeaders)
                    }
                    else -> error("Unexpected method: ${req.method}")
                }
            },
            sessionProvider = { SessionInfo("https://api.example.com/", "tok_budget") },
        )

        val summary = api.getTripBudget(" trip-123 ")
        assertEquals(HttpMethod.Get, getMethod)
        assertEquals("/api/china/budgets/trip-123/", getPath)
        assertEquals("tok_budget", getToken)
        assertEquals(10000L, summary.totalBudgetCents)
        assertEquals(12345L, summary.totalSpentCents)
        assertEquals(-2345L, summary.remainingCents)
        assertTrue(summary.isOverBudget)
        assertEquals(2, summary.byCategory.size)
        assertEquals(9007199254740993L, summary.byCategory.first().totalSpentCents)
        assertNull(summary.byCategory.first().limitCents)
        assertNull(summary.byCategory.first().remainingCents)
        assertEquals(7000L, summary.byCategory.last().limitCents)
        assertEquals(-1000L, summary.byCategory.last().remainingCents)
        assertTrue(summary.byCategory.last().isOverLimit)
        assertEquals(mapOf("food" to 7000L), summary.categoryLimitsJson)
        assertEquals("含纪念品", summary.note)
        assertEquals("2026-12-19T12:00:00+08:00", summary.updatedAt)

        api.patchTripBudget("trip-123", TripBudgetUpdateRequestDTO(note = "仅更新备注"))
        val sparseBody = defaultJson.parseToJsonElement(patchBodies[0]).jsonObject
        assertEquals(setOf("note"), sparseBody.keys)
        assertEquals("仅更新备注", sparseBody["note"]!!.jsonPrimitive.content)

        api.patchTripBudget(
            "trip-123",
            TripBudgetUpdateRequestDTO(
                totalBudgetCents = 10001L,
                categoryLimitsJson = mapOf("food" to 5000L),
                note = "含纪念品",
            ),
        )
        val fullBody = defaultJson.parseToJsonElement(patchBodies[1]).jsonObject
        assertEquals(setOf("total_budget_cents", "category_limits_json", "note"), fullBody.keys)
        assertEquals(10001L, fullBody["total_budget_cents"]!!.jsonPrimitive.content.toLong())
        assertEquals(
            5000L,
            fullBody["category_limits_json"]!!.jsonObject["food"]!!.jsonPrimitive.content.toLong(),
        )
        assertEquals(HttpMethod.Patch, patchMethod)
        assertEquals("/api/china/budgets/trip-123/", patchPath)
        assertEquals("tok_budget", patchToken)
    }

    @Test
    fun `trip expenses list create patch and delete use nested routes and expected methods`() = runTest {
        val calls = mutableListOf<Triple<HttpMethod, String, String>>()
        val tokens = mutableListOf<String>()
        val createdResponse = """
            {
              "id": 43,
              "trip_id": "trip-123",
              "title": "火锅",
              "amount_cents": 6600,
              "category": "food",
              "spent_date": "2026-12-18",
              "note": "两人餐",
              "location_id": null
            }
        """.trimIndent()
        val patchedResponse = """
            {
              "id": 42,
              "trip_id": "trip-123",
              "title": "购物",
              "amount_cents": 2000,
              "category": "shopping",
              "spent_date": "2026-12-19",
              "note": "二等座",
              "location_id": null
            }
        """.trimIndent()

        val api = KtorChinaApi(
            httpClient = client { req ->
                tokens += req.headers[SESSION_TOKEN_HEADER].orEmpty()
                val body = if (req.method == HttpMethod.Post || req.method == HttpMethod.Patch) {
                    (req.body as TextContent).text
                } else {
                    ""
                }
                calls += Triple(req.method, req.url.encodedPath, body)
                when (req.method) {
                    HttpMethod.Get -> respond(
                        """
                            {
                              "trip_id": "trip-123",
                              "count": 1,
                              "results": [
                                {
                                  "id": 42,
                                  "trip_id": "trip-123",
                                  "title": "高铁票",
                                  "amount_cents": 1234,
                                  "category": "transport",
                                  "spent_date": "2026-12-19",
                                  "note": "二等座",
                                  "location_id": "loc-uuid"
                                }
                              ]
                            }
                        """.trimIndent(),
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                    HttpMethod.Post -> respond(createdResponse, HttpStatusCode.Created, jsonHeaders)
                    HttpMethod.Patch -> respond(patchedResponse, HttpStatusCode.OK, jsonHeaders)
                    HttpMethod.Delete -> respond("", HttpStatusCode.NoContent)
                    else -> error("Unexpected method: ${req.method}")
                }
            },
            sessionProvider = { SessionInfo("https://api.example.com", "tok_budget") },
        )

        val listed = api.getTripExpenses("trip-123")
        assertEquals(1, listed.count)
        assertEquals(42L, listed.results.single().id)
        assertEquals("loc-uuid", listed.results.single().locationId)

        val created = api.createTripExpense(
            "trip-123",
            TripExpenseCreateRequestDTO(
                title = "火锅",
                amountCents = 6600L,
                category = "food",
                spentDate = "2026-12-18",
                note = "两人餐",
            ),
        )
        assertEquals(43L, created.id)
        assertEquals(6600L, created.amountCents)

        val patched = api.patchTripExpense(
            "trip-123",
            " 42 ",
            TripExpenseUpdateRequestDTO(
                title = "购物",
                amountCents = 2000L,
                category = "shopping",
                clearLocation = true,
            ),
        )
        assertEquals("shopping", patched.category)

        api.deleteTripExpense("trip-123", "42")

        assertEquals(4, calls.size)
        assertEquals(HttpMethod.Get, calls[0].first)
        assertEquals("/api/china/budgets/trip-123/expenses/", calls[0].second)
        assertEquals(HttpMethod.Post, calls[1].first)
        assertEquals("/api/china/budgets/trip-123/expenses/", calls[1].second)
        assertEquals(HttpMethod.Patch, calls[2].first)
        assertEquals("/api/china/budgets/trip-123/expenses/42/", calls[2].second)
        assertEquals(HttpMethod.Delete, calls[3].first)
        assertEquals("/api/china/budgets/trip-123/expenses/42/", calls[3].second)
        assertTrue(tokens.all { it == "tok_budget" })

        val createBody = defaultJson.parseToJsonElement(calls[1].third).jsonObject
        assertEquals(
            setOf("title", "amount_cents", "category", "spent_date", "note"),
            createBody.keys,
        )
        assertEquals("火锅", createBody["title"]!!.jsonPrimitive.content)
        assertEquals(6600L, createBody["amount_cents"]!!.jsonPrimitive.content.toLong())
        assertEquals("2026-12-18", createBody["spent_date"]!!.jsonPrimitive.content)

        val patchBody = defaultJson.parseToJsonElement(calls[2].third).jsonObject
        assertEquals(setOf("title", "amount_cents", "category", "location_id"), patchBody.keys)
        assertEquals(2000L, patchBody["amount_cents"]!!.jsonPrimitive.content.toLong())
        assertEquals(JsonNull, patchBody["location_id"])
    }

    @Test
    fun `footprint summary scenic and transport endpoints send filters and decode server rows`() = runTest {
        val scenicParams = mutableListOf<Map<String, String>>()
        val transportKinds = mutableListOf<String>()
        val paths = mutableListOf<String>()
        val tokens = mutableListOf<String>()

        val api = KtorChinaApi(
            httpClient = client { req ->
                paths += req.url.encodedPath
                tokens += req.headers[SESSION_TOKEN_HEADER].orEmpty()
                when (req.url.encodedPath) {
                    "/api/china/footprints/summary/" -> respond(
                        """
                            {
                              "provinces_count": 4,
                              "provinces_total": 34,
                              "cities_count": 9,
                              "districts_count": 12,
                              "scenic_5a_count": 3,
                              "scenic_4a_count": 8,
                              "rail_lines_count": 2,
                              "national_roads_count": 5,
                              "province_adcodes": ["510000", "530000", "110000", "310000"]
                            }
                        """.trimIndent(),
                        HttpStatusCode.OK,
                        jsonHeaders,
                    )
                    "/api/china/footprints/scenic/" -> {
                        scenicParams += req.url.parameters.entries()
                            .associate { it.key to it.value.first() }
                        respond(
                            """
                                {
                                  "count": 1,
                                  "results": [
                                    {
                                      "code": "SC5A",
                                      "name": "九寨沟",
                                      "level": "5A",
                                      "province_adcode": "510000",
                                      "city_adcode": "513200",
                                      "region_text": "四川省阿坝州",
                                      "longitude": 103.9186,
                                      "latitude": 33.2604,
                                      "checked_in": true,
                                      "visit_count": 2,
                                      "last_visited_date": "2026-01-03"
                                    }
                                  ]
                                }
                            """.trimIndent(),
                            HttpStatusCode.OK,
                            jsonHeaders,
                        )
                    }
                    "/api/china/footprints/transport/" -> {
                        val kind = req.url.parameters["kind"].orEmpty()
                        transportKinds += kind
                        val payload = if (kind == "national_road") {
                            """
                                {
                                  "kind": "national_road",
                                  "count": 1,
                                  "results": [
                                    {
                                      "code": "G318",
                                      "name": "沪聂线",
                                      "kind": "national_road",
                                      "region_hint": "华东、华中、西南",
                                      "checked_in": false,
                                      "visit_count": 0,
                                      "last_visited_date": null
                                    }
                                  ]
                                }
                            """
                        } else {
                            """
                                {
                                  "kind": "rail_line",
                                  "count": 1,
                                  "results": [
                                    {
                                      "code": "HSR_JINGHU",
                                      "name": "京沪高速铁路",
                                      "kind": "rail_line",
                                      "start_city": "北京",
                                      "end_city": "上海",
                                      "checked_in": true,
                                      "visit_count": 1,
                                      "last_visited_date": "2026-01-03"
                                    }
                                  ]
                                }
                            """
                        }
                        respond(payload.trimIndent(), HttpStatusCode.OK, jsonHeaders)
                    }
                    else -> error("Unexpected path: ${req.url.encodedPath}")
                }
            },
            sessionProvider = { SessionInfo("https://api.example.com/", "tok_fp") },
        )

        val summary = api.getFootprintSummary()
        assertEquals(4, summary.provincesCount)
        assertEquals(34, summary.provincesTotal)
        assertEquals(9, summary.citiesCount)
        assertEquals(12, summary.districtsCount)
        assertEquals(3, summary.scenic5aCount)
        assertEquals(8, summary.scenic4aCount)
        assertEquals(2, summary.railLinesCount)
        assertEquals(5, summary.nationalRoadsCount)
        assertEquals(listOf("510000", "530000", "110000", "310000"), summary.provinceAdcodes)

        api.getScenicFootprints()
        val scenic = api.getScenicFootprints(
            level = " 5A ",
            province = " 510000 ",
            checkedIn = true,
        )
        assertEquals(emptyMap(), scenicParams[0])
        assertEquals(
            mapOf("level" to "5A", "province" to "510000", "checked_in" to "true"),
            scenicParams[1],
        )
        assertEquals(1, scenic.count)
        val spot = scenic.results.single()
        assertEquals("SC5A", spot.code)
        assertEquals("九寨沟", spot.name)
        assertEquals("5A", spot.level)
        assertEquals("510000", spot.provinceAdcode)
        assertEquals("513200", spot.cityAdcode)
        assertEquals("四川省阿坝州", spot.regionText)
        assertTrue(spot.checkedIn)
        assertEquals(2, spot.visitCount)
        assertEquals("2026-01-03", spot.lastVisitedDate)

        val rail = api.getTransportFootprints(" rail_line ")
        val road = api.getTransportFootprints("national_road")
        assertEquals(listOf("rail_line", "national_road"), transportKinds)
        assertEquals("rail_line", rail.kind)
        val railRow = rail.results.single()
        assertEquals("HSR_JINGHU", railRow.code)
        assertEquals("北京", railRow.startCity)
        assertEquals("上海", railRow.endCity)
        assertTrue(railRow.checkedIn)
        assertEquals("2026-01-03", railRow.lastVisitedDate)
        assertEquals("national_road", road.kind)
        val roadRow = road.results.single()
        assertEquals("G318", roadRow.code)
        assertEquals("华东、华中、西南", roadRow.regionHint)
        assertFalse(roadRow.checkedIn)
        assertNull(roadRow.lastVisitedDate)

        assertEquals(
            listOf(
                "/api/china/footprints/summary/",
                "/api/china/footprints/scenic/",
                "/api/china/footprints/scenic/",
                "/api/china/footprints/transport/",
                "/api/china/footprints/transport/",
            ),
            paths,
        )
        assertTrue(tokens.all { it == "tok_fp" })
    }

    @Test
    fun `footprint check-in create and delete hit check-in routes with auth`() = runTest {
        var postPath = ""
        var postToken = ""
        var postBody = ""
        var deletePath = ""
        var deleteToken = ""
        var deleteMethod: HttpMethod? = null

        val api = KtorChinaApi(
            httpClient = client { req ->
                when (req.method) {
                    HttpMethod.Post -> {
                        postPath = req.url.encodedPath
                        postToken = req.headers[SESSION_TOKEN_HEADER].orEmpty()
                        postBody = (req.body as TextContent).text
                        respond(
                            """
                                {
                                  "id": 7,
                                  "kind": "scenic",
                                  "target_code": "SC5A",
                                  "source": "manual",
                                  "visited_date": "2026-01-02",
                                  "location_id": null,
                                  "note": "第一次打卡",
                                  "created_at": "2026-12-19T10:00:00+08:00",
                                  "updated_at": "2026-12-19T10:00:00+08:00"
                                }
                            """.trimIndent(),
                            HttpStatusCode.Created,
                            jsonHeaders,
                        )
                    }
                    HttpMethod.Delete -> {
                        deleteMethod = req.method
                        deletePath = req.url.encodedPath
                        deleteToken = req.headers[SESSION_TOKEN_HEADER].orEmpty()
                        respond("", HttpStatusCode.NoContent)
                    }
                    else -> error("Unexpected method: ${req.method}")
                }
            },
            sessionProvider = { SessionInfo("https://api.example.com", "tok_checkin") },
        )

        val created = api.createFootprintCheckIn(
            FootprintCheckInRequestDTO(
                kind = "scenic",
                targetCode = "SC5A",
                visitedDate = "2026-01-02",
                note = "第一次打卡",
            ),
        )
        assertEquals("/api/china/footprints/check-in/", postPath)
        assertEquals("tok_checkin", postToken)
        val body = defaultJson.parseToJsonElement(postBody).jsonObject
        assertEquals(setOf("kind", "target_code", "visited_date", "note"), body.keys)
        assertEquals("scenic", body["kind"]!!.jsonPrimitive.content)
        assertEquals("SC5A", body["target_code"]!!.jsonPrimitive.content)
        assertEquals("2026-01-02", body["visited_date"]!!.jsonPrimitive.content)
        assertEquals("第一次打卡", body["note"]!!.jsonPrimitive.content)
        assertEquals(7L, created.id)
        assertEquals("manual", created.source)
        assertEquals("SC5A", created.targetCode)
        assertEquals("2026-01-02", created.visitedDate)

        api.deleteFootprintCheckIn(" 7 ")
        assertEquals(HttpMethod.Delete, deleteMethod)
        assertEquals("/api/china/footprints/check-in/7/", deletePath)
        assertEquals("tok_checkin", deleteToken)
    }

    @Test
    fun `annual footprint report sends year query and decodes aggregate`() = runTest {
        val years = mutableListOf<String?>()
        var path = ""
        var token = ""
        val reportJson = """
            {
              "year": 2026,
              "new_provinces_count": 2,
              "new_cities_count": 3,
              "new_districts_count": 4,
              "new_scenic_count": 5,
              "new_scenic_5a_count": 1,
              "new_scenic_4a_count": 4,
              "new_rail_lines_count": 2,
              "new_national_roads_count": 1,
              "new_provinces": [{"adcode": "510000", "name": "四川省"}],
              "new_cities": [],
              "new_districts": [],
              "top_provinces": [
                {"adcode": "510000", "name": "四川省", "visit_days": 5, "visit_count": 7}
              ],
              "travel_days": 12
            }
        """.trimIndent()

        val api = KtorChinaApi(
            httpClient = client { req ->
                path = req.url.encodedPath
                token = req.headers[SESSION_TOKEN_HEADER].orEmpty()
                years += req.url.parameters["year"]
                respond(reportJson, HttpStatusCode.OK, jsonHeaders)
            },
            sessionProvider = { SessionInfo("https://api.example.com", "tok_annual") },
        )

        val report = api.getAnnualFootprintReport(2026)
        assertEquals("/api/china/footprints/annual-report/", path)
        assertEquals("tok_annual", token)
        assertEquals(listOf<String?>("2026"), years)
        assertEquals(2026, report.year)
        assertEquals(2, report.newProvincesCount)
        assertEquals(3, report.newCitiesCount)
        assertEquals(4, report.newDistrictsCount)
        assertEquals(5, report.newScenicCount)
        assertEquals(2, report.newRailLinesCount)
        assertEquals(1, report.newNationalRoadsCount)
        assertEquals(12, report.travelDays)
        assertEquals("510000", report.topProvinces.single().adcode)
        assertEquals("四川省", report.topProvinces.single().name)
        assertEquals(5, report.topProvinces.single().visitDays)
        assertEquals(7, report.topProvinces.single().visitCount)

        api.getAnnualFootprintReport(null)
        assertEquals(listOf<String?>("2026", null), years)
    }
}
