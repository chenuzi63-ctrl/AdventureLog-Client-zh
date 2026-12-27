package com.desarrollodroide.adventurelog.feature.home.ui.screen

import com.desarrollodroide.adventurelog.core.data.local.LocalHomeDashboardSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transform

enum class LocalStorageState { Opening, Ready, Unavailable }

fun Flow<Int>.storageStates(open: suspend () -> Unit): Flow<LocalStorageState> = transform {
    emit(LocalStorageState.Opening)
    val result = try {
        open()
        LocalStorageState.Ready
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        LocalStorageState.Unavailable
    }
    emit(result)
}

internal sealed interface DashboardState {
    data object Loading : DashboardState
    data object Failed : DashboardState
    data class Content(
        val locations: Long,
        val visited: Long,
        val trips: Long,
        val provinces: Long,
        val cities: Long,
        val recent: List<String>,
    ) : DashboardState
}

internal fun Flow<LocalHomeDashboardSnapshot>.dashboardStates(): Flow<DashboardState> =
    map<LocalHomeDashboardSnapshot, DashboardState> {
        DashboardState.Content(
            it.totalLocations, it.visitedLocations, it.totalCollections,
            it.footprintStats.provincesCount, it.footprintStats.citiesCount,
            it.recentCollections.map { trip -> trip.name },
        )
    }.catch { emit(DashboardState.Failed) }
