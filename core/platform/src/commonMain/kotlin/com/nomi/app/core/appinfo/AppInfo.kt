package com.nomi.app.core.appinfo

/**
 * Everything the About dialog shows about the running build. Support asks for these
 * verbatim, so the value is rendered as copyable text.
 *
 * @param versionName marketing version, e.g. `1.4.0`.
 * @param buildNumber platform build number (Android `versionCode` / iOS `CFBundleVersion`);
 *   shown next to the version because two builds can share a version name.
 */
data class AppInfo(
    val versionName: String,
    val buildNumber: String
) {
    /** `1.4.0 (42)` — the form support expects. */
    val versionLabel: String get() = "$versionName ($buildNumber)"
}

/** Platform-supplied bundle version fields. */
interface AppVersionProvider {
    val versionName: String
    val buildNumber: String
}

/** Assembles [AppInfo] from the platform bundle. */
class AppInfoProvider(private val versionProvider: AppVersionProvider) {
    fun appInfo(): AppInfo = AppInfo(
        versionName = versionProvider.versionName,
        buildNumber = versionProvider.buildNumber
    )
}
