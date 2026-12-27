package com.nomi.app

import android.app.Application
import com.nomi.app.di.initKoin
import org.koin.android.ext.koin.androidContext

class NomiApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        // Before Koin: in the prod flavor, Firebase must be up before anything resolves a service
        // that touches it.
        Backend.initialize(this)

        initKoin {
            androidContext(this@NomiApplication)
            // After appModule, so a flavor can replace a binding the shared graph makes.
            modules(Backend.appModule)
        }
    }
}
