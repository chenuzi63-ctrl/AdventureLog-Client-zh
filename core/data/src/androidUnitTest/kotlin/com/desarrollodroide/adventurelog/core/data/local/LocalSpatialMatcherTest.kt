package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import java.io.File
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class LocalSpatialMatcherTest {
    private companion object {
        val assets = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { it.resolve("composeApp/src/androidMain/assets/china_static") }
            .first { it.isDirectory }
        val catalog = ChinaStaticCatalogLoader { assets.resolve(it).inputStream() }
        val matcher = LocalSpatialMatcher { catalog.provinces }
    }

    @Test
    fun realCatalogsAreLoadedOnDemandAndCached() {
        val reads = mutableListOf<String>()
        val loader = ChinaStaticCatalogLoader { name ->
            reads += name
            assets.resolve(name).inputStream()
        }
        val local = LocalSpatialMatcher { loader.provinces }
        assertEquals(emptyList<String>(), reads)
        repeat(2) { assertEquals("110000", local.matchProvince(39.9042, 116.4074)?.adcode) }
        assertEquals(listOf("china_regions.geojson"), reads)
        assertSame(loader.provinces, loader.provinces)
        assertEquals(34, loader.provinces.distinctBy { it.province.adcode }.size)
        repeat(2) {
            assertEquals("WGS84", loader.metadata.getValue("crs").jsonPrimitive.content)
            assertEquals(40, loader.regions.size)
            assertEquals("510100", loader.regions.single { it.adcode == "510107" }.parentAdcode)
            assertEquals(mapOf("5A" to 359, "4A" to 2), loader.scenicSpots.groupingBy { it.level }.eachCount())
            assertEquals(39, loader.transport.railLines.size)
            assertEquals(27, loader.transport.nationalRoads.size)
        }
        assertEquals(5, reads.size)
    }

    @Test
    fun matchesAllProvinceSeedsAndRepresentativeCities() {
        val seeds = catalog.regions.filter { it.level == "province" }
        assertEquals(34, seeds.size)
        for (seed in seeds) {
            assertEquals(ProvinceMatch(seed.adcode, seed.name), matcher.matchProvince(seed.lat, seed.lon))
        }
        assertEquals("110000", matcher.matchProvince(39.9042, 116.4074)?.adcode)
        assertEquals("120000", matcher.matchProvince(39.0842, 117.2010)?.adcode)
        assertEquals("310000", matcher.matchProvince(31.2304, 121.4737)?.adcode)
        assertEquals("510000", matcher.matchProvince(30.5723, 104.0665)?.adcode)
        assertEquals("540000", matcher.matchProvince(29.6520, 91.1721)?.adcode)
        assertEquals("710000", matcher.matchProvince(25.0330, 121.5654)?.adcode)
        assertEquals("810000", matcher.matchProvince(22.3193, 114.1694)?.adcode)
        assertEquals("820000", matcher.matchProvince(22.1987, 113.5439)?.adcode)
    }

    @Test
    fun rejectsForeignOceanAndInvalidCoordinates() {
        assertNull(matcher.matchProvince(35.6762, 139.6503))
        assertNull(matcher.matchProvince(51.5074, -0.1278))
        assertNull(matcher.matchProvince(0.0, -150.0))
        assertNull(matcher.matchProvince(Double.NaN, 116.0))
        assertNull(matcher.matchProvince(39.0, Double.POSITIVE_INFINITY))
    }

    @Test
    fun tianjinHoleIsCoveredByHebeiExclave() {
        val tianjin = LocalSpatialMatcher { catalog.provinces.filter { it.province.adcode == "120000" } }
        assertNull(tianjin.matchProvince(39.37, 117.62))
        assertEquals("130000", matcher.matchProvince(39.37, 117.62)?.adcode)
        val hebei = LocalSpatialMatcher { catalog.provinces.filter { it.province.adcode == "130000" } }
        assertNull(hebei.matchProvince(39.9042, 116.4074))
        assertNull(hebei.matchProvince(39.0842, 117.2010))
    }

    @Test
    fun coversEdgesAndVerticesButExcludesHoleInteriorAndIslandGap() {
        val input = """
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"adcode":"110000","name":"test"},
               "geometry":{"type":"MultiPolygon","coordinates":[
                 [[[0,0],[8,0],[8,8],[0,8],[0,0]],[[2,2],[6,2],[6,6],[2,6],[2,2]]],
                 [[[10,0],[14,0],[10,4],[10,0]]]
               ]}}
            ]}
        """.trimIndent()
        val polygons = input.byteInputStream().use(ChinaStaticCatalogLoader::parseProvinces)
        val local = LocalSpatialMatcher { polygons }
        val expected = ProvinceMatch("110000", "test")
        assertEquals(expected, local.matchProvince(0.0, 0.0))
        assertEquals(expected, local.matchProvince(4.0, 8.0))
        assertEquals(expected, local.matchProvince(2.0, 4.0))
        assertEquals(expected, local.matchProvince(6.0, 6.0))
        assertEquals(expected, local.matchProvince(2.0, 12.0))
        assertEquals(expected, local.matchProvince(4.0, 1.0))
        assertNull(local.matchProvince(4.0, 4.0))
        assertNull(local.matchProvince(1.0, 9.0))
        assertNull(local.matchProvince(3.0, 13.0))
    }

    @Test
    fun upsertsNormalizeCodesAndKeepDashboardInSync() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            AdventureLogLocalDatabase.Schema.create(driver)
            val db = AdventureLogLocalDatabase(driver)
            val repository = LocalChinaExtRepository(db, dispatcher)
            val home = LocalHomeDashboardRepository(db, dispatcher)
            val service = LocalFootprintService(repository, matcher, dispatcher)
            val district = LocalFootprintCheckinRecord(
                id = "a", adcode = "510107", checkedAt = 1L, source = "manual",
                scenicId = "SC_5A_CN_1208", railId = "HSR_JINGHU", highwayId = "G318",
            )
            val expected = district.copy(provinceCode = "510000", cityCode = "510100", districtCode = "510107")
            assertEquals(expected, service.upsertCheckin(district, 39.9042, 116.4074))
            assertEquals(expected, repository.getCheckin("a"))
            service.upsertCheckin(district.copy(id = "b"))
            assertEquals(LocalFootprintStats(2, 1, 1, 1, 1, 1, 1), home.getDashboard().footprintStats)

            val city = service.upsertCheckin(expected.copy(adcode = "510100"))!!
            assertEquals("510100", city.cityCode)
            assertNull(city.districtCode)
            val province = service.upsertCheckin(expected.copy(id = "b", adcode = "510000"))!!
            assertEquals("510000", province.provinceCode)
            assertNull(province.cityCode)
            assertNull(province.districtCode)
            assertEquals(LocalFootprintStats(2, 1, 1, 0, 1, 1, 1), home.getDashboard().footprintStats)

            val beijing = service.upsertCheckin(district.copy(id = "c", adcode = "110101"))!!
            assertEquals("110000", beijing.provinceCode)
            assertEquals("110100", beijing.cityCode)
            assertEquals("110101", beijing.districtCode)
            val gps = expected.copy(id = "d", adcode = null, source = "gps")
            val shanghai = service.upsertCheckin(gps, 31.2304, 121.4737)!!
            assertEquals("310000", shanghai.adcode)
            assertEquals("310000", shanghai.provinceCode)
            assertNull(shanghai.cityCode)
            assertNull(shanghai.districtCode)
            assertNull(service.upsertCheckin(gps, 35.6762, 139.6503))
            assertEquals(shanghai, repository.getCheckin("d"))
            for (bad in listOf("51010", "51010a", "５１０１０７", "5101070")) {
                assertFailsWith<IllegalArgumentException> { service.upsertCheckin(district.copy(adcode = bad)) }
            }
            assertEquals(setOf(city, province, beijing, shanghai), repository.observeAllCheckins().first().toSet())
            assertEquals(LocalFootprintStats(4, 3, 2, 1, 1, 1, 1), home.observeDashboard().first().footprintStats)
        } finally {
            driver.close()
        }
    }
}
