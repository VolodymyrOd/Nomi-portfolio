package com.nomi.app.core.notifications

import androidx.compose.runtime.Composable
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@Composable
actual fun rememberNotificationPermissionRequester(
    onResult: (Boolean) -> Unit
): NotificationPermissionRequester = NotificationPermissionRequester {
    val center = UNUserNotificationCenter.currentNotificationCenter()
    center.getNotificationSettingsWithCompletionHandler { settings ->
        when (settings?.authorizationStatus) {
            UNAuthorizationStatusNotDetermined ->
                center.requestAuthorizationWithOptions(
                    UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
                ) { granted, _ ->
                    reportOnMain(onResult, granted)
                }

            UNAuthorizationStatusAuthorized, UNAuthorizationStatusProvisional ->
                reportOnMain(onResult, true)

            else ->
                reportOnMain(onResult, false)
        }
    }
}

/** Completion handlers arrive on arbitrary queues; hand the result back on the main one. */
private fun reportOnMain(onResult: (Boolean) -> Unit, granted: Boolean) {
    dispatch_async(dispatch_get_main_queue()) { onResult(granted) }
}
