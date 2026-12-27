package com.desarrollodroide.adventurelog.core.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.Collections
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class LocalFootprintStats(
    val totalCheckins: Long,
    val provincesCount: Long,
    val citiesCount: Long,
    val districtsCount: Long,
    val scenicSpotsCount: Long,
    val railLinesCount: Long,
    val highwaysCount: Long,
)

data class LocalHomeDashboardSnapshot(
    val totalLocations: Long,
    val visitedLocations: Long,
    val totalCollections: Long,
    val activeCollections: Long,
    val archivedCollections: Long,
    val recentCollections: List<LocalCollectionRecord>,
    val footprintStats: LocalFootprintStats,
)

class LocalHomeDashboardRepository(
    private val database: AdventureLogLocalDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries get() = database.homeDashboardQueries

    suspend fun getDashboard(recentLimit: Long = DEFAULT_RECENT_LIMIT): LocalHomeDashboardSnapshot =
        withContext(ioDispatcher) {
            val safeLimit = recentLimit.coerceAtLeast(0L)
            database.transactionWithResult {
                val counts = queries.selectDashboardCounts().executeAsOne()
                val recent = queries.listRecentCollections(safeLimit)
                    .executeAsList()
                    .map(Collections::toRecord)
                LocalHomeDashboardSnapshot(
                    totalLocations = counts.total_locations,
                    visitedLocations = counts.visited_locations,
                    totalCollections = counts.total_collections,
                    activeCollections = counts.active_collections,
                    archivedCollections = counts.archived_collections,
                    recentCollections = recent,
                    footprintStats = LocalFootprintStats(
                        totalCheckins = counts.total_checkins,
                        provincesCount = counts.distinct_provinces,
                        citiesCount = counts.distinct_cities,
                        districtsCount = counts.distinct_districts,
                        scenicSpotsCount = counts.distinct_scenic_spots,
                        railLinesCount = counts.distinct_rail_lines,
                        highwaysCount = counts.distinct_highways,
                    ),
                )
            }
        }

    fun observeDashboard(recentLimit: Long = DEFAULT_RECENT_LIMIT): Flow<LocalHomeDashboardSnapshot> {
        val safeLimit = recentLimit.coerceAtLeast(0L)
        val countsFlow = queries.selectDashboardCounts().asFlow().mapToOne(ioDispatcher)
        val recentFlow = queries.listRecentCollections(safeLimit)
            .asFlow()
            .map { query -> withContext(ioDispatcher) { query.executeAsList().map(Collections::toRecord) } }
        return combine(countsFlow, recentFlow) { counts, recent ->
            LocalHomeDashboardSnapshot(
                totalLocations = counts.total_locations,
                visitedLocations = counts.visited_locations,
                totalCollections = counts.total_collections,
                activeCollections = counts.active_collections,
                archivedCollections = counts.archived_collections,
                recentCollections = recent,
                footprintStats = LocalFootprintStats(
                    totalCheckins = counts.total_checkins,
                    provincesCount = counts.distinct_provinces,
                    citiesCount = counts.distinct_cities,
                    districtsCount = counts.distinct_districts,
                    scenicSpotsCount = counts.distinct_scenic_spots,
                    railLinesCount = counts.distinct_rail_lines,
                    highwaysCount = counts.distinct_highways,
                ),
            )
        }
    }

    companion object {
        const val DEFAULT_RECENT_LIMIT: Long = 5L
    }
}
