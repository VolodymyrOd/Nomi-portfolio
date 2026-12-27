package com.nomi.app.core.platform.di

import com.nomi.app.core.appinfo.AppVersionProvider
import com.nomi.app.core.appinfo.IosAppVersionProvider
import com.nomi.app.core.domain.review.AppReviewLauncher
import com.nomi.app.core.notifications.ReminderScheduler
import com.nomi.app.core.review.StoreKitAppReviewLauncher
import com.nomi.app.core.speech.IosTextToSpeechService
import com.nomi.app.core.speech.TextToSpeechService
import com.nomi.app.core.widget.WidgetUpdater
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose

internal actual val platformServicesPlatformModule: Module = module {
    single<AppVersionProvider> { IosAppVersionProvider() }
    single { ReminderScheduler(get(), get(), get()) }
    single { WidgetUpdater(get()) }
    // StoreKit presents from the foreground scene, so unlike Android there is no
    // view controller to hand over and this can live in the app-wide module.
    single<AppReviewLauncher> { StoreKitAppReviewLauncher() }
    // createdAtStart so the synthesizer exists (and its warm-up cost is paid) at app
    // startup rather than during the study screen's entrance transition.
    single<TextToSpeechService>(createdAtStart = true) {
        IosTextToSpeechService()
    } onClose { it?.shutdown() }
}
