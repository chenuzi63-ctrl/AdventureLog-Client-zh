package com.desarrollodroide.adventurelog.feature.ui.map.maplibre

import com.desarrollodroide.adventurelog.core.common.coord.ChinaCoordTransform
import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint
import org.maplibre.spatialk.geojson.Position

/**
 * 判断指定底图编码是否采用 GCJ-02 坐标系（高德标准图 / 高德卫星图）。
 *
 * 与 [basemapFor] 保持单一真源：
 * - `default` / `satellite`（及未知编码兜底的高德标准图）→ GCJ-02（`true`）
 * - `openfreemap-liberty` / `openfreemap` → WGS-84（`false`）
 */
internal fun usesGcj02(basemapCode: String?): Boolean = when (basemapFor(basemapCode, dark = false)) {
    is Basemap.Raster -> true
    is Basemap.StyleUrl -> false
}

/**
 * 将业务层 WGS-84 坐标转换至当前底图渲染坐标系。
 * 高德底图执行 `wgs84ToGcj02`；OpenFreeMap 兜底底图原样透传。
 */
internal fun GeoPoint.toMapCoord(useGcj02: Boolean): GeoPoint {
    if (!useGcj02) return this
    val (gcjLng, gcjLat) = ChinaCoordTransform.wgs84ToGcj02(longitude, latitude)
    return GeoPoint(latitude = gcjLat, longitude = gcjLng)
}

/**
 * 将底图交互/相机产生的坐标转换回业务层 WGS-84 坐标。
 * 高德底图执行 `gcj02ToWgs84`；OpenFreeMap 兜底底图原样透传。
 */
internal fun GeoPoint.toDomainWgs84(useGcj02: Boolean): GeoPoint {
    if (!useGcj02) return this
    val (wgsLng, wgsLat) = ChinaCoordTransform.gcj02ToWgs84(longitude, latitude)
    return GeoPoint(latitude = wgsLat, longitude = wgsLng)
}

/**
 * 将业务层 WGS-84 路径/折线点集转换为当前底图渲染坐标。
 */
internal fun List<GeoPoint>.toMapCoords(useGcj02: Boolean): List<GeoPoint> =
    if (!useGcj02) this else map { it.toMapCoord(true) }

/**
 * 将业务层 WGS-84 矩形边界转换为当前底图渲染边界。
 */
internal fun GeoBounds.toMapBounds(useGcj02: Boolean): GeoBounds {
    if (!useGcj02) return this
    val sw = GeoPoint(south, west).toMapCoord(true)
    val ne = GeoPoint(north, east).toMapCoord(true)
    return GeoBounds(south = sw.latitude, west = sw.longitude, north = ne.latitude, east = ne.longitude)
}

/**
 * 将底图可见区域边界转换回业务层 WGS-84 边界。
 */
internal fun GeoBounds.toDomainWgs84(useGcj02: Boolean): GeoBounds {
    if (!useGcj02) return this
    val sw = GeoPoint(south, west).toDomainWgs84(true)
    val ne = GeoPoint(north, east).toDomainWgs84(true)
    return GeoBounds(south = sw.latitude, west = sw.longitude, north = ne.latitude, east = ne.longitude)
}

/**
 * 在两套底图之间动态切换时，将当前渲染坐标系下的点先还原为 WGS-84，再投影到目标底图坐标系，
 * 避免切换底图时发生二次纠偏叠加漂移。
 */
internal fun reprojectBetweenBasemaps(
    point: GeoPoint,
    fromGcj02: Boolean,
    toGcj02: Boolean,
): GeoPoint {
    if (fromGcj02 == toGcj02) return point
    return point.toDomainWgs84(fromGcj02).toMapCoord(toGcj02)
}

/**
 * 将 GeoJSON Position（`longitude, latitude`）转换为当前底图渲染坐标系。
 */
internal fun Position.toMapPosition(useGcj02: Boolean): Position {
    if (!useGcj02) return this
    val (gcjLng, gcjLat) = ChinaCoordTransform.wgs84ToGcj02(longitude, latitude)
    return Position(longitude = gcjLng, latitude = gcjLat)
}
