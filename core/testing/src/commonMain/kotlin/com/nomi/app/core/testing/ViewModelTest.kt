package com.nomi.app.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/**
 * [runTest] with `Dispatchers.Main` replaced, which is what `viewModelScope` needs off-device.
 * The replacement is unconfined and [runTest] adopts its scheduler, so work a ViewModel
 * launches has already run by the time the call returns.
 *
 * Main is restored only after the whole test - background collectors included - has wound
 * down; resetting it inside the test body leaves a still-subscribed `stateIn` resuming on a
 * dispatcher that no longer exists. That ordering needs [runTest] to be blocking, which it is
 * on the JVM and Native targets this project builds for.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun runViewModelTest(block: suspend TestScope.() -> Unit): TestResult {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
        return runTest { block() }
    } finally {
        Dispatchers.resetMain()
    }
}

/**
 * Keeps [flow] collected until the test ends. A `stateIn(WhileSubscribed)` state only follows
 * its upstream while someone is subscribed - on screen that is the composable, here it is this.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestScope.keepCollected(flow: Flow<*>) {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
}
