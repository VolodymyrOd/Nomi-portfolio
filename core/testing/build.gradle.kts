// Fakes, test dispatchers and fixtures shared by every module's tests.
plugins {
    id("nomi.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.model)
            api(projects.core.domain)
            api(projects.core.analytics)
            api(projects.core.auth)
            api(libs.turbine)
            api(libs.kotlinx.coroutines.test)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
