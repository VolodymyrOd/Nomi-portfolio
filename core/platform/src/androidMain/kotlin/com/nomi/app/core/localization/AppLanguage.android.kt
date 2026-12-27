package com.nomi.app.core.localization

import java.util.Locale

actual fun changeAppLanguage(lang: String) {
    Locale.setDefault(Locale.forLanguageTag(lang))
}
