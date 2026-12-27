package com.nomi.app.core.domain.gateway

/**
 * Asks the platform to redraw the home-screen widget from current data. Declared here so use
 * cases can keep the widget in step with progress without knowing Glance or WidgetKit exist.
 */
fun interface WidgetRefresher {
    suspend fun refresh()
}
