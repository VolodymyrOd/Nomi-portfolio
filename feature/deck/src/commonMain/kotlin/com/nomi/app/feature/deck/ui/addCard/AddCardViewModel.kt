package com.nomi.app.feature.deck.ui.addCard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.feature.deck.domain.AutofillCardUseCase
import com.nomi.app.resources.Res
import com.nomi.app.resources.addcard_ai_error_empty
import com.nomi.app.resources.create_deck_error_fallback
import com.nomi.app.resources.error_network
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Immutable
data class AddCardUiState(
    /** The target deck; supplies the language pair the AI fill generates against. */
    val deck: Deck? = null,
    val word: String = "",
    val transcription: String = "",
    val translation: String = "",
    val description: String = "",
    val example: String = "",
    val isGenerating: Boolean = false,
    val errorMessage: String? = null
) {
    val hasWord: Boolean get() = word.isNotBlank()

    /** A card needs the word plus at least one thing that explains it. */
    val hasExtra: Boolean get() = translation.isNotBlank() || description.isNotBlank()
    val isValid: Boolean get() = hasWord && hasExtra
    val canAutofill: Boolean get() = hasWord && !isGenerating && deck != null
}

sealed interface AddCardAction {
    data class WordChanged(val value: String) : AddCardAction
    data class TranscriptionChanged(val value: String) : AddCardAction
    data class TranslationChanged(val value: String) : AddCardAction
    data class DescriptionChanged(val value: String) : AddCardAction
    data class ExampleChanged(val value: String) : AddCardAction
    data object AutofillClicked : AddCardAction
    data object AddClicked : AddCardAction
}

sealed interface AddCardEffect {
    data object CardAdded : AddCardEffect
}

@OptIn(ExperimentalUuidApi::class)
class AddCardViewModel(
    private val repository: DeckRepository,
    private val autofillCard: AutofillCardUseCase,
    private val analytics: AnalyticsService,
    private val deckId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddCardUiState())
    val uiState: StateFlow<AddCardUiState> = _uiState.asStateFlow()

    private val _effects = Channel<AddCardEffect>(Channel.BUFFERED)
    val effects: Flow<AddCardEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            val deck = repository.getDeckById(deckId)
            _uiState.update { it.copy(deck = deck) }
        }
    }

    fun onAction(action: AddCardAction) {
        when (action) {
            is AddCardAction.WordChanged -> _uiState.update { it.copy(word = action.value) }
            is AddCardAction.TranscriptionChanged -> _uiState.update { it.copy(transcription = action.value) }
            is AddCardAction.TranslationChanged -> _uiState.update { it.copy(translation = action.value) }
            is AddCardAction.DescriptionChanged -> _uiState.update { it.copy(description = action.value) }
            is AddCardAction.ExampleChanged -> _uiState.update { it.copy(example = action.value) }
            AddCardAction.AutofillClicked -> autofill()
            AddCardAction.AddClicked -> addCard()
        }
    }

    private fun autofill() {
        val state = _uiState.value
        val deck = state.deck ?: return
        val word = state.word.trim()
        if (word.isBlank() || state.isGenerating) return
        _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = autofillCard(word, deck)) {
                is AutofillCardUseCase.Result.Filled -> _uiState.update {
                    // The typed word is left as-is on purpose: only the fields the learner
                    // would otherwise fill by hand are replaced. Each value is clipped to the
                    // field's own limit, which typing enforces but a programmatic fill would
                    // otherwise walk straight past.
                    it.copy(
                        transcription = result.card.transcription.orEmpty().take(InputLimits.SHORT_TEXT_MAX_LENGTH),
                        translation = result.card.translation.take(InputLimits.SHORT_TEXT_MAX_LENGTH),
                        description = result.card.description.take(InputLimits.LONG_TEXT_MAX_LENGTH),
                        example = result.card.example.orEmpty().take(InputLimits.LONG_TEXT_MAX_LENGTH)
                    )
                }

                AutofillCardUseCase.Result.Empty ->
                    showError(getString(Res.string.addcard_ai_error_empty))

                AutofillCardUseCase.Result.Offline ->
                    showError(getString(Res.string.error_network))

                is AutofillCardUseCase.Result.Failed ->
                    showError(result.message ?: getString(Res.string.create_deck_error_fallback))
            }
            _uiState.update { it.copy(isGenerating = false) }
        }
    }

    private fun addCard() {
        val state = _uiState.value
        if (!state.isValid || state.isGenerating) return
        analytics.logEvent(AnalyticsEvents.CARD_ADDED_MANUALLY)
        viewModelScope.launch {
            repository.insertCard(
                Card(
                    id = Uuid.random().toString(),
                    deckId = deckId,
                    word = state.word,
                    transcription = state.transcription.ifBlank { null },
                    translation = state.translation,
                    description = state.description.ifBlank { null },
                    example = state.example.ifBlank { null },
                    pictureUrl = null,
                    notes = null,
                    status = CardStatus.New
                )
            )
            _effects.send(AddCardEffect.CardAdded)
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }
}
