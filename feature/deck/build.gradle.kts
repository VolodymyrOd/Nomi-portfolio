// Deck management: create, edit, detail, card editing and AI/import generation.
plugins {
    id("nomi.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.ai)
            implementation(projects.core.network)
            implementation(projects.core.platform)
        }
    }
}
