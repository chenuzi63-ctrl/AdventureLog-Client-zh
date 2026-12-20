package com.desarrollodroide.adventurelog.feature.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MapMessagesTest {

    @Test
    fun generalCategoryMapsToChineseDefaultName() {
        assertEquals("通用", localizedCategoryDisplayName("General"))
        assertEquals("通用", localizedCategoryDisplayName("general"))
        assertEquals("通用", localizedCategoryDisplayName("  GENERAL  "))
        assertEquals("景区", localizedCategoryDisplayName("景区"))
        assertEquals("Museum", localizedCategoryDisplayName("Museum"))
    }

    @Test
    fun residualEnglishMessagesAreLocalizedToSimplifiedChinese() {
        assertEquals(
            "加载地点数据失败，请检查网络连接后重试。",
            localizeMapMessage("Failed to load places"),
        )
        assertEquals("已访城市", localizeMapMessage("Visited city"))
        assertEquals("已访地区", localizeMapMessage("Visited region"))
        assertEquals(
            "无法连接服务器，请检查网络连接。",
            localizeMapMessage("Can't reach the server. Check your connection."),
        )
        assertEquals(
            "当前处于离线状态，请检查网络。",
            localizeMapMessage("offline"),
        )
        assertEquals(
            "登录状态已过期，请重新登录。",
            localizeMapMessage("Session expired, please log in again"),
        )
        assertEquals("自定义中文提示", localizeMapMessage("自定义中文提示"))
        assertEquals("", localizeMapMessage(null))
        assertEquals("", localizeMapMessage("   "))
    }

    @Test
    fun estimateZoomFromBoundsScalesAndClampsSafely() {
        val countryZoom = estimateZoomFromBounds(south = 18.0, west = 73.0, north = 53.5, east = 135.0)
        val cityZoom = estimateZoomFromBounds(south = 39.7, west = 116.1, north = 40.1, east = 116.7)
        val streetZoom = estimateZoomFromBounds(south = 39.916, west = 116.396, north = 39.917, east = 116.397)
        val worldZoom = estimateZoomFromBounds(south = -85.0, west = -180.0, north = 85.0, east = 180.0)
        val antimeridianZoom = estimateZoomFromBounds(south = -10.0, west = 170.0, north = 10.0, east = -170.0)

        assertTrue(countryZoom in 2f..6f, "Expected country zoom in 2..6, got $countryZoom")
        assertTrue(cityZoom > countryZoom, "City zoom ($cityZoom) should exceed country zoom ($countryZoom)")
        assertTrue(streetZoom > cityZoom && streetZoom <= 18f, "Street zoom ($streetZoom) should be clamped <= 18")
        assertTrue(worldZoom >= 2f, "World zoom ($worldZoom) should clamp >= 2")
        assertTrue(antimeridianZoom in 3f..6f, "Antimeridian span (~20 deg) should yield zoom ~4-5, got $antimeridianZoom")
    }
}
