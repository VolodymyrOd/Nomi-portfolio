package com.nomi.app.core.database.di

import com.nomi.app.core.database.DatabaseFactory
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val databasePlatformModule: Module = module {
    single { DatabaseFactory() }
}
