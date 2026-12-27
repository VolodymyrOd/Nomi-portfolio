package com.nomi.app.core.database.di

import com.nomi.app.core.common.DispatcherProvider
import com.nomi.app.core.database.DatabaseFactory
import com.nomi.app.core.database.NomiDatabase
import com.nomi.app.core.database.createDatabase
import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds the platform [DatabaseFactory]: Android needs a Context, iOS a documents directory. */
internal expect val databasePlatformModule: Module

val databaseModule = module {
    includes(databasePlatformModule)
    single<NomiDatabase> { get<DatabaseFactory>().createDatabase(get<DispatcherProvider>().io) }
    single { get<NomiDatabase>().deckDao() }
    single { get<NomiDatabase>().studyProgressDao() }
    single { get<NomiDatabase>().userDataDao() }
}
