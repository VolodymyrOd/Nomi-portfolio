package com.nomi.app.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * The dispatchers code is allowed to switch to. Injected rather than referenced through
 * [Dispatchers] so tests can run everything on one scheduler and assert without waiting.
 */
interface DispatcherProvider {
    val main: CoroutineDispatcher

    /** CPU-bound work: sorting, aggregating review history, building study queues. */
    val default: CoroutineDispatcher

    /** Blocking I/O: database queries, settings. */
    val io: CoroutineDispatcher
}

class DefaultDispatcherProvider : DispatcherProvider {
    override val main: CoroutineDispatcher get() = Dispatchers.Main
    override val default: CoroutineDispatcher get() = Dispatchers.Default
    override val io: CoroutineDispatcher get() = ioDispatcher
}
