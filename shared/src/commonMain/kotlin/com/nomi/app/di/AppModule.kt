package com.nomi.app.di

import com.nomi.app.AppViewModel
import com.nomi.app.core.analytics.AnalyticsUserProperties
import com.nomi.app.core.analytics.UserPropertiesRefresher
import com.nomi.app.core.analytics.di.analyticsModule
import com.nomi.app.core.common.DefaultDispatcherProvider
import com.nomi.app.core.common.DispatcherProvider
import com.nomi.app.core.data.di.dataModule
import com.nomi.app.core.database.di.databaseModule
import com.nomi.app.core.domain.di.domainModule
import com.nomi.app.core.network.di.networkModule
import com.nomi.app.core.platform.di.platformServicesModule
import com.nomi.app.feature.deck.di.deckFeatureModule
import com.nomi.app.feature.home.di.homeFeatureModule
import com.nomi.app.feature.onboarding.di.onboardingFeatureModule
import com.nomi.app.feature.profile.di.profileFeatureModule
import com.nomi.app.feature.statistics.di.statisticsFeatureModule
import com.nomi.app.feature.study.di.studyFeatureModule
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The app-wide dependency graph: every core and feature module contributes its own Koin module,
 * and this one only adds what belongs to the app shell. Entry-point bindings (AuthProvider,
 * DeckGenerator, AuthState) are supplied by each platform entry point (MainActivity /
 * MainViewController).
 */
val appModule = module {
    includes(
        analyticsModule,
        databaseModule,
        dataModule,
        domainModule,
        networkModule,
        platformServicesModule,
        homeFeatureModule,
        deckFeatureModule,
        studyFeatureModule,
        statisticsFeatureModule,
        profileFeatureModule,
        onboardingFeatureModule
    )

    single<DispatcherProvider> { DefaultDispatcherProvider() }

    // Depends on AuthState, which each entry point binds alongside AuthProvider; it is first
    // resolved by AppViewModel, safely after that module is loaded.
    singleOf(::AnalyticsUserProperties) { bind<UserPropertiesRefresher>() }

    viewModelOf(::AppViewModel)
}
