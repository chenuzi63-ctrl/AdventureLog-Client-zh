package com.desarrollodroide.adventurelog.feature.ui.map.maplibre

import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** MapLibre 底图描述（矢量样式 URL 或栅格瓦片图层）。 */
sealed interface Basemap {
    /** 矢量样式地址（如 OpenFreeMap）。 */
    data class StyleUrl(val url: String) : Basemap

    /** 栅格瓦片图层，可选叠加在 [underlay] 底图之上。 */
    data class Raster(
        val tiles: List<String>,
        val attribution: String,
        val background: String,
        val maxZoom: Int = 18,
        val underlay: List<String>? = null,
    ) : Basemap
}

/**
 * 国内化精简后的 3 档底图解析：
 * - `default`（及未识别的旧海外编码）：高德标准图（默认，免 Key 公开瓦片）
 * - `satellite`：高德卫星图（影像底图叠加中文路网注记，免 Key 公开瓦片）
 * - `openfreemap-liberty`：OpenFreeMap 矢量图（降级兜底，自动跟随深浅色主题）
 */
fun basemapFor(code: String?, dark: Boolean): Basemap = when (code) {
    "satellite", "satellite-labels", "amap-satellite" -> AmapSatellite
    "openfreemap-liberty", "openfreemap" -> if (dark) OpenFreeMap.Dark else OpenFreeMap.Liberty
    else -> AmapStandard
}

/** 将栅格底图序列化为 MapLibre Style JSON 文档（背景层与底层影像优先绘制）。 */
fun Basemap.Raster.toStyleJson(): String = buildJsonObject {
    put("version", 8)
    putJsonObject("sources") {
        putJsonObject(RasterSource) {
            put("type", "raster")
            putJsonArray("tiles") { tiles.forEach { add(it) } }
            put("tileSize", 256)
            put("maxzoom", maxZoom)
            put("attribution", attribution)
        }
        underlay?.let { base ->
            putJsonObject(BaseSource) {
                put("type", "raster")
                putJsonArray("tiles") { base.forEach { add(it) } }
                put("tileSize", 256)
                put("maxzoom", maxZoom)
            }
        }
    }
    putJsonArray("layers") {
        addJsonObject {
            put("id", "background")
            put("type", "background")
            putJsonObject("paint") { put("background-color", background) }
        }
        if (underlay != null) addJsonObject {
            put("id", "base-layer")
            put("type", "raster")
            put("source", BaseSource)
        }
        addJsonObject {
            put("id", "raster-layer")
            put("type", "raster")
            put("source", RasterSource)
        }
    }
}.toString()

private const val RasterSource = "raster-tiles"
private const val BaseSource = "base-tiles"

private val AmapStandard = Basemap.Raster(
    tiles = (1..4).map {
        "https://webrd0$it.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}"
    },
    attribution = "© 高德地图",
    background = "#F5F3EF",
    maxZoom = 18,
)

private val AmapSatellite = Basemap.Raster(
    tiles = (1..4).map {
        "https://webst0$it.is.autonavi.com/appmaptile?lang=zh_cn&style=8&x={x}&y={y}&z={z}"
    },
    underlay = (1..4).map {
        "https://webst0$it.is.autonavi.com/appmaptile?style=6&x={x}&y={y}&z={z}"
    },
    attribution = "© 高德地图",
    background = "#0F2942",
    maxZoom = 18,
)

private object OpenFreeMap {
    val Liberty = Basemap.StyleUrl("https://tiles.openfreemap.org/styles/liberty")
    val Dark = Basemap.StyleUrl("https://tiles.openfreemap.org/styles/dark")
}
