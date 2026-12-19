package com.desarrollodroide.adventurelog.feature.ui.map.maplibre

import com.desarrollodroide.adventurelog.core.common.coord.ChinaCoordTransform
import com.desarrollodroide.adventurelog.core.model.MapStyles
import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint
import org.maplibre.spatialk.geojson.Position
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapCoordBoundaryTest {

    private val beijingWgs = GeoPoint(latitude = 39.916345, longitude = 116.397155)
    private val yuxiWgs = GeoPoint(latitude = 24.351230, longitude = 102.548910)
    private val madridWgs = GeoPoint(latitude = 40.416775, longitude = -3.703790)

    @Test
    fun `usesGcj02 matches amap raster basemaps and skips openfreemap`() {
        assertTrue(usesGcj02(MapStyles.DEFAULT))
        assertTrue(usesGcj02(MapStyles.SATELLITE))
        assertTrue(usesGcj02(null))
        assertTrue(usesGcj02("unknown-legacy-style"))
        assertFalse(usesGcj02(MapStyles.OPENFREEMAP))
        assertFalse(usesGcj02("openfreemap"))
    }

    @Test
    fun `amap basemap transforms domestic points and preserves overseas points`() {
        val (expectedLng, expectedLat) = ChinaCoordTransform.wgs84ToGcj02(
            beijingWgs.longitude,
            beijingWgs.latitude,
        )
        val rendered = beijingWgs.toMapCoord(useGcj02 = true)
        assertEquals(expectedLat, rendered.latitude, 1e-9)
        assertEquals(expectedLng, rendered.longitude, 1e-9)
        assertTrue(abs(rendered.latitude - beijingWgs.latitude) > 0.0005)
        assertTrue(abs(rendered.longitude - beijingWgs.longitude) > 0.0005)

        val restored = rendered.toDomainWgs84(useGcj02 = true)
        assertEquals(beijingWgs.latitude, restored.latitude, 1e-5)
        assertEquals(beijingWgs.longitude, restored.longitude, 1e-5)

        // Overseas coordinates pass through untouched.
        assertEquals(madridWgs, madridWgs.toMapCoord(useGcj02 = true))
        assertEquals(madridWgs, madridWgs.toDomainWgs84(useGcj02 = true))
    }

    @Test
    fun `openfreemap basemap leaves coordinates strictly WGS84`() {
        assertEquals(beijingWgs, beijingWgs.toMapCoord(useGcj02 = false))
        assertEquals(beijingWgs, beijingWgs.toDomainWgs84(useGcj02 = false))
        val line = listOf(beijingWgs, yuxiWgs)
        assertEquals(line, line.toMapCoords(useGcj02 = false))
    }

    @Test
    fun `switching repeatedly between amap and openfreemap causes zero cumulative drift`() {
        val amapStart = beijingWgs.toMapCoord(useGcj02 = usesGcj02(MapStyles.DEFAULT))
        val toOpenFreeMap = reprojectBetweenBasemaps(
            point = amapStart,
            fromGcj02 = usesGcj02(MapStyles.DEFAULT),
            toGcj02 = usesGcj02(MapStyles.OPENFREEMAP),
        )
        assertEquals(beijingWgs.latitude, toOpenFreeMap.latitude, 1e-5)
        assertEquals(beijingWgs.longitude, toOpenFreeMap.longitude, 1e-5)

        // Amap standard -> Amap satellite stays identical (no second GCJ-02 offset applied).
        val toSatellite = reprojectBetweenBasemaps(
            point = amapStart,
            fromGcj02 = usesGcj02(MapStyles.DEFAULT),
            toGcj02 = usesGcj02(MapStyles.SATELLITE),
        )
        assertEquals(amapStart, toSatellite)

        // Satellite -> OpenFreeMap -> Default round-trip stays within sub-metre precision.
        val backToOsm = reprojectBetweenBasemaps(toSatellite, fromGcj02 = true, toGcj02 = false)
        val backToDefault = reprojectBetweenBasemaps(backToOsm, fromGcj02 = false, toGcj02 = true)
        assertEquals(amapStart.latitude, backToDefault.latitude, 1e-5)
        assertEquals(amapStart.longitude, backToDefault.longitude, 1e-5)
    }

    @Test
    fun `bounds and geojson positions transform symmetrically`() {
        val bounds = GeoBounds(
            south = yuxiWgs.latitude,
            west = yuxiWgs.longitude,
            north = beijingWgs.latitude,
            east = beijingWgs.longitude,
        )
        val mapBounds = bounds.toMapBounds(useGcj02 = true)
        val restored = mapBounds.toDomainWgs84(useGcj02 = true)
        assertEquals(bounds.south, restored.south, 1e-5)
        assertEquals(bounds.west, restored.west, 1e-5)
        assertEquals(bounds.north, restored.north, 1e-5)
        assertEquals(bounds.east, restored.east, 1e-5)

        val pos = Position(longitude = beijingWgs.longitude, latitude = beijingWgs.latitude)
        val gcjPos = pos.toMapPosition(useGcj02 = true)
        assertTrue(abs(gcjPos.longitude - pos.longitude) > 0.0005)
        assertEquals(pos, pos.toMapPosition(useGcj02 = false))
    }
}
