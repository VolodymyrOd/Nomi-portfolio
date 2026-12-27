# R8 rules for the release build.
#
# Most libraries here (Room, Firebase, Ktor, Glance, kotlinx.serialization) ship
# their own consumer rules, so this file only covers what R8 cannot infer.

# --- Crashlytics ---------------------------------------------------------
# Keep line numbers and the source-file attribute so stack traces stay readable,
# then rename SourceFile to hide the original paths.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- kotlinx.serialization ----------------------------------------------
# The serialization plugin's own rules keep the generated $$serializer members,
# but sealed-hierarchy routes are resolved by their serial name at runtime, so
# the route classes themselves must survive.
-keep class com.nomi.app.navigation.Route { *; }
-keep class com.nomi.app.navigation.Route$* { *; }
-keepclassmembers class com.nomi.app.core.widget.WidgetSnapshot {
    *** Companion;
}

# --- Play Core (in-app review) -------------------------------------------
# play-review-ktx references a Play Services build-time annotation that is not on the runtime
# classpath. It is only read by their build tooling, so the reference can be ignored.
-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite

# --- Coroutines ----------------------------------------------------------
# ServiceLoader-based main dispatcher lookup; the Android artifact provides the
# implementation, so the reflective factory list can go.
-dontwarn kotlinx.coroutines.**
