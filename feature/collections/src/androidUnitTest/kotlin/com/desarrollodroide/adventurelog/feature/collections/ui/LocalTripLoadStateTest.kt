package com.desarrollodroide.adventurelog.feature.collections.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LocalTripLoadStateTest {

    @Test
    fun safeTripLoadFlowEmitsReadyCatchesFailureAndRethrowsCancellation() = runTest {
        assertEquals(
            listOf(LocalTripLoadState.Ready(listOf("a", "b"))),
            safeTripLoadFlow { flowOf(listOf("a", "b")) }.toList(),
        )

        assertEquals(
            listOf(LocalTripLoadState.Failed),
            safeTripLoadFlow<List<String>> { flow { error("sqlite io error") } }.toList(),
        )

        assertEquals(
            listOf(LocalTripLoadState.Failed),
            safeTripLoadFlow<List<String>> { error("sync db failure") }.toList(),
        )

        assertFailsWith<CancellationException> {
            safeTripLoadFlow<List<String>> { flow { throw CancellationException("cancelled") } }.toList()
        }
    }
}
