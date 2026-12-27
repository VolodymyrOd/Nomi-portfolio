package com.nomi.app.core.model

import com.nomi.app.core.model.CardStatus

/**
 * Spaced-repetition tracking state for a single card, kept separate from the card's
 * content (word, translation, picture) so learning progress can be reset, synced or
 * analysed without touching what the user authored.
 *
 * A card with no [CardSrsState] row has never been studied and is implicitly
 * [CardStatus.New].
 */
data class CardSrsState(
    val cardId: String,
    val deckId: String,
    val status: CardStatus,
    /** SM-2 ease factor controlling how fast intervals grow. Never drops below [SrsScheduler.MIN_EASE_FACTOR]. */
    val easeFactor: Double,
    /** Current inter-review interval. Fractional values represent same-day relearning steps. */
    val intervalDays: Double,
    /** Consecutive successful reviews since the card was new or last lapsed. */
    val repetitions: Int,
    /** Times the card was forgotten (rated Again) after having graduated at least once. */
    val lapses: Int,
    /** Epoch millis when the card next becomes due for review. */
    val dueAt: Long,
    val lastReviewedAt: Long,
    /** True once the card has been rated Easy with the word on the front (word-first). */
    val easyWordFront: Boolean = false,
    /** True once the card has been rated Easy with the translation on the front. */
    val easyTranslationFront: Boolean = false,
    /** True once the word was typed correctly in the typing stage (Hard mode's extra step). */
    val typingPassed: Boolean = false,
    /**
     * How many distinct local calendar days carried an Easy rating for this card. A word
     * is only learned once this reaches [StageQueueBuilder.REQUIRED_EASY_DAYS]: one long
     * session can pass both directions, but it cannot prove overnight retention.
     */
    val easyDayCount: Int = 0,
    /** Local epoch day of the most recent Easy rating; 0 when there has never been one. */
    val lastEasyDay: Long = 0
)
