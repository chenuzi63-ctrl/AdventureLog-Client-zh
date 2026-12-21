package com.desarrollodroide.adventurelog.core.common

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class RunSuspendCatchingTest {
    @Test
    fun cancellationIsRethrown() {
        val cancellation = CancellationException("cancelled")
        val thrown = assertFailsWith<CancellationException> {
            runSuspendCatching<Unit> { throw cancellation }
        }
        assertSame(cancellation, thrown)
    }

    @Test
    fun ordinaryFailureIsCaptured() {
        val failure = IllegalStateException("failed")
        assertSame(failure, runSuspendCatching<Unit> { throw failure }.exceptionOrNull())
    }
}
