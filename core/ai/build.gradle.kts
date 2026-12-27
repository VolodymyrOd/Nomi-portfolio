// Deck-generation contract, plus the Gemini (Firebase AI Logic) implementation for Android.
// The iOS implementation is written in Swift against the same interface.
plugins {
    id("nomi.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        androidMain.dependencies {
            implementation(libs.firebase.ai)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.playServices)
        }
    }
}

dependencies {
    add("androidMainImplementation", platform(libs.firebase.bom))
}
