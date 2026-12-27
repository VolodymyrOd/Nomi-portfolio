package com.nomi.app.core.network.di

import com.nomi.app.core.network.extract.UrlContentFetcher
import com.nomi.app.core.network.extract.YouTubeTranscriptFetcher
import com.nomi.app.core.network.extract.createContentHttpClient
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.koin.dsl.onClose

/** Binds the platform connectivity checker. */
internal expect val networkPlatformModule: Module

val networkModule = module {
    includes(networkPlatformModule)
    // One client for every content importer: connection pools and the TLS session cache are
    // per-client, so sharing it keeps repeat imports cheap.
    single { createContentHttpClient() } onClose { it?.close() }
    singleOf(::UrlContentFetcher)
    singleOf(::YouTubeTranscriptFetcher)
}
