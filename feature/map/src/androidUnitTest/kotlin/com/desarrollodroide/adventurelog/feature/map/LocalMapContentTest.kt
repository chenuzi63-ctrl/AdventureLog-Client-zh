package com.desarrollodroide.adventurelog.feature.map.ui.screen

import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LocalMapContentTest {
    private val west = LocalPin("a", "A", GeoPoint(42.0, -3.0), true, null, null, null)
    private val east = LocalPin("b", "B", GeoPoint(-7.0, 110.0), false, null, null, null)
    private val pins = listOf(west, east)

    @Test fun allIncludesBothHemispheres() {
        val result = LocalMapContent(pins, VisitFilter.All)
        assertEquals(pins, result.visible)
        assertEquals(GeoBounds(-7.0, -3.0, 42.0, 110.0), result.bounds)
    }

    @Test fun visitFilterAlsoChangesCameraBounds() {
        val result = LocalMapContent(pins, VisitFilter.Visited)
        assertEquals(listOf(west), result.visible)
        assertEquals(GeoBounds(42.0, -3.0, 42.0, -3.0), result.bounds)
        assertEquals(listOf(east), LocalMapContent(pins, VisitFilter.Planned).visible)
    }

    @Test fun noMatchingPinsHaveNoBounds() {
        assertNull(LocalMapContent(listOf(west), VisitFilter.Planned).bounds)
        assertNull(LocalMapContent(emptyList(), VisitFilter.All).bounds)
    }

    @Test fun invalidCoordinatesAreExcluded() {
        assertNull(localPoint(null, 1.0))
        assertNull(localPoint(1.0, null))
        assertNull(localPoint(Double.NaN, 1.0))
        assertNull(localPoint(1.0, Double.POSITIVE_INFINITY))
        assertNull(localPoint(-90.1, 1.0))
        assertNull(localPoint(1.0, 180.1))
    }

    @Test fun zeroAndEdgesAreValid() {
        assertEquals(GeoPoint(0.0, 0.0), localPoint(0.0, 0.0))
        assertEquals(GeoPoint(90.0, -180.0), localPoint(90.0, -180.0))
    }
}
