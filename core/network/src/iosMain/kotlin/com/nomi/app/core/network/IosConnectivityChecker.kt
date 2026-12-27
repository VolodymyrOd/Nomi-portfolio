package com.nomi.app.core.network

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.dispatch_get_main_queue
import kotlin.concurrent.Volatile

/**
 * iOS has no synchronous "am I online?" API, so a long-lived [nw_path_monitor_create] monitor
 * keeps the latest path status cached and [isOnline] just reads it. Registered as a Koin
 * `single` so exactly one monitor runs for the app's lifetime.
 */
@OptIn(ExperimentalForeignApi::class)
class IosConnectivityChecker : ConnectivityChecker {

    // Optimistic default: the first path update arrives asynchronously, and blocking a
    // generation that would have worked is worse than letting the request fail on its own.
    @Volatile
    private var online: Boolean = true

    private val monitor = nw_path_monitor_create()

    init {
        nw_path_monitor_set_update_handler(monitor) { path ->
            online = nw_path_get_status(path) == nw_path_status_satisfied
        }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
    }

    override fun isOnline(): Boolean = online
}
