package com.nomi.app.feature.deck.ui.generateCards

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logCardsGenerated
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.ImportResult
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.resources.messageResource
import com.nomi.app.feature.deck.domain.CardSource
import com.nomi.app.feature.deck.domain.GenerateCardsUseCase
import com.nomi.app.resources.Res
import com.nomi.app.resources.create_deck_error_fallback
import com.nomi.app.resources.error_network
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Immutable
data class GenerateCardsUiState(
    /** The target deck; drives which languages generation runs against. Null until loaded. */
    val deck: Deck? = null,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,
    /**
     * Summary of the last run, shown until the learner dismisses it - leaving the screen right
     * away would hide how many of the generated words were actually new.
     */
    val importResult: ImportResult? = null
)

sealed interface GenerateCardsAction {
    class Submit(
        val source: CardSource,
        val level: LanguageLevel,
        val skipKnownWords: Boolean
    ) : GenerateCardsAction
}

/**
 * Generates cards from any supported source (AI, photo, pasted text, web page, YouTube captions,
 * PDF) and appends them to an existing deck. The deck's own name and languages are reused, so
 * the learner only picks the difficulty/word count or supplies the source.
 */
@OptIn(ExperimentalUuidApi::class)
class GenerateCardsViewModel(
    private val repository: DeckRepository,
    private val generateCards: GenerateCardsUseCase,
    private val analytics: AnalyticsService,
    private val deckId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(GenerateCardsUiState())
    val uiState: StateFlow<GenerateCardsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val deck = repository.getDeckById(deckId)
            _uiState.update { it.copy(deck = deck) }
        }
    }

    fun onAction(action: GenerateCardsAction) {
        when (action) {
            is GenerateCardsAction.Submit -> submit(action)
        }
    }

    /** Runs in [viewModelScope] so navigating away can't cancel the write. */
    private fun submit(form: GenerateCardsAction.Submit) {
        val deck = _uiState.value.deck ?: return
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true, errorMessage = null) }
        viewModelScope.launch {
            val startedAt = currentTimeMillis()
            // The deck is already named, so a source's own title is never needed as a fallback.
            val request = GenerateCardsUseCase.Request(
                source = form.source,
                deckName = deck.name,
                fallbackName = { deck.name },
                learningLanguage = deck.learningLanguage,
                nativeLanguage = deck.nativeLanguage,
                level = form.level,
                skipKnownWords = form.skipKnownWords
            )
            when (val result = generateCards(request)) {
                is GenerateCardsUseCase.Result.Success -> save(form, result, startedAt)

                GenerateCardsUseCase.Result.Offline ->
                    showError(getString(Res.string.error_network))

                is GenerateCardsUseCase.Result.ImportFailed ->
                    showError(getString(result.error.messageResource()))

                is GenerateCardsUseCase.Result.GenerationFailed ->
                    showError(result.message ?: getString(Res.string.create_deck_error_fallback))
            }
            _uiState.update { it.copy(isProcessing = false) }
        }
    }

    private suspend fun save(
        form: GenerateCardsAction.Submit,
        result: GenerateCardsUseCase.Result.Success,
        startedAt: Long
    ) {
        val cards = result.cards.map { generated ->
            Card(
                id = Uuid.random().toString(),
                deckId = deckId,
                word = generated.word,
                transcription = generated.transcription,
                description = generated.description,
                example = generated.example,
                translation = generated.translation
            )
        }
        runSuspendCatching { repository.insertCards(cards) }
            .onSuccess {
                analytics.logCardsGenerated(
                    method = form.source.method,
                    added = cards.size,
                    skipped = result.skipped,
                    durationMs = currentTimeMillis() - startedAt
                )
                val summary = ImportResult(added = cards.size, skipped = result.skipped)
                _uiState.update { it.copy(importResult = summary) }
            }
            .onFailure { e ->
                showError(e.message ?: getString(Res.string.create_deck_error_fallback))
            }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }
}
