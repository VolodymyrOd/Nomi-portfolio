package com.nomi.app.feature.deck.ui.editCard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.model.Card
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class EditCardUiState(
    /** Null until the card has loaded. */
    val card: Card? = null
)

sealed interface EditCardAction {
    data class SaveClicked(
        val word: String,
        val translation: String,
        val transcription: String,
        val description: String,
        val example: String
    ) : EditCardAction

    data object DeleteClicked : EditCardAction
}

sealed interface EditCardEffect {
    /** The card was saved or deleted; either way there is nothing left to edit here. */
    data object Finished : EditCardEffect
}

class EditCardViewModel(
    private val repository: DeckRepository,
    private val analytics: AnalyticsService,
    private val cardId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditCardUiState())
    val uiState: StateFlow<EditCardUiState> = _uiState.asStateFlow()

    private val _effects = Channel<EditCardEffect>(Channel.BUFFERED)
    val effects: Flow<EditCardEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            val card = repository.getCardById(cardId)
            _uiState.update { it.copy(card = card) }
        }
    }

    fun onAction(action: EditCardAction) {
        when (action) {
            is EditCardAction.SaveClicked -> save(action)
            EditCardAction.DeleteClicked -> delete()
        }
    }

    private fun save(form: EditCardAction.SaveClicked) {
        val current = _uiState.value.card
        if (current == null) {
            _effects.trySend(EditCardEffect.Finished)
            return
        }
        analytics.logEvent(AnalyticsEvents.CARD_EDITED)
        viewModelScope.launch {
            repository.updateCard(
                current.copy(
                    word = form.word,
                    translation = form.translation,
                    transcription = form.transcription,
                    description = form.description.ifBlank { null },
                    example = form.example.ifBlank { null }
                )
            )
            _effects.send(EditCardEffect.Finished)
        }
    }

    private fun delete() {
        analytics.logEvent(AnalyticsEvents.CARD_DELETED)
        viewModelScope.launch {
            repository.deleteCard(cardId)
            _effects.send(EditCardEffect.Finished)
        }
    }
}
