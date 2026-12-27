// Home tab: deck list, daily progress, streak.
plugins {
    id("nomi.kmp.feature")
}

kotlin {
    sourceSets {
        // Compose UI tests run on the iOS simulator: without a desktop target it is the one
        // place the common test API has a real renderer and no emulator is needed.
        iosTest.dependencies {
            implementation(libs.compose.uiTest)
        }
    }
}
