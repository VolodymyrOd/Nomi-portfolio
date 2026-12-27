package com.nomi.app.core.data.di

import com.nomi.app.core.data.account.DefaultAccountDataWiper
import com.nomi.app.core.data.repository.DefaultStatisticsRepository
import com.nomi.app.core.data.repository.RoomDeckRepository
import com.nomi.app.core.data.repository.RoomSrsRepository
import com.nomi.app.core.data.settings.DefaultSettingsRepository
import com.nomi.app.core.domain.gateway.AccountDataWiper
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.domain.repository.StatisticsRepository
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Binds the platform key-value store behind the settings repository. */
internal expect val dataPlatformModule: Module

/** Repository implementations, published only as their domain contracts. */
val dataModule = module {
    includes(dataPlatformModule)
    singleOf(::DefaultSettingsRepository) { bind<SettingsRepository>() }
    singleOf(::RoomDeckRepository) { bind<DeckRepository>() }
    singleOf(::RoomSrsRepository) { bind<SrsRepository>() }
    // Not singleOf: the clock and time zone parameters keep their defaults.
    single<StatisticsRepository> { DefaultStatisticsRepository(get(), get(), get(), get()) }
    singleOf(::DefaultAccountDataWiper) { bind<AccountDataWiper>() }
}
