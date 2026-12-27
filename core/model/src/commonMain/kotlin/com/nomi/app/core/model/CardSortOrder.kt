package com.nomi.app.core.model

/**
 * Ordering options for the word list on the deck detail screen.
 */
enum class CardSortOrder {
    /** Original order as returned by the database (recently added first). */
    Default,

    /** By word, A → Z. */
    Alphabetical,

    /** By word, Z → A. */
    AlphabeticalDesc,

    /** Grouped by learning status: New → Learning → Learned. */
    Status
}

/**
 * Returns [cards] ordered according to this sort order. [Default] preserves the
 * incoming order.
 */
fun CardSortOrder.sort(cards: List<Card>): List<Card> = when (this) {
    CardSortOrder.Default -> cards
    CardSortOrder.Alphabetical -> cards.sortedBy { it.word.lowercase() }
    CardSortOrder.AlphabeticalDesc -> cards.sortedByDescending { it.word.lowercase() }
    CardSortOrder.Status -> cards.sortedBy { it.status.ordinal }
}
