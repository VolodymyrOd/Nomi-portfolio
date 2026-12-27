package com.nomi.app.di

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/**
 * Starts the global Koin container with the shared graph. Each platform entry point calls this
 * once, adding its own bindings (Android context, AuthProvider, DeckGenerator) via [config].
 *
 * [config] runs after the shared graph is loaded, so a binding it declares replaces the shared
 * one - which is how a build flavor swaps an implementation without the graph knowing.
 */
fun initKoin(config: KoinAppDeclaration? = null): KoinApplication = startKoin {
    modules(appModule)
    config?.invoke(this)
}
