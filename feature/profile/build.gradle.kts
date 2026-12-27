// Profile, settings and account deletion.
plugins {
    id("nomi.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.auth)
            implementation(projects.core.platform)
            implementation(libs.coil.compose)
        }
    }
}
