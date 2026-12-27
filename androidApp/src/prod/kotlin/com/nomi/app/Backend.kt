package com.nomi.app

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.initialize
import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.ai.GeminiDeckGenerator
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.FirebaseAuthProvider
import com.nomi.app.core.firebase.installAppCheck
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Flip to true to send analytics from a debug build — the only way to see events in Firebase
 * DebugView while developing. Must be back to false before committing, or test sessions land in
 * the same GA4 property as real usage and quietly skew every metric.
 */
private const val ANALYTICS_IN_DEBUG = false

/** The `prod` flavor: Firebase Auth, Gemini through Firebase AI Logic, Analytics and App Check. */
internal object Backend {

    fun initialize(application: Application) {
        Firebase.initialize(application)
        installAppCheck()

        // Set immediately after initialize(): the SDK starts a session as soon as it is touched,
        // so deciding later would let the automatic first_open / session_start events slip out.
        FirebaseAnalytics.getInstance(application)
            .setAnalyticsCollectionEnabled(!BuildConfig.DEBUG || ANALYTICS_IN_DEBUG)
    }

    /** Analytics is already bound by `core:analytics` on Android. */
    val appModule: Module = module { }

    /** Credential Manager shows its account selector from an Activity, so auth is bound per Activity. */
    fun activityModule(activity: ComponentActivity): Module = module {
        single<AuthProvider> { FirebaseAuthProvider(activity, activity.lifecycleScope) }
        single<DeckGenerator> { GeminiDeckGenerator(activity.lifecycleScope) }
    }
}
