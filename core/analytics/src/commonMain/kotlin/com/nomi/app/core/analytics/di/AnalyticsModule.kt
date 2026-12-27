package com.nomi.app.core.analytics.di

import org.koin.core.module.Module

/**
 * Binds [com.nomi.app.core.analytics.AnalyticsService] where the platform can build it without
 * the app entry point: Firebase on Android. On iOS the Swift implementation is bound by
 * `MainViewController`, so the module is empty there.
 */
expect val analyticsModule: Module
