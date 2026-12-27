package com.nomi.app.core.notifications

import androidx.compose.runtime.Composable

/** Handle returned by [rememberNotificationPermissionRequester]; call [request] to start the flow. */
fun interface NotificationPermissionRequester {
    fun request()
}

/**
 * Remembers a launcher for the platform notification-permission flow.
 * [onResult] is invoked with whether the app may post notifications; if permission
 * is already decided the system dialog is skipped and the current state is reported.
 */
@Composable
expect fun rememberNotificationPermissionRequester(
    onResult: (Boolean) -> Unit
): NotificationPermissionRequester
