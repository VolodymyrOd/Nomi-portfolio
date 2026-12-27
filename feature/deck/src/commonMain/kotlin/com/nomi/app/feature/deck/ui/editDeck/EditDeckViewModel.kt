package com.nomi.app.feature.deck.ui.editDeck

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.analytics.logLearningModeChanged
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.usecase.ChangeDeckLearningModeUseCase
import com.nomi.app.core.domain.usecase.ResetProgressUseCase
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class EditDeckUiState(
    /** Null until the deck has loaded. */
    val deck: Deck? = null,
    /** False while loading and for a deck nobody has studied yet - nothing to reset. */
    val hasProgress: Boolean = false
)

sealed interface EditDeckAction {
    data class SaveClicked(
        val name: String,
        val learningLanguage: Language,
        val nativeLanguage: Language,
        val learningMode: LearningMode
    ) : EditDeckAction

    data object ResetProgressConfirmed : EditDeckAction
    data object DeleteConfirmed : EditDeckAction
}

sealed interface EditDeckEffect {
    /** Saved or reset: the deck still exists, go back to it. */
    data object Finished : EditDeckEffect
    data object Deleted : EditDeckEffect
}

class EditDeckViewModel(
    private val repository: DeckRepository,
    private val analytics: AnalyticsService,
    private val resetProgress: ResetProgressUseCase,
    private val changeLearningMode: ChangeDeckLearningModeUseCase,
    private val deckId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditDeckUiState())
    val uiState: StateFlow<EditDeckUiState> = _uiState.asStateFlow()

    private val _effects = Channel<EditDeckEffect>(Channel.BUFFERED)
    val effects: Flow<EditDeckEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            _uiState.value = EditDeckUiState(
                deck = repository.getDeckById(deckId),
                hasProgress = repository.hasProgress(deckId)
            )
        }
    }

    fun onAction(action: EditDeckAction) {
        when (action) {
            is EditDeckAction.SaveClicked -> save(action)
            EditDeckAction.ResetProgressConfirmed -> resetDeckProgress()
            EditDeckAction.DeleteConfirmed -> delete()
        }
    }

    private fun save(form: EditDeckAction.SaveClicked) {
        val current = _uiState.value.deck
        if (current == null) {
            _effects.trySend(EditDeckEffect.Finished)
            return
        }
        analytics.logEvent(AnalyticsEvents.DECK_EDITED)
        val modeChanged = form.learningMode != current.learningMode
        if (modeChanged) {
            analytics.logLearningModeChanged(
                from = current.learningMode,
                to = form.learningMode,
                scope = "edit_deck"
            )
        }
        viewModelScope.launch {
            repository.updateDeck(
                current.copy(
                    name = form.name,
                    learningLanguage = form.learningLanguage,
                    nativeLanguage = form.nativeLanguage
                )
            )
            // Mode is a separate write: it recomputes this deck's Learned/progress figures,
            // so only touch it when it actually changed.
            if (modeChanged) changeLearningMode(deckId, form.learningMode)
            _effects.send(EditDeckEffect.Finished)
        }
    }

    /**
     * Puts every word of the deck back to New. Review history is kept, so the learner's
     * statistics and streak survive starting the deck over.
     */
    private fun resetDeckProgress() {
        analytics.logEvent(AnalyticsEvents.DECK_PROGRESS_RESET)
        viewModelScope.launch {
            resetProgress.deck(deckId)
            _uiState.update { it.copy(hasProgress = false) }
            _effects.send(EditDeckEffect.Finished)
        }
    }

    private fun delete() {
        analytics.logEvent(AnalyticsEvents.DECK_DELETED)
        viewModelScope.launch {
            repository.deleteDeck(deckId)
            _effects.send(EditDeckEffect.Deleted)
        }
    }
}
