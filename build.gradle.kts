plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.googleServices) apply false
    alias(libs.plugins.googleFirebaseCrashlytics) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kover)
}

// One merged coverage report for the whole project: `./gradlew koverHtmlReport` /
// `koverXmlReport` at the root. Every module with the quality convention contributes.
dependencies {
    subprojects.filter { it.buildFile.exists() && it.path != ":androidApp" }.forEach { kover(it) }
}

kover {
    reports {
        filters {
            excludes {
                // The figure is for logic. Composables are exercised by the Compose UI tests on
                // the iOS simulator, which a JVM coverage agent cannot see, so counting them
                // here would only report that JVM tests do not draw.
                annotatedBy("androidx.compose.runtime.Composable")
                // Generated code, and the test doubles themselves.
                packages("*.generated.resources", "com.nomi.app.resources", "com.nomi.app.core.testing")
                classes("*_Impl", "*_Impl\$*", "*ComposableSingletons*", "*\$\$serializer")
            }
        }
    }
}