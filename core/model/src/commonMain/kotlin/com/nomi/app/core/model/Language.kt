package com.nomi.app.core.model

/**
 * Supported languages.
 *
 * [endonym] is intentionally not localized: language pickers conventionally show
 * each language by its own name (e.g. "Español", "Українська") regardless of the
 * app's current UI language.
 */
data class Language(
    val code: String,
    val endonym: String,
    val flag: String
) {
    companion object {
        val English = Language("en", "English", "🇬🇧")
        val Spanish = Language("es", "Spanish", "🇪🇸")
        val Portuguese = Language("pt", "Portuguese", "🇵🇹")
        val French = Language("fr", "French", "🇫🇷")
        val German = Language("de", "German", "🇩🇪")
        val Italian = Language("it", "Italian", "🇮🇹")
        val Ukrainian = Language("uk", "Ukrainian", "🇺🇦")
        val Polish = Language("pl", "Polish", "🇵🇱")
        val Dutch = Language("nl", "Dutch", "🇳🇱")
        val Romanian = Language("ro", "Romanian", "🇷🇴")
        val Greek = Language("el", "Greek", "🇬🇷")
        val Czech = Language("cs", "Czech", "🇨🇿")
        val Swedish = Language("sv", "Swedish", "🇸🇪")
        val Hungarian = Language("hu", "Hungarian", "🇭🇺")
        val Belarusian = Language("be", "Belarusian", "🇧🇾")
        val AustrianGerman = Language("de-AT", "Austrian German", "🇦🇹")
        val Bulgarian = Language("bg", "Bulgarian", "🇧🇬")
        val Danish = Language("da", "Danish", "🇩🇰")
        val Finnish = Language("fi", "Finnish", "🇫🇮")
        val Slovak = Language("sk", "Slovak", "🇸🇰")
        val Norwegian = Language("no", "Norwegian", "🇳🇴")
        val Croatian = Language("hr", "Croatian", "🇭🇷")
        val Lithuanian = Language("lt", "Lithuanian", "🇱🇹")
        val Slovenian = Language("sl", "Slovenian", "🇸🇮")
        val Latvian = Language("lv", "Latvian", "🇱🇻")
        val Estonian = Language("et", "Estonian", "🇪🇪")
        val Irish = Language("ga", "Irish", "🇮🇪")
        val Maltese = Language("mt", "Maltese", "🇲🇹")
        val Icelandic = Language("is", "Icelandic", "🇮🇸")
        val Albanian = Language("sq", "Albanian", "🇦🇱")
        val Serbian = Language("sr", "Serbian", "🇷🇸")
        val Macedonian = Language("mk", "Macedonian", "🇲🇰")
        val Bosnian = Language("bs", "Bosnian", "🇧🇦")
        val Montenegrin = Language("cnr", "Montenegrin", "🇲🇪")

        val all = listOf(
            English, Spanish, Portuguese, French, German, Italian,
            Ukrainian, Polish, Dutch, Romanian, Greek, Czech,
            Swedish, Hungarian, Belarusian, AustrianGerman, Bulgarian,
            Danish, Finnish, Slovak, Norwegian, Croatian, Lithuanian,
            Slovenian, Latvian, Estonian, Irish, Maltese, Icelandic,
            Albanian, Serbian, Macedonian, Bosnian, Montenegrin
        )
    }
}

/**
 * Language proficiency level
 */
enum class LanguageLevel(val code: String, val displayName: String) {
    A1("A1", "Beginner"),
    A2("A2", "Elementary"),
    B1("B1", "Intermediate"),
    B2("B2", "Upper"),
    C1("C1", "Advanced"),
    C2("C2", "Mastery")
}
