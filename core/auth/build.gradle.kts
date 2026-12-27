// Authentication contract, plus the Firebase implementation for Android.
// The iOS implementation is written in Swift against the same interface.
plugins {
    id("nomi.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            implementation(libs.firebase.auth)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.playServicesAuth)
            implementation(libs.googleid)
            implementation(libs.kotlinx.coroutines.playServices)
        }
    }
}

dependencies {
    add("androidMainImplementation", platform(libs.firebase.bom))
}
