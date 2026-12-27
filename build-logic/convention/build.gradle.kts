plugins {
    `kotlin-dsl`
}

group = "com.nomi.buildlogic"

// The plugins below are compileOnly: the root build declares each of them with `apply false`,
// which is what actually puts them on the classpath. Declaring them as `implementation` here
// would load a second copy and make the versioned `alias(...)` requests in the root build fail.
dependencies {
    compileOnly(libs.gradlePlugin.kotlin)
    compileOnly(libs.gradlePlugin.android)
    compileOnly(libs.gradlePlugin.detekt)
    compileOnly(libs.gradlePlugin.room)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "nomi.kmp.library"
            implementationClass = "com.nomi.buildlogic.KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "nomi.kmp.compose"
            implementationClass = "com.nomi.buildlogic.KmpComposeConventionPlugin"
        }
        register("kmpFeature") {
            id = "nomi.kmp.feature"
            implementationClass = "com.nomi.buildlogic.KmpFeatureConventionPlugin"
        }
        register("room") {
            id = "nomi.room"
            implementationClass = "com.nomi.buildlogic.RoomConventionPlugin"
        }
        register("quality") {
            id = "nomi.quality"
            implementationClass = "com.nomi.buildlogic.QualityConventionPlugin"
        }
        register("androidApplication") {
            id = "nomi.android.application"
            implementationClass = "com.nomi.buildlogic.AndroidApplicationConventionPlugin"
        }
    }
}
