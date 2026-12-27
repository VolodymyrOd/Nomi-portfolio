package com.nomi.app.core.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

/**
 * Android side: the Glance widget recomputes its numbers in provideGlance, so a
 * refresh is just "re-render now". A no-op when no widget instance is placed.
 */
actual class WidgetUpdater(private val context: Context) {
    actual suspend fun refresh() {
        NomiGlanceWidget().updateAll(context)
    }
}
