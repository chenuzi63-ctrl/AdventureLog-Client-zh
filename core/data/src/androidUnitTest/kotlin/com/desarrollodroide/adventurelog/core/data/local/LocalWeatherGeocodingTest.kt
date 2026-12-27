package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.desarrollodroide.adventurelog.core.common.coord.ChinaCoordTransform
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotCache
import com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshotStore
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LocalWeatherGeocodingTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).apply {
        execute(null, "PRAGMA foreign_keys = ON;", 0)
        AdventureLogLocalDatabase.Schema.create(this)
    }
    private val db = AdventureLogLocalDatabase(driver)
    private val store = object : AmapKeyStore {
        private var value: String? = null
        override fun read() = value
        override fun write(value: String?) { this.value = value }
    }

    @Test
    fun legacyKeyMigratesAndNetworkFailuresAreRedacted() = runTest(dispatcher) {
        val key = LocalAmapConfigRepository.AMAP_WEB_SERVICE_KEY
        db.localMetaQueries.upsert(key, "legacy")
        val repo = LocalAmapConfigRepository(store, HttpClient(MockEngine { error(it.url.toString()) }), dispatcher)
        repo.migrateLegacyKey(db)
        assertEquals("legacy", repo.getKey())
        assertNull(db.localMetaQueries.selectByKey(key).executeAsOneOrNull())
        assertEquals("网络请求失败，请检查网络连接", repo.testKeyValidity("legacy").errorMessage)
    }

    private val dispatcher = StandardTestDispatcher()

    private class MemoryStore : OfflineSnapshotStore {
        private val map = mutableMapOf<String, String>()
        override fun readText(sanitizedKey: String): String? = map[sanitizedKey]
        override fun writeTextAtomically(sanitizedKey: String, content: String) {
            map[sanitizedKey] = content
        }
        override fun delete(sanitizedKey: String): Boolean = map.remove(sanitizedKey) != null
        override fun deleteAll() = map.clear()
    }

    @After
    fun tearDown() = driver.close()

    private fun jsonHeaders() = headersOf(HttpHeaders.ContentType, "application/json")

    @Test
    fun amapConfigSavesReadsClearsObservesAndValidatesKey() = runTest(dispatcher) {
        val mockEngine = MockEngine { request ->
            val key = request.url.parameters["key"]
            when (key) {
                "valid-test-key-placeholder" -> respond(
                    content = """{"status":"1","info":"OK","infocode":"10000","districts":[]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                "invalid-key-placeholder" -> respond(
                    content = """{"status":"0","info":"INVALID_USER_KEY","infocode":"10001"}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
                else -> respond(
                    content = "boom",
                    status = HttpStatusCode.InternalServerError,
                )
            }
        }
        val repo = LocalAmapConfigRepository(store, HttpClient(mockEngine), dispatcher)

        assertNull(repo.getKey())
        assertFalse(repo.observeHasKey().first())

        repo.saveKey("  dummy-key-placeholder  ")
        assertEquals("dummy-key-placeholder", repo.getKey())
        assertTrue(repo.observeHasKey().first())

        repo.saveKey("   ")
        assertNull(repo.getKey())
        assertFalse(repo.observeHasKey().first())

        repo.saveKey("dummy-key-placeholder")
        repo.clearKey()
        assertNull(repo.getKey())
        assertFalse(repo.observeHasKey().first())

        assertFalse(repo.testKeyValidity("  ").isValid)
        assertTrue(repo.testKeyValidity("valid-test-key-placeholder").isValid)
        val invalid = repo.testKeyValidity("invalid-key-placeholder")
        assertFalse(invalid.isValid)
        assertEquals("10001", invalid.errorCode)
        assertTrue(invalid.errorMessage!!.contains("10001"))
        val httpErr = repo.testKeyValidity("server-err-placeholder")
        assertFalse(httpErr.isValid)
        assertEquals("HTTP_500", httpErr.errorCode)
    }

    @Test
    fun weatherUsesOpenMeteoByDefaultSwitchesToAmapAndFallsBackOnError() = runTest(dispatcher) {
        var amapFail = false
        var amapCalls = 0
        var openMeteoCalls = 0
        val engine = MockEngine { request ->
            when (request.url.host) {
                "restapi.amap.com" -> {
                    amapCalls++
                    if (amapFail) {
                        respond(
                            content = """{"status":"0","info":"DAILY_QUERY_OVER_LIMIT","infocode":"10003"}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    } else if (request.url.parameters["extensions"] == "base") {
                        respond(
                            content = """
                                {"status":"1","info":"OK","infocode":"10000","lives":[
                                  {"city":"西湖区","adcode":"330106","weather":"晴","temperature":"22","humidity":"55","winddirection":"东","reporttime":"2026-12-27 12:00:00"}
                                ]}
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    } else {
                        respond(
                            content = """
                                {"status":"1","info":"OK","infocode":"10000","forecasts":[
                                  {"city":"西湖区","adcode":"330106","casts":[
                                    {"date":"2026-12-27","dayweather":"多云","nightweather":"晴","daytemp":"15","nighttemp":"6","daywind":"北","nightwind":"东北"}
                                  ]}
                                ]}
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    }
                }
                "api.open-meteo.com" -> {
                    openMeteoCalls++
                    if (request.url.parameters["current"] != null) {
                        respond(
                            content = """
                                {"current":{"time":"2026-12-27T12:00","temperature_2m":12.5,"relative_humidity_2m":60,"apparent_temperature":11.0,"weather_code":2,"wind_speed_10m":9.2}}
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    } else {
                        respond(
                            content = """
                                {"daily":{"time":["2026-12-27","2026-12-28"],"weather_code":[0,61],"temperature_2m_max":[16.0,13.0],"temperature_2m_min":[5.0,4.0]}}
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    }
                }
                else -> respond("not found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(engine)
        val config = LocalAmapConfigRepository(store, client, dispatcher)
        var now = 1_000_000L
        val cache = OfflineSnapshotCache(MemoryStore(), clock = { now }, ioDispatcher = dispatcher)
        val weather = LocalWeatherRepository(client, config, cache, dispatcher, clock = { now })

        // No key -> Open-Meteo
        val omCurrent = weather.getCurrentWeather(30.25, 120.16, adcode = "330106").getOrThrow()
        assertEquals(WeatherSource.OPEN_METEO, omCurrent.source)
        assertEquals("多云", omCurrent.conditionText)
        assertEquals(1, openMeteoCalls)
        assertEquals(0, amapCalls)

        // Configure key -> Amap
        config.saveKey("test-key-placeholder")
        val amapCurrent = weather.getCurrentWeather(30.25, 120.16, adcode = "330106", forceRefresh = true).getOrThrow()
        assertEquals(WeatherSource.AMAP, amapCurrent.source)
        assertEquals(22.0, amapCurrent.temperatureC, 0.001)
        assertEquals("西湖区", amapCurrent.city)
        assertEquals(1, amapCalls)

        val amapForecast = weather.getForecast(30.25, 120.16, adcode = "330106").getOrThrow()
        assertEquals(WeatherSource.AMAP, amapForecast.source)
        assertEquals(1, amapForecast.days.size)

        // Amap failure -> auto-fallback to Open-Meteo
        amapFail = true
        val fallbackCurrent = weather.getCurrentWeather(30.25, 120.16, adcode = "330106", forceRefresh = true).getOrThrow()
        assertEquals(WeatherSource.OPEN_METEO, fallbackCurrent.source)
        assertEquals(2, openMeteoCalls)
        assertEquals(3, amapCalls)

        // Overseas coordinate -> Open-Meteo directly even with key configured
        amapFail = false
        val amapBeforeOverseas = amapCalls
        val overseas = weather.getCurrentWeather(48.8566, 2.3522).getOrThrow()
        assertEquals(WeatherSource.OPEN_METEO, overseas.source)
        assertEquals(amapBeforeOverseas, amapCalls)
    }

    @Test
    fun weatherCacheRespects30mCurrentAnd3hForecastTtl() = runTest(dispatcher) {
        var calls = 0
        val engine = MockEngine { request ->
            calls++
            if (request.url.parameters["current"] != null) {
                respond(
                    content = """{"current":{"time":"2026-12-27T12:00","temperature_2m":${10.0 + calls},"weather_code":0}}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            } else {
                respond(
                    content = """{"daily":{"time":["2026-12-27"],"weather_code":[0],"temperature_2m_max":[${15.0 + calls}],"temperature_2m_min":[5.0]}}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
        }
        val client = HttpClient(engine)
        val config = LocalAmapConfigRepository(store, client, dispatcher)
        var now = 10_000_000L
        val cache = OfflineSnapshotCache(MemoryStore(), clock = { now }, ioDispatcher = dispatcher)
        val weather = LocalWeatherRepository(client, config, cache, dispatcher, clock = { now })

        // Current: 30m TTL
        val c1 = weather.getCurrentWeather(30.251, 120.161).getOrThrow()
        assertEquals(1, calls)
        now += LocalWeatherRepository.CURRENT_CACHE_TTL_MS - 1L
        val c2 = weather.getCurrentWeather(30.252, 120.162).getOrThrow() // same 0.01 grid
        assertEquals(1, calls)
        assertEquals(c1.temperatureC, c2.temperatureC, 0.001)
        now += 1L
        weather.getCurrentWeather(30.251, 120.161).getOrThrow()
        assertEquals(2, calls)

        // Forecast: 3h TTL
        val f1 = weather.getForecast(30.25, 120.16).getOrThrow()
        assertEquals(3, calls)
        now += LocalWeatherRepository.FORECAST_CACHE_TTL_MS - 1L
        val f2 = weather.getForecast(30.25, 120.16).getOrThrow()
        assertEquals(3, calls)
        assertEquals(f1.days.first().tempMaxC, f2.days.first().tempMaxC)
        now += 1L
        weather.getForecast(30.25, 120.16).getOrThrow()
        assertEquals(4, calls)
    }

    @Test
    fun geocodingUsesNominatimWithUserAgentSwitchesToAmapFallsBackAndCaches10m() = runTest(dispatcher) {
        var amapFail = false
        var nominatimCalls = 0
        var amapCalls = 0
        val seenUserAgents = mutableListOf<String?>()
        val (westLakeGcjLng, westLakeGcjLat) = ChinaCoordTransform.wgs84ToGcj02(120.1551, 30.2741)

        val engine = MockEngine { request ->
            when (request.url.host) {
                "nominatim.openstreetmap.org" -> {
                    nominatimCalls++
                    seenUserAgents.add(request.headers[HttpHeaders.UserAgent])
                    if (request.url.encodedPath.endsWith("/search")) {
                        respond(
                            content = """
                                [{"place_id":123,"lat":"30.2500","lon":"120.1600","name":"West Lake","display_name":"West Lake, Hangzhou, China","type":"lake","address":{"state":"Zhejiang","city":"Hangzhou","suburb":"Xihu","country_code":"cn"}}]
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    } else {
                        respond(
                            content = """
                                {"display_name":"Xihu District, Hangzhou, China","address":{"state":"Zhejiang","city":"Hangzhou","suburb":"Xihu","country_code":"cn"}}
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    }
                }
                "restapi.amap.com" -> {
                    amapCalls++
                    if (amapFail) {
                        respond(
                            content = """{"status":"0","info":"QPS_HAS_EXCEEDED_THE_LIMIT","infocode":"10019"}""",
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    } else if (request.url.encodedPath.endsWith("/place/text")) {
                        respond(
                            content = """
                                {"status":"1","info":"OK","infocode":"10000","pois":[
                                  {"id":"B023B08","name":"西湖风景区","type":"风景名胜","address":"龙井路1号","location":"$westLakeGcjLng,$westLakeGcjLat","pname":"浙江省","cityname":"杭州市","adname":"西湖区","adcode":"330106"}
                                ]}
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    } else {
                        respond(
                            content = """
                                {"status":"1","info":"OK","infocode":"10000","regeocode":{
                                  "formatted_address":"北京市东城区天安门",
                                  "addressComponent":{"province":"北京市","city":[],"district":"东城区","adcode":"110101"}
                                }}
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = jsonHeaders(),
                        )
                    }
                }
                else -> respond("not found", HttpStatusCode.NotFound)
            }
        }

        val client = HttpClient(engine)
        val config = LocalAmapConfigRepository(store, client, dispatcher)
        var now = 50_000_000L
        val cache = OfflineSnapshotCache(MemoryStore(), clock = { now }, ioDispatcher = dispatcher)
        val geocoding = LocalGeocodingRepository(client, config, cache, dispatcher, clock = { now })

        // No key -> OSM Nominatim with User-Agent
        val osmPoi = geocoding.searchPoi("West Lake").getOrThrow()
        assertEquals(1, osmPoi.size)
        assertEquals(GeocodingSource.OSM_NOMINATIM, osmPoi.first().source)
        assertNotNull(seenUserAgents.first())
        assertTrue(seenUserAgents.first()!!.contains("AdventureLogLocal"))

        // Configure key -> Amap POI converts GCJ-02 back to WGS-84 & returns 6-digit adcode
        config.saveKey("test-key-placeholder")
        val amapPoi = geocoding.searchPoi("西湖").getOrThrow()
        assertEquals(1, amapPoi.size)
        assertEquals(GeocodingSource.AMAP, amapPoi.first().source)
        assertEquals("330106", amapPoi.first().adcode)
        assertTrue(abs(amapPoi.first().latitude - 30.2741) < 0.001)
        assertTrue(abs(amapPoi.first().longitude - 120.1551) < 0.001)

        // Amap reverse geocode handles municipality city: [] and caches for 10 minutes
        val rev1 = geocoding.reverseGeocode(39.90871, 116.39749).getOrThrow()
        assertEquals(GeocodingSource.AMAP, rev1.source)
        assertEquals("110101", rev1.adcode)
        assertEquals("北京市", rev1.city)
        val amapAfterRev1 = amapCalls

        now += LocalGeocodingRepository.REVERSE_GEOCODE_CACHE_TTL_MS - 1L
        val rev2 = geocoding.reverseGeocode(39.90872, 116.39748).getOrThrow() // rounds to same 4 decimals
        assertEquals(amapAfterRev1, amapCalls)
        assertEquals(rev1.adcode, rev2.adcode)

        // After TTL + Amap error -> auto-fallback to OSM Nominatim
        now += 1L
        amapFail = true
        val revFallback = geocoding.reverseGeocode(39.90871, 116.39749).getOrThrow()
        assertEquals(GeocodingSource.OSM_NOMINATIM, revFallback.source)
        assertEquals(2, nominatimCalls)
    }
}
