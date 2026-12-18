package com.desarrollodroide.adventurelog.feature.ui.map.maplibre

import com.desarrollodroide.adventurelog.core.model.MapStyles
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BasemapsTest {

    @Test
    fun `default and unknown codes resolve to keyless Amap standard tiles`() {
        val standard = assertIs<Basemap.Raster>(basemapFor("default", dark = false))
        assertEquals(4, standard.tiles.size)
        assertTrue(standard.tiles.all { "webrd0" in it && "autonavi.com" in it })
        assertEquals(standard, basemapFor(null, dark = true))
        assertEquals(standard, basemapFor("usgs-topo", dark = false))
    }

    @Test
    fun `satellite overlays Amap Chinese road labels on satellite imagery`() {
        val satellite = assertIs<Basemap.Raster>(basemapFor("satellite", dark = false))
        assertEquals(4, satellite.tiles.size)
        assertTrue(satellite.tiles.all { "style=8" in it })
        val underlay = assertNotNull(satellite.underlay)
        assertEquals(4, underlay.size)
        assertTrue(underlay.all { "style=6" in it })
    }

    @Test
    fun `openfreemap fallback follows light and dark theme`() {
        assertEquals(
            Basemap.StyleUrl("https://tiles.openfreemap.org/styles/liberty"),
            basemapFor("openfreemap-liberty", dark = false)
        )
        assertEquals(
            Basemap.StyleUrl("https://tiles.openfreemap.org/styles/dark"),
            basemapFor("openfreemap-liberty", dark = true)
        )
    }

    @Test
    fun `no basemap embeds any API key or overseas blocked tile source`() {
        MapStyles.options.forEach { option ->
            listOf(false, true).forEach { dark ->
                val basemap = basemapFor(option.code, dark)
                val urls = when (basemap) {
                    is Basemap.StyleUrl -> listOf(basemap.url)
                    is Basemap.Raster -> basemap.tiles + basemap.underlay.orEmpty()
                }
                urls.forEach { url ->
                    assertFalse("key=" in url.lowercase(), "${option.code} -> $url")
                    assertFalse("arcgisonline" in url, "${option.code} -> $url")
                    assertFalse("nationalmap.gov" in url, "${option.code} -> $url")
                    assertFalse("carto" in url, "${option.code} -> $url")
                }
            }
        }
    }

    @Test
    fun `a raster style is a valid MapLibre style document with background colour`() {
        MapStyles.options.forEach { option ->
            val basemap = basemapFor(option.code, dark = false) as? Basemap.Raster ?: return@forEach
            val style = Json.parseToJsonElement(basemap.toStyleJson()).jsonObject
            assertEquals("8", style.getValue("version").jsonPrimitive.content)
            val layers = style.getValue("layers").jsonArray
            val first = layers.first().jsonObject
            assertEquals("background", first.getValue("type").jsonPrimitive.content, option.code)
            val colour = first.getValue("paint").jsonObject.getValue("background-color").jsonPrimitive.content
            assertTrue(Regex("#[0-9A-F]{6}").matches(colour), "${option.code} -> $colour")
        }
    }
}
