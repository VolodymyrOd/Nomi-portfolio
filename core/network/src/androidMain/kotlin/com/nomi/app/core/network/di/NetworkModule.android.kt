package com.nomi.app.core.network.di

import com.nomi.app.core.network.AndroidConnectivityChecker
import com.nomi.app.core.network.ConnectivityChecker
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val networkPlatformModule: Module = module {
    single<ConnectivityChecker> { AndroidConnectivityChecker(androidContext()) }
}
