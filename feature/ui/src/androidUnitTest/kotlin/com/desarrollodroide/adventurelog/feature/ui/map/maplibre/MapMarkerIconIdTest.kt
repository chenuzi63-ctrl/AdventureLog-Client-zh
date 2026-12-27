package com.desarrollodroide.adventurelog.feature.ui.map.maplibre

import kotlin.test.Test
import kotlin.test.assertEquals

class MapMarkerIconIdTest {

    @Test
    fun fixedPinIconStatesReuseFiniteIdsAcrossPlaces() {
        val theme = "ff112233ffffffff"
        val visitedA = resolveMarkerIconId(true, MapPinIconState.Visited, theme)
        val visitedB = resolveMarkerIconId(true, MapPinIconState.Visited, theme)
        val unvisited = resolveMarkerIconId(true, MapPinIconState.Unvisited, theme)
        val selectedA = resolveMarkerIconId(true, MapPinIconState.Selected, theme)
        val selectedB = resolveMarkerIconId(true, MapPinIconState.Selected, theme)

        assertEquals(visitedA, visitedB)
        assertEquals(selectedA, selectedB)
        assertEquals(
            setOf(
                "pin:state:visited:$theme",
                "pin:state:unvisited:$theme",
                "pin:state:selected:$theme",
            ),
            setOf(visitedA, unvisited, selectedA),
        )
        assertEquals("pin:standard:$theme", resolveMarkerIconId(false, MapPinIconState.Selected, theme))
    }
}
