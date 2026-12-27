package com.nomi.app.core.model

import com.nomi.app.core.model.Card

/**
 * One queue entry of a study session: a card shown with a specific side on the
 * front. The same card can appear twice in a cards-stage queue — once per
 * direction — so the pair, not the card id, identifies an entry.
 */
data class StudyItem(
    val card: Card,
    val front: ResolvedCardFront
) {
    /** Stable identity of this card+direction pair (e.g. for reveal state and ordering). */
    val key: String get() = "${card.id}:${front.name}"
}
