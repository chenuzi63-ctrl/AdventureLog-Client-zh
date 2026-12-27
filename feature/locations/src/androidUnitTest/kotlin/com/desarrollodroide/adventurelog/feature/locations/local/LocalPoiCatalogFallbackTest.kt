package com.desarrollodroide.adventurelog.feature.locations.local

import com.desarrollodroide.adventurelog.core.data.local.ChinaRegionSeed
import com.desarrollodroide.adventurelog.core.data.local.ChinaScenicSpot
import com.desarrollodroide.adventurelog.core.data.local.ChinaStaticCatalogLoader
import com.desarrollodroide.adventurelog.core.data.local.GeocodingSource
import com.desarrollodroide.adventurelog.core.data.local.LocalPoiResult
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalPoiCatalogFallbackTest {

    private val sampleRegions = listOf(
        ChinaRegionSeed(
            adcode = "110000",
            name = "北京市",
            level = "province",
            parentAdcode = null,
            lon = 116.4074,
            lat = 39.9042,
        ),
        ChinaRegionSeed(
            adcode = "330000",
            name = "浙江省",
            level = "province",
            parentAdcode = null,
            lon = 120.1536,
            lat = 30.2875,
        ),
        ChinaRegionSeed(
            adcode = "330100",
            name = "杭州市",
            level = "city",
            parentAdcode = "330000",
            lon = 120.1551,
            lat = 30.2741,
        ),
        ChinaRegionSeed(
            adcode = "450000",
            name = "广西壮族自治区",
            level = "province",
            parentAdcode = null,
            lon = 108.3200,
            lat = 22.8240,
        ),
    )

    private val sampleScenicSpots = listOf(
        ChinaScenicSpot(
            code = "SC_5A_CN_1208",
            name = "圆明园遗址公园景区",
            level = "5A",
            provinceAdcode = "110000",
            cityAdcode = "110100",
            regionText = "北京市海淀区中关村北大街",
            lon = 116.324617,
            lat = 40.018514,
        ),
        ChinaScenicSpot(
            code = "SC_5A_CN_3301",
            name = "杭州市西湖风景名胜区",
            level = "5A",
            provinceAdcode = "330000",
            cityAdcode = "330100",
            regionText = "浙江省杭州市西湖区龙井路1号",
            lon = 120.1487,
            lat = 30.2429,
        ),
        ChinaScenicSpot(
            code = "SC_4A_CN_4503",
            name = "漓江景区",
            level = "5A",
            provinceAdcode = "450000",
            cityAdcode = null,
            regionText = "广西壮族自治区桂林市灵川县",
            lon = 110.3012,
            lat = 25.2741,
        ),
    )

    @Test
    fun localCatalogSearchMatchesScenicSpotsAndRegionsWithWgs84AndAdcode() {
        val westLakeHits = searchLocalStaticCatalog(
            query = "西湖",
            regions = sampleRegions,
            scenicSpots = sampleScenicSpots,
        )
        assertEquals(1, westLakeHits.size)
        val spot = westLakeHits.first()
        assertEquals("杭州市西湖风景名胜区", spot.name)
        assertEquals("浙江省杭州市西湖区龙井路1号", spot.address)
        assertEquals(30.2429, spot.latitude)
        assertEquals(120.1487, spot.longitude)
        assertEquals("330100", spot.adcode)
        assertEquals(LocalPoiCandidateSource.LOCAL, spot.source)
        assertEquals("本地", spot.source.badgeLabel)

        val draft = applyPoiSelection(
            draft = LocalPlaceEditorDraft(),
            name = spot.name,
            address = spot.address,
            latitude = spot.latitude,
            longitude = spot.longitude,
            adcode = spot.adcode,
        )
        assertEquals("杭州市西湖风景名胜区", draft.name)
        assertEquals("330100", draft.adcode)
        assertEquals("30.2429", draft.latitudeText)
        assertEquals("120.1487", draft.longitudeText)
    }

    @Test
    fun localCatalogSearchMatchesShortProvinceNameAndFallsBackToProvinceAdcode() {
        val guangxiHits = searchLocalStaticCatalog(
            query = "广西",
            regions = sampleRegions,
            scenicSpots = sampleScenicSpots,
        )
        assertTrue(guangxiHits.any { it.name == "广西壮族自治区" && it.adcode == "450000" })
        val lijiang = assertNotNull(guangxiHits.firstOrNull { it.name == "漓江景区" })
        assertEquals("450000", lijiang.adcode)

        val multiToken = searchLocalStaticCatalog(
            query = "浙江 西湖",
            regions = sampleRegions,
            scenicSpots = sampleScenicSpots,
        )
        assertEquals("杭州市西湖风景名胜区", multiToken.firstOrNull()?.name)
        assertTrue(searchLocalStaticCatalog("   ", sampleRegions, sampleScenicSpots).isEmpty())
    }

    @Test
    fun mergePoiCandidatesPrioritizesOnlineAndDeduplicatesOverlap() {
        val online = listOf(
            LocalPoiResult(
                id = "amap-1",
                name = "西湖风景名胜区",
                address = "浙江省杭州市西湖区",
                displayName = "西湖风景名胜区",
                latitude = 30.2430,
                longitude = 120.1488,
                adcode = "330106",
                source = GeocodingSource.AMAP,
            ).toCandidate(),
        )
        val local = listOf(
            LocalPoiCandidate(
                id = "local-dup",
                name = "杭州市西湖风景名胜区",
                address = "浙江省杭州市西湖区龙井路1号",
                displayName = "杭州市西湖风景名胜区",
                latitude = 30.2429,
                longitude = 120.1487,
                adcode = "330100",
                source = LocalPoiCandidateSource.LOCAL,
            ),
            LocalPoiCandidate(
                id = "local-city",
                name = "杭州市",
                address = "浙江省 · 杭州市",
                displayName = "浙江省 · 杭州市",
                latitude = 30.2741,
                longitude = 120.1551,
                adcode = "330100",
                source = LocalPoiCandidateSource.LOCAL,
            ),
        )

        val merged = mergePoiCandidates(online = online, local = local)
        assertEquals(2, merged.size)
        assertEquals(LocalPoiCandidateSource.AMAP, merged[0].source)
        assertEquals("西湖风景名胜区", merged[0].name)
        assertEquals(LocalPoiCandidateSource.LOCAL, merged[1].source)
        assertEquals("杭州市", merged[1].name)
    }

    @Test
    fun resolvePoiSearchOutcomeUsesClearOsmGuidanceAndLocalFallbackWhenKeyMissing() {
        val local = searchLocalStaticCatalog("圆明园", sampleRegions, sampleScenicSpots)
        val osmTimeout = resolvePoiSearchOutcome(
            onlineResult = Result.failure(IllegalStateException("timeout")),
            localCandidates = local,
            hasAmapKey = false,
        )
        assertEquals(OSM_TIMEOUT_LOCAL_FALLBACK_MESSAGE, osmTimeout.errorMessage)
        assertTrue(osmTimeout.showAmapKeyGuide)
        assertTrue(osmTimeout.usedLocalFallback)
        assertEquals(1, osmTimeout.results.size)
        assertEquals(LocalPoiCandidateSource.LOCAL, osmTimeout.results.first().source)

        val amapSuccess = resolvePoiSearchOutcome(
            onlineResult = Result.success(
                listOf(
                    LocalPoiResult(
                        id = "amap-ym",
                        name = "圆明园遗址公园景区",
                        address = "北京市海淀区清华西路28号",
                        displayName = "圆明园遗址公园景区",
                        latitude = 40.0185,
                        longitude = 116.3246,
                        adcode = "110108",
                        source = GeocodingSource.AMAP,
                    ),
                ),
            ),
            localCandidates = local,
            hasAmapKey = true,
        )
        assertNull(amapSuccess.errorMessage)
        assertFalse(amapSuccess.showAmapKeyGuide)
        assertEquals(1, amapSuccess.results.size)
        assertEquals(LocalPoiCandidateSource.AMAP, amapSuccess.results.first().source)
    }

    @Test
    fun chinaStaticCatalogLoaderFeedsLocalFallbackSearch() {
        val regionsJson = """
            {"regions":[{"adcode":"110000","name":"北京市","level":"province","parent_adcode":null,"lon":116.4074,"lat":39.9042}]}
        """.trimIndent()
        val scenicJson = """
            {"scenic_spots":[{"code":"SC_5A_1","name":"故宫博物院","level":"5A","province_adcode":"110000","city_adcode":"110101","region_text":"北京市东城区景山前街4号","lon":116.3970,"lat":39.9180}]}
        """.trimIndent()
        val loader = ChinaStaticCatalogLoader { name ->
            val payload = when (name) {
                "china_regions.json" -> regionsJson
                "scenic_spots.json" -> scenicJson
                else -> error("Unexpected asset $name")
            }
            ByteArrayInputStream(payload.toByteArray(Charsets.UTF_8))
        }

        val hits = searchLocalStaticCatalog(
            query = "故宫",
            regions = loader.regions,
            scenicSpots = loader.scenicSpots,
        )
        assertEquals(1, hits.size)
        assertEquals("故宫博物院", hits.first().name)
        assertEquals("110101", hits.first().adcode)
        assertEquals(LocalPoiCandidateSource.LOCAL, hits.first().source)
    }
}
