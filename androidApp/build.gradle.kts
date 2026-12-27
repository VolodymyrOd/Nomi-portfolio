import com.android.build.gradle.internal.tasks.FinalizeBundleTask

plugins {
    id("nomi.android.application")
}

// The prod flavor talks to a private Firebase project whose config is not in the repository.
// Without it the Google Services and Crashlytics plugins have nothing to process, so they are
// applied only when the file is there; the demo flavor needs neither. See README, "Building".
val firebaseConfig: File = file("google-services.json")
val hasFirebaseConfig = firebaseConfig.exists()
if (hasFirebaseConfig) {
    apply(plugin = libs.plugins.googleServices.get().pluginId)
    apply(plugin = libs.plugins.googleFirebaseCrashlytics.get().pluginId)
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.playServicesAuth)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.crashlytics)

    // App Check providers are variant-scoped: the debug provider grants blanket approval, so it
    // must never ship in a release build. See src/{debug,release}/kotlin/.../AppCheckInit.kt.
    // Only the prod flavor installs one; demo never initializes Firebase.
    debugImplementation(libs.firebase.appcheck.debug)
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.googleid)
    implementation(libs.koin.android)
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

val appVersionName = "1.0.5"
val appVersionCode = 6

// Build outputs are named "Nomi-<variant>-<versionName>(<versionCode>).apk" / ".aab".
fun outputBaseName(variant: String) = "Nomi-$variant-$appVersionName($appVersionCode)"

android {
    namespace = "com.nomi.app"

    defaultConfig {
        applicationId = "com.nomi.app.learning"
        versionCode = appVersionCode
        versionName = appVersionName
    }
    buildFeatures {
        buildConfig = true
    }
    flavorDimensions += "backend"
    productFlavors {
        // What the store build ships: Firebase Auth, Gemini, Analytics, Crashlytics, App Check.
        // Needs androidApp/google-services.json.
        create("prod") {
            dimension = "backend"
        }
        // Builds from a fresh clone: local guest sign-in, a built-in word list instead of the
        // model, no analytics. Installs beside prod.
        create("demo") {
            dimension = "backend"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
        }
    }
    androidResources {
        // Ship only the locales the app actually translates; drops every other translation that
        // AndroidX/Play Services libraries bring along.
        localeFilters += listOf("en", "es", "uk")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

androidComponents {
    // A prod build without the Firebase config would compile and then crash on launch, so its
    // variants are not created at all: only the demo tasks exist.
    if (!hasFirebaseConfig) {
        logger.lifecycle("androidApp: no google-services.json - only the demo flavor is available.")
        beforeVariants(selector().withFlavor("backend" to "prod")) { it.enable = false }
    }
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName.set("${outputBaseName(variant.name)}.apk")
        }
    }
}

// google-services.json registers only the prod application id, so the Google Services and
// Crashlytics tasks of the demo variants have nothing to match and are switched off.
tasks.configureEach {
    if (name.contains("Demo") && (name.endsWith("GoogleServices") || name.contains("Crashlytics"))) {
        enabled = false
    }
}

// The .aab name has no public API: FinalizeBundleTask ("sign<Variant>Bundle") owns the final
// bundle location, and AGP's BUNDLE artifact resolves through this property, so renaming here
// keeps every consumer (Play upload, bundletool tasks) pointed at the right file.
// afterEvaluate so this configuration action is queued after the one AGP adds when it creates the
// task — otherwise AGP's own default location wins.
afterEvaluate {
    tasks.withType<FinalizeBundleTask>().configureEach {
        val variant = name.removePrefix("sign").removeSuffix("Bundle").replaceFirstChar { it.lowercase() }
        val defaultFile = finalBundleFile.get().asFile
        finalBundleFile.set(File(defaultFile.parentFile, "${outputBaseName(variant)}.aab"))
    }
}
