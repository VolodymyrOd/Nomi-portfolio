package com.nomi.buildlogic

import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * detekt (with the ktlint rule set) + Kover. Existing violations live in a per-module
 * `detekt-baseline.xml`; a module without one is held to a clean report.
 */
class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        with(pluginManager) {
            apply("dev.detekt")
            apply("org.jetbrains.kotlinx.kover")
        }

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            config.setFrom(rootProject.file("config/detekt/detekt.yml"))
            baseline.set(layout.projectDirectory.file("detekt-baseline.xml"))
            // The plain `detekt` task only looks at src/main, which a KMP module doesn't have.
            // Listing every source root keeps one task and one baseline per module.
            source.setFrom(
                fileTree("src") {
                    include("*/kotlin/**/*.kt")
                },
            )
        }

        dependencies.add("detektPlugins", libs.library("detekt-rules-ktlint"))
        Unit
    }
}
