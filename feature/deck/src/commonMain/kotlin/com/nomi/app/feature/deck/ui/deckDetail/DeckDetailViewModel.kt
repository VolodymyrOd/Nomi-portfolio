package com.nomi.app.feature.deck.ui.deckDetail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logCardStatusChanged
import com.nomi.app.core.analytics.logCardsRemoved
import com.nomi.app.core.analytics.logDeckSortChanged
import com.nomi.app.core.analytics.logImportBlockedOffline
import com.nomi.app.core.common.DispatcherProvider
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.usecase.SetCardStatusUseCase
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardSortOrder
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.sort
import com.nomi.app.core.network.ConnectivityChecker
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DeckDetailUiState(
    val deck: Deck? = null,
    val cards: List<Card> = emptyList(),
    /**
     * Status counts are computed in the ViewModel (single pass, on
     * Dispatchers.Default) instead of three cards.count { } scans in the
     * composable body, which ran on the main thread on every recomposition.
     */
    val learnedCount: Int = 0,
    val learningCount: Int = 0,
    val newCount: Int = 0,
    val pendingRemovedCount: Int = 0,
    val showDeleteConfirmDialog: Boolean = false,
    /**
     * Incremented whenever swiped-away cards are restored. The UI keys each row's
     * swipe state on this so restored rows get a fresh (un-swiped) state instead of
     * restoring the saved dismissed value, which would immediately re-remove them.
     */
    val restoreToken: Int = 0,
    val sortOrder: CardSortOrder = CardSortOrder.Default
)

sealed interface DeckDetailAction {
    data class SortOrderSelected(val order: CardSortOrder) : DeckDetailAction
    data class CardStatusSelected(val card: Card, val status: CardStatus) : DeckDetailAction

    /** Hides the card from the list; nothing is deleted until [RemovalConfirmed]. */
    data class CardSwipedAway(val cardId: String) : DeckDetailAction

    /** Restores every swiped-away card. */
    data object RemovalCancelled : DeckDetailAction
    data object RemovalRequested : DeckDetailAction
    data object RemovalDismissed : DeckDetailAction
    data object RemovalConfirmed : DeckDetailAction

    /** The learner picked a source to generate more cards from. */
    data class GenerateCardsRequested(val method: DeckCreationMethod) : DeckDetailAction
}

sealed interface DeckDetailEffect {
    data class OpenGenerateCards(val method: DeckCreationMethod) : DeckDetailEffect

    /**
     * Every source except manual entry ends in a network call, so an offline learner is turned
     * back here rather than after filling in the generate screen.
     */
    data object GenerationUnavailableOffline : DeckDetailEffect
}

class DeckDetailViewModel(
    private val repository: DeckRepository,
    private val setCardStatusUseCase: SetCardStatusUseCase,
    private val connectivity: ConnectivityChecker,
    private val analytics: AnalyticsService,
    private val dispatchers: DispatcherProvider,
    private val deckId: String
) : ViewModel() {

    /** Inputs that actually affect the visible card list. */
    private data class ListInputs(
        val removedIds: Set<String>,
        val restoreToken: Int,
        val sortOrder: CardSortOrder
    )

    /** Everything heavy, computed off the main thread. */
    private data class Content(
        val deck: Deck?,
        val cards: List<Card>,
        val learned: Int,
        val learning: Int,
        val new: Int,
        val pendingRemoved: Int,
        val restoreToken: Int,
        val sortOrder: CardSortOrder
    )

    /** Cards swiped away in the UI but not yet deleted from the database. */
    private val pendingRemovedIds = MutableStateFlow<Set<String>>(emptySet())
    private val showDeleteConfirmDialog = MutableStateFlow(false)
    private val restoreToken = MutableStateFlow(0)
    private val sortOrder = MutableStateFlow(CardSortOrder.Default)

    private val listInputs = combine(
        pendingRemovedIds,
        restoreToken,
        sortOrder,
        ::ListInputs
    )

    // Heavy pipeline: filter + sort + count in ONE place, off the main thread.
    // The delete-confirmation dialog flag is deliberately NOT part of this combine:
    // previously toggling the dialog re-filtered and re-sorted the whole card list
    // and produced a brand-new List instance, forcing every visible row to
    // recompose just to show a dialog.
    private val content = combine(
        repository.observeDeck(deckId).distinctUntilChanged(),
        repository.observeCardsForDeck(deckId).distinctUntilChanged(),
        listInputs
    ) { deck, cards, inputs ->
        val visible =
            if (inputs.removedIds.isEmpty()) cards
            else cards.filterNot { it.id in inputs.removedIds }

        val sorted = inputs.sortOrder.sort(visible)

        // Single O(n) pass instead of three separate count { } scans.
        var learned = 0
        var learning = 0
        var new = 0
        for (card in sorted) when (card.status) {
            CardStatus.Learned -> learned++
            CardStatus.Learning -> learning++
            CardStatus.New -> new++
        }

        Content(
            deck = deck,
            cards = sorted,
            learned = learned,
            learning = learning,
            new = new,
            pendingRemoved = cards.size - visible.size,
            restoreToken = inputs.restoreToken,
            sortOrder = inputs.sortOrder
        )
    }
        // combine's transform runs in the collector's context — for a ViewModel that is
        // Main. Filtering, sorting and counting the whole card list on every DB or
        // UI-state change is kept off the UI thread so it can't stutter the navigation
        // transition into the deck screen.
        .flowOn(dispatchers.default)

    val uiState: StateFlow<DeckDetailUiState> = combine(
        content,
        showDeleteConfirmDialog
    ) { c, showDialog ->
        DeckDetailUiState(
            deck = c.deck,
            cards = c.cards,
            learnedCount = c.learned,
            learningCount = c.learning,
            newCount = c.new,
            pendingRemovedCount = c.pendingRemoved,
            showDeleteConfirmDialog = showDialog,
            restoreToken = c.restoreToken,
            sortOrder = c.sortOrder
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeckDetailUiState())

    private val _effects = Channel<DeckDetailEffect>(Channel.BUFFERED)
    val effects: Flow<DeckDetailEffect> = _effects.receiveAsFlow()

    fun onAction(action: DeckDetailAction) {
        when (action) {
            is DeckDetailAction.SortOrderSelected -> setSortOrder(action.order)
            is DeckDetailAction.CardStatusSelected -> setCardStatus(action.card, action.status)
            is DeckDetailAction.CardSwipedAway -> removeCard(action.cardId)
            DeckDetailAction.RemovalCancelled -> cancelPendingRemoval()
            DeckDetailAction.RemovalRequested -> showDeleteConfirmDialog.value = true
            DeckDetailAction.RemovalDismissed -> showDeleteConfirmDialog.value = false
            DeckDetailAction.RemovalConfirmed -> confirmPendingRemoval()
            is DeckDetailAction.GenerateCardsRequested -> requestGeneration(action.method)
        }
    }

    private fun requestGeneration(method: DeckCreationMethod) {
        if (connectivity.isOnline()) {
            _effects.trySend(DeckDetailEffect.OpenGenerateCards(method))
        } else {
            // Worth counting on its own: it is real demand the product currently drops, and
            // it is invisible in the creation funnel, where a blocked tap simply never becomes
            // a `deck_created`.
            analytics.logImportBlockedOffline(method)
            _effects.trySend(DeckDetailEffect.GenerationUnavailableOffline)
        }
    }

    /** Changes the ordering of the word list. */
    private fun setSortOrder(order: CardSortOrder) {
        if (order != sortOrder.value) analytics.logDeckSortChanged(order)
        sortOrder.value = order
    }

    /**
     * Sets a word's status by hand, from the status badge in the list. Not a review: no
     * review log is written, so the streak and the daily target are untouched.
     *
     * Nothing is kept in [DeckDetailUiState] — the list re-emits from Room once the card's status
     * snapshot changes.
     */
    private fun setCardStatus(card: Card, status: CardStatus) {
        if (card.status == status) return
        analytics.logCardStatusChanged(from = card.status, to = status)
        viewModelScope.launch {
            setCardStatusUseCase(card, status)
        }
    }

    private fun removeCard(cardId: String) {
        pendingRemovedIds.value += cardId
    }

    /** Restores every swiped-away card. */
    private fun cancelPendingRemoval() {
        // Bump the restore token BEFORE clearing the removed set. Otherwise a restored
        // row re-enters composition with the old token, rememberSaveable restores its
        // stale "dismissed" swipe state, and the LaunchedEffect re-removes it — which is
        // why Cancel used to require two taps to take effect.
        restoreToken.value += 1
        pendingRemovedIds.value = emptySet()
    }

    /** Permanently deletes the swiped-away cards and archives their words. */
    private fun confirmPendingRemoval() {
        showDeleteConfirmDialog.value = false
        val ids = pendingRemovedIds.value
        if (ids.isEmpty()) return
        analytics.logCardsRemoved(ids.size)
        viewModelScope.launch {
            // NOTE: getCardsForDeck / deleteCardsAndArchiveWords must be suspend
            // functions that internally switch to the repository's ioDispatcher
            // (withContext(ioDispatcher) { queries... }). viewModelScope launches on
            // Main — a blocking executeAsList here would freeze the UI.
            val cards = repository.getCardsForDeck(deckId).filter { it.id in ids }
            repository.deleteCardsAndArchiveWords(cards)
            pendingRemovedIds.value = emptySet()
        }
    }
}
