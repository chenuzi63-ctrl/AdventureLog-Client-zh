package com.desarrollodroide.adventurelog.feature.map.ui.screen

import com.desarrollodroide.adventurelog.feature.ui.map.GeoBounds
import com.desarrollodroide.adventurelog.feature.ui.map.GeoPoint
import com.desarrollodroide.adventurelog.feature.ui.map.maplibre.MapPinIconState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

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

internal sealed interface LocalMapLoadState {
    data object Loading : LocalMapLoadState
    data class Ready(val pins: List<LocalPin>) : LocalMapLoadState
    data object Failed : LocalMapLoadState
}

internal fun safeLocalMapLoadStates(source: () -> Flow<List<LocalPin>>): Flow<LocalMapLoadState> =
    flow { emitAll(source()) }
        .map<List<LocalPin>, LocalMapLoadState> { LocalMapLoadState.Ready(it) }
        .catch { cause ->
            if (cause is CancellationException) throw cause
            emit(LocalMapLoadState.Failed)
        }

internal fun localPinIconState(visited: Boolean, selected: Boolean): MapPinIconState = when {
    selected -> MapPinIconState.Selected
    visited -> MapPinIconState.Visited
    else -> MapPinIconState.Unvisited
}

internal fun localPoint(lat: Double?, lon: Double?): GeoPoint? =
    if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
        GeoPoint(lat, lon)
    } else null

internal class LocalMapContent(pins: List<LocalPin>, filter: VisitFilter) {
    val visible = pins.filter { filter.visited == null || it.visited == filter.visited }
    val bounds = GeoBounds.of(visible.map { it.point })
}
