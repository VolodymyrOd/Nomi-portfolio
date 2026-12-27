package com.nomi.app.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.ext.list.withParentNamed
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

/**
 * The layering rules, checked against the sources.
 *
 * Gradle already makes most of these impossible - a feature module simply has no dependency on
 * `core:data` or on another feature. These tests are the second line: they state the rules in
 * one readable place, cover what module boundaries cannot (a pure-Kotlin module quietly gaining
 * a Compose import through a new dependency), and fail with the offending file's name.
 */
class ArchitectureTest {
    // Agent worktrees under .claude/ are stale checkouts of the whole repository; they are not
    // part of the build and would otherwise be judged by rules written after them.
    private val production = Konsist.scopeFromProduction().slice { "/.claude/" !in it.path }

    private fun filesIn(packagePrefix: String) =
        production.files.filter { it.packagee?.name?.startsWith(packagePrefix) == true }

    @Test
    fun featuresDoNotSeeEachOther() {
        filesIn(FEATURE).assertFalse { file ->
            val own = file.packagee!!.name.removePrefix("$FEATURE.").substringBefore('.')
            file.imports.any { import ->
                import.name.startsWith("$FEATURE.") &&
                    import.name.removePrefix("$FEATURE.").substringBefore('.') != own
            }
        }
    }

    @Test
    fun featuresReachDataOnlyThroughDomainContracts() {
        filesIn(FEATURE).assertFalse { file ->
            file.imports.any { it.name.startsWith("$CORE.data.") || it.name.startsWith("$CORE.database.") }
        }
    }

    @Test
    fun domainAndModelArePureKotlin() {
        (filesIn("$CORE.domain") + filesIn("$CORE.model")).assertFalse { file ->
            file.imports.any { import -> UI_AND_PLATFORM.any { import.name.startsWith(it) } }
        }
    }

    @Test
    fun domainDependsOnNoImplementationModule() {
        filesIn("$CORE.domain").assertFalse { file ->
            file.imports.any { import -> IMPLEMENTATION_MODULES.any { import.name.startsWith("$CORE.$it.") } }
        }
    }

    @Test
    fun viewModelsAreNamedAsSuchAndDrawNothing() {
        val viewModels = production.classes().withParentNamed("ViewModel")

        viewModels.assertTrue { it.name.endsWith("ViewModel") }
        viewModels.assertFalse { viewModel ->
            viewModel.containingFile.imports.any { import ->
                // Stability annotations on the state class are the one Compose import allowed.
                import.name.startsWith("androidx.compose.") && import.name != IMMUTABLE
            }
        }
    }

    @Test
    fun everyClassNamedViewModelIsOne() {
        production.classes().withNameEndingWith("ViewModel").assertTrue { it.hasParentWithName("ViewModel") }
    }

    @Test
    fun navKeysAreSerializableAndNamedAsSuch() {
        val keys = production.classesAndObjects().withParentNamed("AppNavKey")

        keys.assertTrue { it.name.endsWith("NavKey") }
        keys.assertTrue { it.hasAnnotationWithName("Serializable") }
    }

    @Test
    fun composablesDoNotPullDependenciesFromKoin() {
        // Screens get everything through their ViewModel; koinViewModel() at the navigation
        // entry is the only place the container is touched.
        production.files.assertFalse { file -> file.imports.any { it.name == "org.koin.compose.koinInject" } }
    }

    private companion object {
        const val CORE = "com.nomi.app.core"
        const val FEATURE = "com.nomi.app.feature"
        const val IMMUTABLE = "androidx.compose.runtime.Immutable"
        val UI_AND_PLATFORM = listOf("androidx.compose.", "android.", "platform.", "org.jetbrains.compose.")
        val IMPLEMENTATION_MODULES = listOf("data", "database", "network", "platform", "ui", "designsystem")
    }
}
