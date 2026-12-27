package com.nomi.app.core.network.di

import com.nomi.app.core.network.ConnectivityChecker
import com.nomi.app.core.network.IosConnectivityChecker
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val networkPlatformModule: Module = module {
    // Single: the path monitor runs for the app's lifetime, one is enough.
    single<ConnectivityChecker> { IosConnectivityChecker() }
}
