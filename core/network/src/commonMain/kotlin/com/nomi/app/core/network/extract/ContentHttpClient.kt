package com.nomi.app.core.network.extract

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout

/**
 * Shared client for the content importers. No engine is named: each target has exactly one on
 * its classpath (OkHttp on Android, Darwin on iOS) and Ktor resolves it at runtime.
 */
fun createContentHttpClient(): HttpClient = HttpClient {
    // Errors are inspected by status code so a 404 can be reported differently from a 503;
    // throwing on non-2xx here would flatten that distinction.
    expectSuccess = false

    // Shortened URLs and http→https upgrades are common in pasted links.
    followRedirects = true

    install(HttpTimeout) {
        requestTimeoutMillis = REQUEST_TIMEOUT_MS
        connectTimeoutMillis = CONNECT_TIMEOUT_MS
        socketTimeoutMillis = SOCKET_TIMEOUT_MS
    }
}

// Generous enough for slow pages on mobile data, short enough that a dead host doesn't leave
// the create-deck button spinning indefinitely.
private const val REQUEST_TIMEOUT_MS = 30_000L
private const val CONNECT_TIMEOUT_MS = 15_000L
private const val SOCKET_TIMEOUT_MS = 30_000L
