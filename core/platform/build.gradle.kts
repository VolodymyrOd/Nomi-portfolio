// expect/actual platform services: reminders, widgets, TTS, in-app review, media pickers,
// text recognition, app info and the runtime locale switch.
plugins {
    id("nomi.kmp.compose")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(projects.core.model)
            implementation(projects.core.domain)
            implementation(projects.core.resources)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.work.runtime)
            implementation(libs.androidx.exifinterface)
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.mlkit.text.recognition)
            implementation(libs.play.review.ktx)
            implementation(libs.kotlinx.coroutines.playServices)
            implementation(libs.koin.android)
        }
    }
}
