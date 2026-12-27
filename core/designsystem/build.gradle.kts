// Theme, typography, icons and the Nomi* components. Sees models only for theme selection.
plugins {
    id("nomi.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            implementation(projects.core.resources)
        }
    }
}
