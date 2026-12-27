package com.nomi.app.di

import android.content.Context
import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.domain.review.AppReviewLauncher
import com.nomi.app.core.model.PracticeMode
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify
import kotlin.test.Test

/**
 * Koin resolves the graph at runtime, so a binding lost while moving code between modules would
 * only show up as a crash on the screen that needs it. This walks every constructor in
 * [appModule] and fails the build instead.
 */
class AppModuleVerificationTest {

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun everyDefinitionCanBeResolved() {
        appModule.verify(
            extraTypes = listOf(
                // Supplied by the platform entry points (NomiApplication / MainActivity).
                Context::class,
                AuthProvider::class,
                AuthState::class,
                DeckGenerator::class,
                AppReviewLauncher::class,
                // Runtime ViewModel parameters: deck/card ids and the practice mode.
                String::class,
                PracticeMode::class,
                // HttpClient is built by a factory function, not from injected parts.
                io.ktor.client.engine.HttpClientEngine::class,
                io.ktor.client.HttpClientConfig::class,
                // Constructor parameters that keep their default values.
                Function0::class,
                kotlinx.coroutines.CoroutineDispatcher::class
            )
        )
    }
}
