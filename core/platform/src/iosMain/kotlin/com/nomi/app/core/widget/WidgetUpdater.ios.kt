package com.nomi.app.core.widget

import platform.Foundation.NSUserDefaults

/**
 * iOS side: a WidgetKit extension runs in its own process and cannot query the
 * app's database, so a JSON snapshot is handed over through the shared App Group
 * defaults. The Swift side (iOSApp) calls WidgetCenter.reloadAllTimelines() on
 * scene-phase changes, which makes the extension re-read this snapshot.
 */
actual class WidgetUpdater(private val snapshotProvider: WidgetSnapshotProvider) {

    actual suspend fun refresh() {
        val snapshot = snapshotProvider.snapshot()
        NSUserDefaults(suiteName = APP_GROUP_ID)
            .setObject(snapshot.encode(), forKey = SNAPSHOT_KEY)
    }

    companion object {
        /** Must match the App Group enabled on both the app and the widget extension. */
        const val APP_GROUP_ID = "group.com.nomi.app"
        const val SNAPSHOT_KEY = "widget_snapshot"
    }
}
