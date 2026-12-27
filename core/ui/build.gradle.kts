// Shared composables that render domain models, and model -> string resource mappings.
plugins {
    id("nomi.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            implementation(projects.core.designsystem)
            implementation(projects.core.resources)
            implementation(projects.core.platform)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            // AppNavKey is part of this module's API: every feature declares its routes with it.
            api(libs.navigation3.runtime)
        }
    }
}
