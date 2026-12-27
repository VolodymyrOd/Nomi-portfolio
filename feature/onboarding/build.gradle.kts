// Onboarding and sign-in.
plugins {
    id("nomi.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.auth)
            implementation(projects.core.ai)
            implementation(projects.core.platform)
        }
    }
}
