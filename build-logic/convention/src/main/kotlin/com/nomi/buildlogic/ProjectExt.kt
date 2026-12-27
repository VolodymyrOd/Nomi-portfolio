package com.nomi.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.library(alias: String): Provider<MinimalExternalModuleDependency> =
    findLibrary(alias).orElseThrow { NoSuchElementException("No library '$alias' in libs.versions.toml") }

internal fun VersionCatalog.intVersion(alias: String): Int =
    findVersion(alias).orElseThrow { NoSuchElementException("No version '$alias' in libs.versions.toml") }
        .requiredVersion.toInt()

internal val NomiJvmTarget = JvmTarget.JVM_11

/** `:core:model` -> `com.nomi.app.core.model`. One rule, so namespaces can never collide. */
internal val Project.defaultNamespace: String
    get() = "com.nomi.app" + path.replace(':', '.').replace("-", "")
