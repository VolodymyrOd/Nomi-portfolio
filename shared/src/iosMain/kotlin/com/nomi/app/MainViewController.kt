package com.nomi.app

import androidx.compose.ui.window.ComposeUIViewController
import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.data.fixtures.DemoSeeder
import com.nomi.app.core.database.NomiDatabase
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.di.initKoin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools
import platform.UIKit.UIViewController

// TEMPORARY: fills the database with demo content for App Store screenshots. Set to
// false (or delete this flag + the DemoSeeder call below) once screenshots are done.
private const val SEED_DEMO_DATA_FOR_SCREENSHOTS = false

fun MainViewController(
    authProvider: AuthProvider,
    deckGenerator: DeckGenerator,
    analytics: AnalyticsService
): UIViewController {
    // Swift owns these implementations (GoogleSignIn / Firebase iOS SDK), so they are bound
    // here rather than in a Koin module. Guarded so SwiftUI recreating the controller is safe.
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        initKoin {
            modules(
                module {
                    single<AuthProvider> { authProvider }
                    single<DeckGenerator> { deckGenerator }
                    single<AnalyticsService> { analytics }
                    single { AuthState(get()) }
                }
            )
        }
        if (SEED_DEMO_DATA_FOR_SCREENSHOTS) {
            val koin = KoinPlatformTools.defaultContext().get()
            CoroutineScope(Dispatchers.Default).launch {
                DemoSeeder.seedIfNeeded(
                    database = koin.get<NomiDatabase>(),
                    settings = koin.get<SettingsRepository>()
                )
            }
        }
    }
    return ComposeUIViewController {
        App()
    }
}
