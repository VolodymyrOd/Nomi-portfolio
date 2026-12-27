package com.nomi.app.core.model

/**
 * Represents a flashcard
 */
data class Card(
    val id: String,
    val deckId: String,
    val word: String,
    /** Phonetic transcription of [word] (e.g. "/əˈbʌndənt/"). Null when unknown. */
    val transcription: String? = null,
    val translation: String,
    val description: String? = null,
    /** Example sentence in the learning language showing [word] in context. Null when absent. */
    val example: String? = null,
    // doesn't seem to be used in the app
    val pictureUrl: String? = null,
    // doesn't seem to be used in the app
    val notes: String? = null,
    val status: CardStatus = CardStatus.New,
    val nextReviewAt: Long? = null
)

/**
 * Card learning status
 */
enum class CardStatus(val displayName: String) {
    New("New"),
    Learning("Learning"),
    Learned("Learned")
}
