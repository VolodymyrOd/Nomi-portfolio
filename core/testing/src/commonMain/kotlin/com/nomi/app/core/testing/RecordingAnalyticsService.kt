package com.nomi.app.core.testing

import com.nomi.app.core.analytics.AnalyticsService

/** Keeps every reported event so a test can assert on what was (and was not) sent. */
class RecordingAnalyticsService : AnalyticsService {
    data class Event(val name: String, val params: Map<String, Any>)

    val events = mutableListOf<Event>()
    val screenViews = mutableListOf<String>()
    val userProperties = mutableMapOf<String, String?>()

    fun eventsNamed(name: String): List<Event> = events.filter { it.name == name }

    override fun logEvent(name: String, params: Map<String, Any>) {
        events += Event(name, params)
    }

    override fun logScreenView(screenName: String, params: Map<String, Any>) {
        screenViews += screenName
    }

    override fun setUserProperty(name: String, value: String?) {
        userProperties[name] = value
    }
}
