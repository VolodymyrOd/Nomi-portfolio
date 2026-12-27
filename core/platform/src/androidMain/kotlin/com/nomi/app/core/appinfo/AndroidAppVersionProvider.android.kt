package com.nomi.app.core.appinfo

import android.content.Context
import android.os.Build

/** Reads the version name and `versionCode` of the installed package. */
class AndroidAppVersionProvider(context: Context) : AppVersionProvider {

    private val packageInfo = runCatching {
        val appContext = context.applicationContext
        appContext.packageManager.getPackageInfo(appContext.packageName, 0)
    }.getOrNull()

    override val versionName: String = packageInfo?.versionName.orEmpty().ifBlank { "—" }

    override val buildNumber: String = packageInfo?.let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            it.longVersionCode.toString()
        } else {
            @Suppress("DEPRECATION")
            it.versionCode.toString()
        }
    } ?: "—"
}
