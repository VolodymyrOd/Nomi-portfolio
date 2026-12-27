import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id("nomi.kmp.compose")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    // Targets, SDK levels and Compose come from the convention plugins; this module only adds
    // what makes it the umbrella: the iOS framework.
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
            // Exported modules keep their plain class names in Swift; anything else would be
            // prefixed with its module name.
            export(projects.core.common)
            export(projects.core.model)
            export(projects.core.domain)
            export(projects.core.auth)
            export(projects.core.ai)
            export(projects.core.analytics)
            export(projects.core.network)
            export(projects.core.platform)
            export(projects.core.data)
            export(projects.core.database)
            export(projects.core.designsystem)
            export(projects.core.ui)
            export(projects.core.resources)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.model)
            api(projects.core.domain)
            api(projects.core.auth)
            api(projects.core.ai)
            api(projects.core.analytics)
            api(projects.core.network)
            api(projects.core.platform)
            api(projects.core.data)
            api(projects.core.database)
            api(projects.core.designsystem)
            api(projects.core.ui)
            api(projects.core.resources)

            implementation(projects.feature.home)
            implementation(projects.feature.deck)
            implementation(projects.feature.study)
            implementation(projects.feature.statistics)
            implementation(projects.feature.profile)
            implementation(projects.feature.onboarding)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
        }
        commonMain.dependencies {
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.navigation3.runtime)
            implementation(libs.navigation3.ui)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            api(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.ktor.client.core)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.koin.test)
            // Architecture rules read the sources of every module, so they live with the one
            // module that already sees them all. JVM only: Konsist parses Kotlin with the compiler.
            implementation(libs.konsist)
        }
    }
}
