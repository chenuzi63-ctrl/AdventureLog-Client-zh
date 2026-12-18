package com.desarrollodroide.adventurelog.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MapStylesTest {

    @Test
    fun `only the three domestic and fallback basemaps are offered`() {
        assertEquals(
            listOf("default", "satellite", "openfreemap-liberty"),
            MapStyles.options.map { it.code }
        )
        assertEquals("高德标准图", MapStyles.labelFor("default"))
        assertEquals("高德卫星图", MapStyles.labelFor("satellite"))
        assertEquals("OpenFreeMap", MapStyles.labelFor("openfreemap-liberty"))
    }

    @Test
    fun `an unknown or missing style falls back to default label`() {
        assertEquals("高德标准图", MapStyles.labelFor(null))
        assertEquals("高德标准图", MapStyles.labelFor("usgs-topo"))
    }

    @Test
    fun `groups are contiguous so the menu headings are not repeated`() {
        val groupsInOrder = MapStyles.options.map { it.group }
        val firstAppearances = groupsInOrder.distinct()
        var index = 0
        firstAppearances.forEach { group ->
            while (index < groupsInOrder.size && groupsInOrder[index] == group) index++
        }
        assertTrue(index == groupsInOrder.size, "groups are interleaved")
    }
}
