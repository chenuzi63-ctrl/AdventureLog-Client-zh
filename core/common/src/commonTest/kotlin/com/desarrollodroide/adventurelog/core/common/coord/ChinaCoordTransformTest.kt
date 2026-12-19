package com.desarrollodroide.adventurelog.core.common.coord

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChinaCoordTransformTest {

    @Test
    fun mainlandCitiesShiftAndRoundTripWithinOneMeter() {
        val cities = listOf(
            Triple("北京（故宫）", 116.397155, 39.916345),
            Triple("昆明", 102.712251, 25.040609),
            Triple("玉溪", 102.548910, 24.351230),
        )

        for ((name, wgsLng, wgsLat) in cities) {
            assertFalse(
                ChinaCoordTransform.outOfChina(wgsLng, wgsLat),
                "$name should be recognized as inside China",
            )

            val (gcjLng, gcjLat) = ChinaCoordTransform.wgs84ToGcj02(wgsLng, wgsLat)
            val shiftMeters = haversineMeters(wgsLng, wgsLat, gcjLng, gcjLat)
            assertTrue(
                shiftMeters in 50.0..1000.0,
                "$name expected a realistic GCJ-02 offset, got ${shiftMeters}m",
            )

            val (roundTripLng, roundTripLat) = ChinaCoordTransform.gcj02ToWgs84(gcjLng, gcjLat)
            val errorMeters = haversineMeters(wgsLng, wgsLat, roundTripLng, roundTripLat)
            assertTrue(
                errorMeters < 1.0,
                "$name round-trip error must be < 1m, got ${errorMeters}m",
            )
        }
    }

    @Test
    fun overseasCitiesPassThroughUnchanged() {
        val overseas = listOf(
            Triple("伦敦", -0.127758, 51.507351),
            Triple("纽约", -74.006000, 40.712800),
            Triple("东京", 139.691700, 35.689500),
        )

        for ((name, lng, lat) in overseas) {
            assertTrue(
                ChinaCoordTransform.outOfChina(lng, lat),
                "$name should be recognized as outside China",
            )
            assertEquals(lng to lat, ChinaCoordTransform.wgs84ToGcj02(lng, lat), "$name WGS84->GCJ02 must pass through")
            assertEquals(lng to lat, ChinaCoordTransform.gcj02ToWgs84(lng, lat), "$name GCJ02->WGS84 must pass through")
        }
    }

    @Test
    fun nonFiniteCoordinatesDoNotCrash() {
        assertTrue(ChinaCoordTransform.outOfChina(Double.NaN, 39.9))
        val (lng, lat) = ChinaCoordTransform.wgs84ToGcj02(Double.NaN, 39.9)
        assertTrue(lng.isNaN())
        assertEquals(39.9, lat)
    }

    private fun haversineMeters(lng1: Double, lat1: Double, lng2: Double, lat2: Double): Double {
        val earthRadiusMeters = 6_371_000.0
        val phi1 = lat1 * PI / 180.0
        val phi2 = lat2 * PI / 180.0
        val dPhi = (lat2 - lat1) * PI / 180.0
        val dLambda = (lng2 - lng1) * PI / 180.0
        val a = sin(dPhi / 2.0) * sin(dPhi / 2.0) +
            cos(phi1) * cos(phi2) * sin(dLambda / 2.0) * sin(dLambda / 2.0)
        return 2.0 * earthRadiusMeters * asin(sqrt(a))
    }
}
