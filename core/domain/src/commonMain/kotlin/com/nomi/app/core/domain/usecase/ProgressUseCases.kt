package com.nomi.app.core.domain.usecase

import com.nomi.app.core.domain.gateway.WidgetRefresher
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.LearningMode

// The home-screen widget shows the due count and the streak, so every write that can move
// either number has to refresh it. These use cases are the only place that rule lives:
// ViewModels call them instead of pairing a repository write with a widget call by hand.

/** A practice (quiz) answer: counts toward streak and activity, never toward SRS progress. */
class RecordPracticeAnswerUseCase(
    private val srsRepository: SrsRepository,
    private val widget: WidgetRefresher
) {
    suspend operator fun invoke(card: Card, rating: CardRating) {
        srsRepository.recordPracticeAnswer(card, rating)
        widget.refresh()
    }
}

/** Sets a word's status by hand from the deck's word list. Not a review: no log is written. */
class SetCardStatusUseCase(
    private val srsRepository: SrsRepository,
    private val widget: WidgetRefresher
) {
    suspend operator fun invoke(card: Card, status: CardStatus) {
        if (card.status == status) return
        srsRepository.setCardStatusManually(card, status)
        widget.refresh()
    }
}

/** Switches one deck's learning mode, which recomputes which of its words count as Learned. */
class ChangeDeckLearningModeUseCase(
    private val deckRepository: DeckRepository,
    private val widget: WidgetRefresher
) {
    suspend operator fun invoke(deckId: String, mode: LearningMode) {
        deckRepository.setDeckLearningMode(deckId, mode)
        widget.refresh()
    }
}

/**
 * Starts learning over: every word goes back to New. Review history is kept, so statistics
 * and the streak survive.
 */
class ResetProgressUseCase(
    private val deckRepository: DeckRepository,
    private val widget: WidgetRefresher
) {
    suspend fun deck(deckId: String) {
        deckRepository.resetDeckProgress(deckId)
        widget.refresh()
    }

    suspend fun everything() {
        deckRepository.resetAllProgress()
        widget.refresh()
    }
}
