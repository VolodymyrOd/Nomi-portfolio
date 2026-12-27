package com.nomi.app.feature.deck.ui.createDeck

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.ai.GeneratedCard
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.analyticsErrorType
import com.nomi.app.core.analytics.analyticsValue
import com.nomi.app.core.analytics.logCardsGenerated
import com.nomi.app.core.analytics.logDeckCreated
import com.nomi.app.core.analytics.logDeckCreationFailed
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.ImportResult
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.ui.resources.messageResource
import com.nomi.app.feature.deck.domain.CardSource
import com.nomi.app.feature.deck.domain.GenerateCardsUseCase
import com.nomi.app.resources.Res
import com.nomi.app.resources.create_deck_error_fallback
import com.nomi.app.resources.create_deck_untitled_import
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
data class CreateDeckUiState(
    /** Deck languages default to the learner's saved profile preferences. */
    val defaultLearningLanguage: Language,
    val defaultNativeLanguage: Language,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null
)

sealed interface CreateDeckAction {
    /**
     * The learner pressed the create button. [source] is null for the methods that generate
     * nothing up front (manual entry, file import) - the one path that works offline.
     */
    class Submit(
        val method: DeckCreationMethod,
        val name: String,
        val learningLanguage: Language,
        val nativeLanguage: Language,
        val level: LanguageLevel,
        val source: CardSource?,
        val skipKnownWords: Boolean
    ) : CreateDeckAction
}

sealed interface CreateDeckEffect {
    /** [result] is null when nothing was generated, so there is no summary to show. */
    class DeckCreated(val deckId: String, val result: ImportResult?) : CreateDeckEffect
}

@OptIn(ExperimentalUuidApi::class)
class CreateDeckViewModel(
    private val repository: DeckRepository,
    private val generateCards: GenerateCardsUseCase,
    settings: SettingsRepository,
    private val analytics: AnalyticsService
) : ViewModel() {

    /** A new deck's learning mode is the app-wide default at the moment it is created. */
    private val defaultLearningMode: LearningMode = settings.learningMode

    private val _uiState = MutableStateFlow(
        CreateDeckUiState(
            defaultLearningLanguage = settings.learningLanguage,
            defaultNativeLanguage = settings.nativeLanguage
        )
    )
    val uiState: StateFlow<CreateDeckUiState> = _uiState.asStateFlow()

    private val _effects = Channel<CreateDeckEffect>(Channel.BUFFERED)
    val effects: Flow<CreateDeckEffect> = _effects.receiveAsFlow()

    fun onAction(action: CreateDeckAction) {
        when (action) {
            is CreateDeckAction.Submit -> submit(action)
        }
    }

    /**
     * Runs in [viewModelScope] so navigating within the screen can't cancel the write.
     */
    private fun submit(form: CreateDeckAction.Submit) {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true, errorMessage = null) }
        viewModelScope.launch {
            val startedAt = currentTimeMillis()
            val content = if (form.source == null) {
                DeckContent(form.name, emptyList(), skipped = 0)
            } else {
                generate(form, form.source)
            }
            if (content != null) save(form, content, startedAt)
            _uiState.update { it.copy(isProcessing = false) }
        }
    }

    /** Returns null after reporting the failure to the learner and to analytics. */
    private suspend fun generate(form: CreateDeckAction.Submit, source: CardSource): DeckContent? {
        val request = GenerateCardsUseCase.Request(
            source = source,
            deckName = form.name,
            fallbackName = { getString(Res.string.create_deck_untitled_import) },
            learningLanguage = form.learningLanguage,
            nativeLanguage = form.nativeLanguage,
            level = form.level,
            skipKnownWords = form.skipKnownWords
        )
        return when (val result = generateCards(request)) {
            is GenerateCardsUseCase.Result.Success ->
                DeckContent(result.deckName, result.cards, result.skipped)

            GenerateCardsUseCase.Result.Offline -> {
                showError(getString(Res.string.error_network))
                null
            }

            is GenerateCardsUseCase.Result.ImportFailed -> {
                // Import failures are expected (dead link, captionless video, scanned PDF) and
                // carry their own reason, so they get a specific, translated message.
                analytics.logDeckCreationFailed(form.method, result.error.analyticsValue())
                showError(getString(result.error.messageResource()))
                null
            }

            is GenerateCardsUseCase.Result.GenerationFailed -> {
                analytics.logDeckCreationFailed(form.method, result.errorType)
                showError(result.message ?: getString(Res.string.create_deck_error_fallback))
                null
            }
        }
    }

    /** Writes the deck and its cards atomically, then reports the outcome. */
    private suspend fun save(form: CreateDeckAction.Submit, content: DeckContent, startedAt: Long) {
        val deckId = Uuid.random().toString()
        val cards = content.cards.map { it.toCard(deckId) }
        runSuspendCatching {
            // Read before the write, so "was this the learner's very first deck" stays true
            // even though the event is only reported once the deck exists.
            val isFirstDeck = repository.getAllDecks().isEmpty()
            repository.createDeckWithCards(
                Deck(
                    id = deckId,
                    name = content.name,
                    cardsToReview = 0,
                    totalCards = 0,
                    progressPercent = 0,
                    sourceType = form.method.deckSource(),
                    learningLanguage = form.learningLanguage,
                    nativeLanguage = form.nativeLanguage,
                    learningMode = defaultLearningMode
                ),
                cards
            )
            isFirstDeck
        }.onSuccess { isFirstDeck ->
            // Empty decks (manual, file) generate nothing, so reporting a generation for them
            // would dilute the added/skipped averages the dedup dialog is judged by.
            if (form.source != null) {
                analytics.logCardsGenerated(
                    method = form.method,
                    added = cards.size,
                    skipped = content.skipped,
                    durationMs = currentTimeMillis() - startedAt
                )
            }
            analytics.logDeckCreated(
                method = form.method,
                cardCount = cards.size,
                isFirstDeck = isFirstDeck
            )
            val summary = ImportResult(added = cards.size, skipped = content.skipped)
            _effects.send(CreateDeckEffect.DeckCreated(deckId, summary.takeIf { form.source != null }))
        }.onFailure { e ->
            analytics.logDeckCreationFailed(form.method, e.analyticsErrorType())
            showError(e.message ?: getString(Res.string.create_deck_error_fallback))
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    /** A deck ready to be written: its final name (possibly taken from the source) and words. */
    private class DeckContent(val name: String, val cards: List<GeneratedCard>, val skipped: Int)

    private fun GeneratedCard.toCard(deckId: String) = Card(
        id = Uuid.random().toString(),
        deckId = deckId,
        word = word,
        transcription = transcription,
        description = description,
        example = example,
        translation = translation
    )

    private fun DeckCreationMethod.deckSource(): DeckSource = when (this) {
        DeckCreationMethod.AI -> DeckSource.AIGenerated
        DeckCreationMethod.Photo -> DeckSource.PhotoImport
        DeckCreationMethod.Text -> DeckSource.TextImport
        DeckCreationMethod.Url -> DeckSource.UrlImport
        DeckCreationMethod.YouTube -> DeckSource.YouTube
        DeckCreationMethod.Pdf -> DeckSource.PdfImport
        DeckCreationMethod.File -> DeckSource.FileImport
        DeckCreationMethod.Manual -> DeckSource.Manual
    }
}
