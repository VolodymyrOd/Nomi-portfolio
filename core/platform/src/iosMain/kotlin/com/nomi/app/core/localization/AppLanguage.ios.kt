package com.nomi.app.core.localization

import platform.Foundation.NSUserDefaults

actual fun changeAppLanguage(lang: String) {
    NSUserDefaults.standardUserDefaults.setObject(listOf(lang), forKey = "AppleLanguages")
}
