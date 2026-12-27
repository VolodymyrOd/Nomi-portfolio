package com.nomi.app.core.platform.di

import com.nomi.app.core.appinfo.AndroidAppVersionProvider
import com.nomi.app.core.appinfo.AppVersionProvider
import com.nomi.app.core.notifications.ReminderScheduler
import com.nomi.app.core.speech.AndroidTextToSpeechService
import com.nomi.app.core.speech.TextToSpeechService
import com.nomi.app.core.widget.WidgetUpdater
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose

internal actual val platformServicesPlatformModule: Module = module {
    single<AppVersionProvider> { AndroidAppVersionProvider(androidContext()) }
    single { ReminderScheduler(androidContext(), get()) }
    single { WidgetUpdater(androidContext()) }
    // A single, not a factory: the TTS engine binds over bindService and costs 100-500ms
    // to start, so it is kept warm for the process. It holds only the applicationContext,
    // so there is no Activity to leak. createdAtStart so that async bind runs during app
    // startup instead of racing the first speaker tap on the study screen.
    single<TextToSpeechService>(createdAtStart = true) {
        AndroidTextToSpeechService(androidContext())
    } onClose { it?.shutdown() }
}
