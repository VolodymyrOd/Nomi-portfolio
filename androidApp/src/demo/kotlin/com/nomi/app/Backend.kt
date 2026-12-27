package com.nomi.app

import android.app.Application
import androidx.activity.ComponentActivity
import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.ai.DemoDeckGenerator
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.NoOpAnalyticsService
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.DemoAuthProvider
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The `demo` flavor: builds from a fresh clone with no Firebase project. Sign-in stays on the
 * device, decks come from a built-in word list, and nothing is reported anywhere. Firebase is
 * never initialized, so its SDKs stay dormant even though the shared modules link them.
 */
@Suppress("UnusedParameter") // same shape as the prod flavor's Backend, which needs them
internal object Backend {

    fun initialize(application: Application) = Unit

    /** Replaces the Firebase analytics `core:analytics` binds on Android. */
    val appModule: Module = module {
        single<AnalyticsService> { NoOpAnalyticsService }
    }

    fun activityModule(activity: ComponentActivity): Module = module {
        single<AuthProvider> { DemoAuthProvider() }
        single<DeckGenerator> { DemoDeckGenerator() }
    }
}
