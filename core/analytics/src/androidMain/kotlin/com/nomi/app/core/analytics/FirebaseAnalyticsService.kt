package com.nomi.app.core.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * [AnalyticsService] backed by the Firebase Analytics Android SDK. The iOS counterpart is the
 * hand-written `AnalyticsServiceImpl.swift`, injected from `MainViewController`.
 *
 * Collection is switched off for debug builds in `NomiApplication`, so this class does not need to
 * know about build types — it always forwards, and the SDK drops the events.
 */
class FirebaseAnalyticsService(context: Context) : AnalyticsService {

    private val analytics = FirebaseAnalytics.getInstance(context.applicationContext)

    override fun logEvent(name: String, params: Map<String, Any>) {
        analytics.logEvent(name, params.toBundle())
    }

    override fun logScreenView(screenName: String, params: Map<String, Any>) {
        val bundle = params.toBundle()
        bundle.putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
        analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
    }

    override fun setUserProperty(name: String, value: String?) {
        analytics.setUserProperty(name, value)
    }

    /**
     * The SDK's Bundle accepts only a handful of types, and anything it doesn't recognise is
     * dropped silently rather than reported — hence the explicit branches and the string fallback.
     */
    private fun Map<String, Any>.toBundle(): Bundle = Bundle(size).also { bundle ->
        forEach { (key, value) ->
            when (value) {
                is String -> bundle.putString(key, value)
                is Long -> bundle.putLong(key, value)
                is Int -> bundle.putLong(key, value.toLong())
                is Double -> bundle.putDouble(key, value)
                is Float -> bundle.putDouble(key, value.toDouble())
                is Boolean -> bundle.putString(key, value.toString())
                else -> bundle.putString(key, value.toString())
            }
        }
    }
}
