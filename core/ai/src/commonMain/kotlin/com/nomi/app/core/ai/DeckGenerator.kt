package com.nomi.app.core.ai

import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel

data class GeneratedCard(
    val word: String,
    val description: String,
    val translation: String,
    /** Phonetic transcription of [word]; null when the model omits it. */
    val transcription: String? = null,
    /** Example sentence in the learning language using [word]; null when the model omits it. */
    val example: String? = null,
)

/**
 * Generates AI vocabulary decks via Gemini (Firebase AI Logic). The androidMain implementation
 * calls the Firebase Android SDK directly; on iOS there is no Kotlin actual — a hand-written
 * Swift class conforms to this interface instead, same pattern as [com.nomi.app.core.auth.AuthProvider].
 */
interface DeckGenerator {
    fun generateDeckByTitle(
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        wordCount: Int,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    )

    /**
     * Generates several themed decks in one shot, one per entry in [names], running the
     * requests concurrently. The result maps each requested title to its generated cards.
     */
    fun generateDeckByTitles(
        names: List<String>,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (Map<String, List<GeneratedCard>>) -> Unit,
        onError: (Throwable) -> Unit
    )

    fun generateDeckByText(
        text: String,
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    )
}
