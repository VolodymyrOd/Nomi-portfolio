package com.nomi.app.core.platform.di

import com.nomi.app.core.appinfo.AppInfoProvider
import com.nomi.app.core.domain.gateway.ReminderRefresher
import com.nomi.app.core.domain.gateway.WidgetRefresher
import com.nomi.app.core.notifications.ReminderScheduler
import com.nomi.app.core.widget.WidgetSnapshotProvider
import com.nomi.app.core.widget.WidgetUpdater
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Bindings whose construction differs per platform (reminders, widget, TTS, app version). */
internal expect val platformServicesPlatformModule: Module

val platformServicesModule = module {
    includes(platformServicesPlatformModule)
    singleOf(::AppInfoProvider)
    singleOf(::WidgetSnapshotProvider)

    // The domain talks to the widget and the reminder scheduler through these two gateways.
    single { WidgetRefresher { get<WidgetUpdater>().refresh() } }
    single { ReminderRefresher { get<ReminderScheduler>().refresh() } }
}
