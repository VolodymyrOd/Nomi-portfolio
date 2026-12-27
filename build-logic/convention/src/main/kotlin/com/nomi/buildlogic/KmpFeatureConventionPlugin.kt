package com.nomi.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature module: screens + ViewModels. The dependency list below *is* the architecture rule —
 * a feature sees the domain contracts and the shared UI kit, never `:core:data`,
 * `:core:database` or another feature.
 */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        with(pluginManager) {
            apply("nomi.kmp.compose")
            apply("org.jetbrains.kotlin.plugin.serialization")
        }

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.commonMain.dependencies {
                implementation(project(":core:common"))
                implementation(project(":core:model"))
                implementation(project(":core:domain"))
                implementation(project(":core:designsystem"))
                implementation(project(":core:ui"))
                implementation(project(":core:resources"))
                implementation(project(":core:analytics"))

                implementation(libs.library("androidx-lifecycle-viewmodelCompose"))
                implementation(libs.library("androidx-lifecycle-runtimeCompose"))
                implementation(libs.library("androidx-lifecycle-viewmodelNavigation3"))
                implementation(libs.library("navigation3-runtime"))
                implementation(libs.library("kotlinx-serialization-json"))
                implementation(libs.library("kotlinx-coroutines-core"))
                implementation(libs.library("koin-core"))
                implementation(libs.library("koin-compose"))
                implementation(libs.library("koin-compose-viewmodel"))
            }
            sourceSets.commonTest.dependencies {
                implementation(project(":core:testing"))
            }
        }
    }
}
