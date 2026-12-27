package com.nomi.app.core.domain.usecase

import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.domain.repository.SrsRepository
import com.nomi.app.core.domain.study.StudySessionController
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode

/**
 * Reads everything a study run needs, once. A null deck id is the Home "Study" session:
 * every card still to be studied today, across all decks.
 */
class LoadStudySessionUseCase(
    private val deckRepository: DeckRepository,
    private val srsRepository: SrsRepository,
    private val settings: SettingsRepository
) {
    class StudySessionData(
        /** Null for the mixed session, and for a deck that no longer exists. */
        val deckName: String?,
        val controller: StudySessionController,
        /** The mode the run starts under; see [invoke]. */
        val mode: LearningMode,
        /**
         * Each deck's learning language, keyed by deck id. A mixed session draws from every
         * deck, so the language is a property of the card's deck rather than of the session.
         */
        val deckLanguages: Map<String, Language>,
        val deckNames: Map<String, String>,
        /** Languages of the words actually in this run, for warming up speech. */
        val spokenLanguages: List<Language>
    )

    /**
     * A single-deck run uses that deck's own mode. The mixed session has no single deck, so
     * it starts in Hard whenever *any* deck it draws from runs Hard - or the app-wide default
     * does - since dropping to Simple would silently hide the typing step those decks
     * require. Either way each card's Learned status is resolved from its own deck's mode.
     */
    suspend operator fun invoke(deckId: String?): StudySessionData {
        val cards = if (deckId == null) {
            deckRepository.getCardsToStudyToday()
        } else {
            deckRepository.getCardsForDeck(deckId)
        }
        val states = if (deckId == null) {
            srsRepository.getAllSrsStates()
        } else {
            srsRepository.getSrsStatesForDeck(deckId)
        }

        val decks = deckRepository.getAllDecks()
        val deckModes = decks.associate { it.id to it.learningMode }
        val deckLanguages = decks.associate { it.id to it.learningLanguage }

        // Only the mixed session has anything to order by: in a single-deck run every card
        // shares one mode.
        val hardDeckIds = if (deckId == null) {
            deckModes.filterValues { it.requiresTyping }.keys
                .intersect(cards.mapTo(mutableSetOf()) { it.deckId })
        } else {
            emptySet()
        }
        val mode = when {
            deckId != null -> deckModes[deckId] ?: settings.learningMode
            hardDeckIds.isNotEmpty() || settings.learningMode.requiresTyping -> LearningMode.Hard
            else -> LearningMode.Simple
        }

        return StudySessionData(
            deckName = deckId?.let { id -> decks.firstOrNull { it.id == id }?.name },
            controller = StudySessionController(cards, states, deckModes, hardDeckIds),
            mode = mode,
            deckLanguages = deckLanguages,
            deckNames = decks.associate { it.id to it.name },
            spokenLanguages = cards.mapNotNull { deckLanguages[it.deckId] }.distinct()
        )
    }
}
