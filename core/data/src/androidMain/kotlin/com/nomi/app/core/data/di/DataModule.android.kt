package com.nomi.app.core.data.di

import com.nomi.app.core.data.settings.AppSettings
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val dataPlatformModule: Module = module {
    single { AppSettings(androidContext()) }
}
