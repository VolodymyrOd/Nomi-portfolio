package com.nomi.app.core.model

/**
 * UI languages the app ships translations for
 * (composeResources: values/, values-uk/, values-es/).
 *
 * [endonym] is intentionally not localized: a language picker shows each
 * language by its own name regardless of the current UI language.
 */
enum class AppLanguage(val code: String, val endonym: String) {
    English("en", "English"),
    Ukrainian("uk", "Українська"),
    Spanish("es", "Español");

    companion object {
        val Default = English

        fun fromCode(code: String): AppLanguage =
            entries.find { it.code == code } ?: Default
    }
}
