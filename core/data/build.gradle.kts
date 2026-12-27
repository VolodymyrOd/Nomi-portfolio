// Repository implementations, settings storage and entity <-> model mappers.
// The only module that sees the database.
plugins {
    id("nomi.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koin.core)
            implementation(projects.core.common)
            implementation(projects.core.model)
            implementation(projects.core.domain)
            implementation(projects.core.database)
            implementation(projects.core.platform)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
        // Room tests run on the iOS simulator only: the bundled SQLite driver ships no native
        // library for the JVM that Android host tests run on.
        iosTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
