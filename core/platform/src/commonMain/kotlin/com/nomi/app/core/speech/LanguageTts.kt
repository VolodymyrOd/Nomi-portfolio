package com.nomi.app.core.speech

import com.nomi.app.core.model.Language

/**
 * BCP-47 tags for the speech engines, one per [Language].
 *
 * Every entry is region-qualified on purpose. A bare ISO 639-1 subtag works on Android
 * (Locale.forLanguageTag("uk") resolves a default region), but Apple documents
 * AVSpeechSynthesisVoice(language:) as taking a full BCP-47 code and its matching of
 * bare subtags is undocumented — so we never rely on it.
 *
 * Three entries are not mechanical:
 *  - "no" -> "nb-NO": Norwegian is a macrolanguage with no voices of its own; both
 *    engines ship Bokmål, which is what the large majority of Norwegians write.
 *  - "cnr" -> "sr-ME": Montenegrin is ISO 639-3 and no engine ships a voice for it.
 *    Serbian-as-spoken-in-Montenegro is the closest real voice; where even sr-ME is
 *    missing the engines fall back to sr, which stays intelligible.
 *  - "en" -> "en-GB": the app presents English with a 🇬🇧 flag, so the spoken accent
 *    should match what the learner was shown when they picked it.
 */
internal val TTS_TAGS: Map<String, String> = mapOf(
    "en" to "en-GB",
    "es" to "es-ES",
    "pt" to "pt-PT",
    "fr" to "fr-FR",
    "de" to "de-DE",
    "it" to "it-IT",
    "uk" to "uk-UA",
    "pl" to "pl-PL",
    "nl" to "nl-NL",
    "ro" to "ro-RO",
    "el" to "el-GR",
    "cs" to "cs-CZ",
    "sv" to "sv-SE",
    "hu" to "hu-HU",
    "be" to "be-BY",
    "de-AT" to "de-AT",
    "bg" to "bg-BG",
    "da" to "da-DK",
    "fi" to "fi-FI",
    "sk" to "sk-SK",
    "no" to "nb-NO",
    "hr" to "hr-HR",
    "lt" to "lt-LT",
    "sl" to "sl-SI",
    "lv" to "lv-LV",
    "et" to "et-EE",
    "ga" to "ga-IE",
    "mt" to "mt-MT",
    "is" to "is-IS",
    "sq" to "sq-AL",
    "sr" to "sr-RS",
    "mk" to "mk-MK",
    "bs" to "bs-BA",
    "cnr" to "sr-ME"
)

/**
 * The BCP-47 tag to hand the speech engine.
 *
 * Falls back to the raw [Language.code] so a language added to [Language.all] without a
 * tag here degrades to "probably works" instead of going silent; LanguageTtsTest fails
 * the build in that case.
 */
fun Language.ttsTag(): String = TTS_TAGS[code] ?: code
