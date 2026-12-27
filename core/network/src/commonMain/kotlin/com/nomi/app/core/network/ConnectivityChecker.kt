package com.nomi.app.core.network

/**
 * Reports whether the device currently has a usable network route.
 *
 * Every card-generation path (AI, photo OCR + AI, URL/YouTube/PDF import) ends in a network
 * call, so the flows check this first and fail fast with a clear "no internet" message instead
 * of letting the learner wait for a generic timeout error.
 *
 * The answer is a snapshot of the OS's own view of connectivity: it can say "online" while the
 * route is actually dead (captive portal, flaky mobile data), so it is a pre-flight guard, not
 * a replacement for handling network exceptions during the request.
 */
fun interface ConnectivityChecker {
    fun isOnline(): Boolean
}
