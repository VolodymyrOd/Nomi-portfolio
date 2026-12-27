package com.nomi.app.core.analytics

/**
 * Drops every event. Used by unit tests and Compose previews, which construct ViewModels outside
 * a Koin graph and have no Firebase app to report to.
 */
object NoOpAnalyticsService : AnalyticsService {
    override fun logEvent(name: String, params: Map<String, Any>) = Unit
    override fun logScreenView(screenName: String, params: Map<String, Any>) = Unit
    override fun setUserProperty(name: String, value: String?) = Unit
}
