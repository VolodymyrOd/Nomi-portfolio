package com.nomi.app.core.common

import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RunSuspendCatchingTest {

    @Test
    fun returnsTheValueOnSuccess() = runTest {
        assertEquals(42, runSuspendCatching { 42 }.getOrNull())
    }

    @Test
    fun capturesAnOrdinaryFailure() = runTest {
        val result = runSuspendCatching<Int> { error("boom") }

        assertEquals("boom", result.exceptionOrNull()?.message)
    }

    @Suppress("TooGenericExceptionThrown") // the point: a bare Throwable, as Obj-C interop produces
    @Test
    fun capturesABareThrowable() = runTest {
        val result = runSuspendCatching<Int> { throw Throwable("objc") }

        assertTrue(result.isFailure)
    }

    @Test
    fun letsCancellationThrough() = runTest {
        assertFailsWith<CancellationException> {
            runSuspendCatching<Int> { throw CancellationException("cancelled") }
        }
    }
}
