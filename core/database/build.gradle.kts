// Room database: entities, DAOs, migrations and exported schemas.
plugins {
    id("nomi.kmp.library")
    id("nomi.room")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koin.core)
            implementation(projects.core.common)
            implementation(libs.kotlinx.coroutines.core)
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
