package com.nomi.app.core.analytics.di

import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.FirebaseAnalyticsService
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val analyticsModule: Module = module {
    // App-wide, unlike AuthProvider: reporting an event needs no Activity to present from.
    single<AnalyticsService> { FirebaseAnalyticsService(androidContext()) }
}
