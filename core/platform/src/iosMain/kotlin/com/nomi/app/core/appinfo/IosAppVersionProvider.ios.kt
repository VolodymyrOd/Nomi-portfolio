package com.nomi.app.core.appinfo

import platform.Foundation.NSBundle

/** Reads `CFBundleShortVersionString` / `CFBundleVersion` from the main bundle. */
class IosAppVersionProvider : AppVersionProvider {

    private val info: Map<Any?, *>? = NSBundle.mainBundle.infoDictionary

    override val versionName: String = info.string("CFBundleShortVersionString")

    override val buildNumber: String = info.string("CFBundleVersion")

    private fun Map<Any?, *>?.string(key: String): String =
        (this?.get(key) as? String)?.takeIf { it.isNotBlank() } ?: "—"
}
