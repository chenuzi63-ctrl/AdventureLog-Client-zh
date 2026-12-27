package com.desarrollodroide.adventurelog.core.data.local

import android.content.res.AssetManager
import java.io.InputStream
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class ChinaRegionSeed(
    val adcode: String,
    val name: String,
    val level: String,
    @SerialName("parent_adcode") val parentAdcode: String?,
    val lon: Double,
    val lat: Double,
)

@Serializable
data class ChinaScenicSpot(
    val code: String,
    val name: String,
    val level: String,
    @SerialName("province_adcode") val provinceAdcode: String,
    @SerialName("city_adcode") val cityAdcode: String?,
    @SerialName("region_text") val regionText: String,
    val lon: Double,
    val lat: Double,
)

@Serializable
data class ChinaRailLine(
    val code: String,
    val name: String,
    @SerialName("start_city") val startCity: String,
    @SerialName("end_city") val endCity: String,
)

@Serializable
data class ChinaNationalRoad(
    val code: String,
    val name: String,
    @SerialName("region_hint") val regionHint: String,
)

@Serializable
data class ChinaTransportCatalog(
    @SerialName("rail_lines") val railLines: List<ChinaRailLine>,
    @SerialName("national_roads") val nationalRoads: List<ChinaNationalRoad>,
)

/** Opens each requested asset once, closes its stream and caches the decoded data. */
class ChinaStaticCatalogLoader(private val open: (String) -> InputStream) {
    constructor(assets: AssetManager) : this({ name -> assets.open("china_static/$name") })

    private val json = Json { ignoreUnknownKeys = true }

    val provinces by lazy { open("china_regions.geojson").use(::parseProvinces) }
    val metadata by lazy { read<JsonObject>("china_regions.geojson.meta.json") }
    val regions by lazy { read<RegionFile>("china_regions.json").regions }
    val scenicSpots by lazy { read<ScenicFile>("scenic_spots.json").spots }
    val transport by lazy { read<ChinaTransportCatalog>("transport_catalog.json") }

    private inline fun <reified T> read(name: String): T =
        open(name).bufferedReader(Charsets.UTF_8).use { json.decodeFromString<T>(it.readText()) }

    @Serializable
    private data class RegionFile(val regions: List<ChinaRegionSeed>)

    @Serializable
    private data class ScenicFile(@SerialName("scenic_spots") val spots: List<ChinaScenicSpot>)

    companion object {
        /** GeoJSON coordinates are longitude first. The caller owns the stream. */
        fun parseProvinces(input: InputStream): List<ProvincePolygon> {
            val root = Json.parseToJsonElement(input.bufferedReader(Charsets.UTF_8).readText()).jsonObject
            require(root.getValue("type").jsonPrimitive.content == "FeatureCollection")
            return root.getValue("features").jsonArray.flatMap { feature ->
                val fields = feature.jsonObject.getValue("properties").jsonObject
                val province = ProvinceMatch(
                    fields.getValue("adcode").jsonPrimitive.content,
                    fields.getValue("name").jsonPrimitive.content,
                )
                val geometry = feature.jsonObject.getValue("geometry").jsonObject
                val coordinates = geometry.getValue("coordinates").jsonArray
                when (val type = geometry.getValue("type").jsonPrimitive.content) {
                    "Polygon" -> listOf(polygon(province, coordinates))
                    "MultiPolygon" -> coordinates.map { polygon(province, it.jsonArray) }
                    else -> error("Unsupported province geometry $type")
                }
            }
        }

        private fun polygon(province: ProvinceMatch, coordinates: JsonArray): ProvincePolygon {
            val rings = coordinates.map { ring ->
                val points = ring.jsonArray.map { point ->
                    val pair = point.jsonArray
                    Wgs84Point(pair[0].jsonPrimitive.double, pair[1].jsonPrimitive.double)
                }
                require(points.size >= 4 && points.first() == points.last()) { "Invalid GeoJSON ring" }
                points
            }
            return ProvincePolygon(province, rings.first(), rings.drop(1))
        }
    }
}
