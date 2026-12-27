package com.nomi.buildlogic

import androidx.room3.gradle.RoomExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Room KMP: KSP processor on every target, bundled SQLite driver, exported schemas. */
class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        with(pluginManager) {
            apply("com.google.devtools.ksp")
            apply("androidx.room3")
        }

        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.commonMain.dependencies {
                // api: RoomDatabase is a supertype of the database class consumers inject.
                api(libs.library("room3-runtime"))
                implementation(libs.library("androidx-sqlite-bundled"))
            }
        }

        val compiler = libs.library("room3-compiler")
        listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64").forEach { configuration ->
            dependencies.add(configuration, compiler)
        }
    }
}
