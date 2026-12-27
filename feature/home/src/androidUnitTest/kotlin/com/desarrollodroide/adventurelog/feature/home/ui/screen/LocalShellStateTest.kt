package com.desarrollodroide.adventurelog.feature.home.ui.screen

import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalFootprintStats
import com.desarrollodroide.adventurelog.core.data.local.LocalHomeDashboardSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LocalShellStateTest {
    @Test
    fun retryOpensAgainAfterFailure() = runTest {
        var calls = 0
        val states = flowOf(0, 1).storageStates {
            if (++calls == 1) error("unavailable")
        }.toList()
        assertEquals(
            listOf(
                LocalStorageState.Opening, LocalStorageState.Unavailable,
                LocalStorageState.Opening, LocalStorageState.Ready,
            ),
            states,
        )
    }

    @Test
    fun cancellationIsNotAStorageError() = runTest {
        assertFailsWith<CancellationException> {
            flowOf(0).storageStates { throw CancellationException() }.toList()
        }
    }

    @Test
    fun dashboardKeepsRecentOrderAndDistinctCountsAcrossUpdates() = runTest {
        val snapshot = LocalHomeDashboardSnapshot(
            12, 8, 5, 4, 1,
            listOf(
                LocalCollectionRecord("b", "杭州", createdAt = 2, updatedAt = 2),
                LocalCollectionRecord("a", "苏州", createdAt = 1, updatedAt = 1),
            ),
            LocalFootprintStats(20, 2, 3, 6, 7, 0, 0),
        )
        val states = flowOf(snapshot, snapshot.copy(totalCollections = 0, recentCollections = emptyList()))
            .dashboardStates().toList()
        assertEquals(DashboardState.Content(12, 8, 5, 2, 3, listOf("杭州", "苏州")), states.first())
        assertEquals(DashboardState.Content(12, 8, 0, 2, 3, emptyList()), states.last())
    }

    @Test
    fun failedQueryDoesNotLookLikeAnEmptyDashboard() = runTest {
        val states = flow<LocalHomeDashboardSnapshot> { error("read") }.dashboardStates().toList()
        assertEquals(DashboardState.Failed, states.single())
    }
}
