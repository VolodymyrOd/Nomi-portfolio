package com.nomi.app.core.domain.study

import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.StudyItem

/**
 * Immutable state of one stage run: the queue of card+direction items, the
 * position in it, and how many answers were given. Persistence of the rating
 * happens separately through SrsRepository.recordReview.
 */
data class StudySession(
    val items: List<StudyItem> = emptyList(),
    val currentIndex: Int = 0,
    val cardsStudied: Int = 0
) {
    val currentItem: StudyItem? get() = items.getOrNull(currentIndex)
    val totalCards: Int get() = items.size
    val remainingCards: Int get() = (totalCards - currentIndex).coerceAtLeast(0)

    fun rate(rating: CardRating): StudySession = if (currentItem == null) this else when (rating) {
        // "Again" re-queues the current item at the end for another pass.
        CardRating.Again -> copy(
            items = items.toMutableList().also { it.add(it.removeAt(currentIndex)) },
            cardsStudied = cardsStudied + 1
        )
        CardRating.Good, CardRating.Easy -> copy(
            currentIndex = currentIndex + 1,
            cardsStudied = cardsStudied + 1
        )
    }
}
