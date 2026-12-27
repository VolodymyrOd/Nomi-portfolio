// Analytics contract, typed events and the no-op implementation; Firebase on Android.
plugins {
    id("nomi.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koin.core)
            implementation(projects.core.model)
            implementation(projects.core.auth)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.firebase.analytics)
        }
    }
}

dependencies {
    add("androidMainImplementation", platform(libs.firebase.bom))
}
