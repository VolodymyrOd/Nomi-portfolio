package com.nomi.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Baseline for every shared module: Android + iOS targets, SDK levels, JVM target, `kotlin-test`
 * in `commonTest`, and the quality tooling. Modules only declare what makes them different.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        with(pluginManager) {
            apply("org.jetbrains.kotlin.multiplatform")
            apply("com.android.kotlin.multiplatform.library")
            apply("nomi.quality")
        }

        extensions.configure<KotlinMultiplatformExtension> {
            iosArm64()
            iosSimulatorArm64()

            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
                namespace = defaultNamespace
                compileSdk = libs.intVersion("android-compileSdk")
                minSdk = libs.intVersion("android-minSdk")
                compilerOptions {
                    jvmTarget.set(NomiJvmTarget)
                }
                // Lets commonTest run on the JVM (`testAndroidHostTest`), the fast feedback loop.
                // AGP allows a single host-test component per module, so it is declared here once.
                withHostTest {
                    isIncludeAndroidResources = true
                    // Shared code logs through android.util.Log; off-device that is a stub that
                    // throws unless told to return defaults.
                    isReturnDefaultValues = true
                }
            }

            sourceSets.commonTest.dependencies {
                implementation(libs.library("kotlin-test"))
            }
        }
    }
}
