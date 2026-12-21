package com.desarrollodroide.adventurelog.core.common

import kotlin.coroutines.cancellation.CancellationException

/**
 * `runCatching` for suspending call sites: failures become [Result], but coroutine cancellation
 * always keeps travelling to the parent job.
 */
inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}
