package com.nomi.app.core.model

/**
 * Languages whose phonetic transcription is shown under the word in the study modes.
 *
 * Deliberately a short allow-list rather than "whatever the generator produced". A
 * transcription only earns its place on the card when the spelling doesn't already tell
 * the learner how to say the word:
 *  - "en": historic spelling, no reliable letter-to-sound rules at all.
 *  - "fr": heavy silent-letter and liaison rules.
 *  - "ga": Irish orthography marks consonant quality with letters that aren't pronounced.
 *  - "da": stød and extensive vowel reduction make the written form a poor guide.
 *
 * The rest of [Language.all] is close enough to phonemic that the transcription only
 * repeats the word in different symbols, so the speaker moves up beside the word instead
 * (see StudyWordBlock).
 */
private val TRANSCRIBED_LIST: List<Language> = listOf(Language.English, Language.French, Language.Irish, Language.Danish)

/** Whether a transcription should be rendered for words in this language. */
val Language.showsTranscription: Boolean
    get() = this in TRANSCRIBED_LIST
