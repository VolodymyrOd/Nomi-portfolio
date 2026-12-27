package com.nomi.app.core.common

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Dispatcher for blocking I/O (database, settings). `Dispatchers.IO` exists on both
 * JVM and native targets but is not part of the common API, hence the expect/actual.
 */
internal expect val ioDispatcher: CoroutineDispatcher
