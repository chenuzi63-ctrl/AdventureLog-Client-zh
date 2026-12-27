package com.desarrollodroide.adventurelog.feature.map.ui.screen

import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint

internal enum class VisitFilter(val label: String, val visited: Boolean?) {
    All("全部", null), Visited("已到访", true), Planned("未到访", false)
}

internal data class LocalPin(
    val id: String,
    val name: String,
    val point: GeoPoint,
    val visited: Boolean,
    val address: String?,
    val category: String?,
    val rating: Double?,
)

internal fun localPoint(lat: Double?, lon: Double?): GeoPoint? =
    if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
        GeoPoint(lat, lon)
    } else null

internal class LocalMapContent(pins: List<LocalPin>, filter: VisitFilter) {
    val visible = pins.filter { filter.visited == null || it.visited == filter.visited }
    val bounds = GeoBounds.of(visible.map { it.point })
}
