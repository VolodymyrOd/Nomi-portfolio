package com.nomi.app.core.localization

/**
 * Switches the platform locale so that string resources resolve to [lang].
 * Must be called before the composition that reads the strings; App.kt takes
 * care of the ordering via `key(appLanguage)`.
 */
expect fun changeAppLanguage(lang: String)
