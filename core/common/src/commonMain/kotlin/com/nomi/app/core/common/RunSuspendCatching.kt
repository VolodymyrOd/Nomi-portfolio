package com.nomi.app.core.common

import kotlin.coroutines.cancellation.CancellationException

/**
 * [runCatching] for suspending code. The standard one also catches [CancellationException], so a
 * cancelled coroutine would carry on as if the call had merely failed; this rethrows it and
 * keeps structured concurrency intact.
 *
 * It catches [Throwable], not `Exception`, on purpose: on iOS a failure reported across the
 * Obj-C boundary can surface as a bare `Throwable`, and letting it escape aborts the process.
 */
@Suppress("TooGenericExceptionCaught")
inline fun <T> runSuspendCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
