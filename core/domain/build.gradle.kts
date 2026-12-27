// Repository contracts, use cases and the pure learning algorithms (SRS, queues, statistics).
plugins {
    id("nomi.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koin.core)
            api(projects.core.model)
            implementation(projects.core.common)
            implementation(projects.core.analytics)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}
