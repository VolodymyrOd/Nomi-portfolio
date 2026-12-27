// Study and practice sessions.
plugins {
    id("nomi.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.platform)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.datetime)
        }
    }
}
