package com.nomi.app.feature.deck.ui.deckDetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.NomiIconButton
import com.nomi.app.core.designsystem.components.NomiToast
import com.nomi.app.core.designsystem.components.NomiTopBar
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.showsTranscription
import com.nomi.app.core.ui.components.CardStatusPickerDialog
import com.nomi.app.core.ui.components.SortPickerDialog
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.resources.Res
import com.nomi.app.resources.card_status_learned
import com.nomi.app.resources.card_status_learning
import com.nomi.app.resources.card_status_new
import com.nomi.app.resources.deck_detail_sort_title
import com.nomi.app.resources.deck_detail_status_dialog_title
import com.nomi.app.resources.error_network
import org.jetbrains.compose.resources.stringResource

/**
 * Deck detail screen showing word list and mastery progress
 */
@Composable
fun DeckDetailRoute(
    deckId: String,
    viewModel: DeckDetailViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToStudy: (String) -> Unit,
    onNavigateToAddCard: (String) -> Unit,
    onNavigateToGenerateCards: (String, DeckCreationMethod) -> Unit,
    onNavigateToEditDeck: (String) -> Unit,
    onNavigateToEditCard: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val offlineMessage = stringResource(Res.string.error_network)
    var toastMessage by remember { mutableStateOf<String?>(null) }
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is DeckDetailEffect.OpenGenerateCards -> onNavigateToGenerateCards(deckId, effect.method)
            DeckDetailEffect.GenerationUnavailableOffline -> toastMessage = offlineMessage
        }
    }

    DeckDetailScreen(
        deckId = deckId,
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onNavigateToStudy = onNavigateToStudy,
        onNavigateToAddCard = onNavigateToAddCard,
        onNavigateToEditDeck = onNavigateToEditDeck,
        onNavigateToEditCard = onNavigateToEditCard,
        modifier = modifier,
        toastMessage = toastMessage,
        onToastDismiss = { toastMessage = null }
    )
}

@Composable
fun DeckDetailScreen(
    deckId: String,
    uiState: DeckDetailUiState,
    onAction: (DeckDetailAction) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToStudy: (String) -> Unit,
    onNavigateToAddCard: (String) -> Unit,
    onNavigateToEditDeck: (String) -> Unit,
    onNavigateToEditCard: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    toastMessage: String? = null,
    onToastDismiss: () -> Unit = {}
) {
    val deck = uiState.deck
    val cards = uiState.cards

    // Archived decks are read-only: no deck/card editing and no adding new cards.
    val isArchived = deck?.isArchived == true

    // One deck, one language, so this is resolved once rather than per row.
    val showTranscription = deck?.learningLanguage?.showsTranscription == true

    // Status counts come precomputed from the ViewModel (single pass on
    // Dispatchers.Default) instead of three cards.count { } scans here, which ran
    // on the main thread on every recomposition of the screen.

    // Resolved once here rather than per row: stringResource is a non-trivial lookup
    // (it can build a fresh AssetManager), and calling it inside the list item ran it
    // once per card — dozens of AssetManager creations in a single layout pass on entry.
    val newLabel = stringResource(Res.string.card_status_new)
    val learningLabel = stringResource(Res.string.card_status_learning)
    val learnedLabel = stringResource(Res.string.card_status_learned)
    val statusLabels = remember(newLabel, learningLabel, learnedLabel) {
        mapOf(
            CardStatus.New to newLabel,
            CardStatus.Learning to learningLabel,
            CardStatus.Learned to learnedLabel
        )
    }

    var showSortDialog by remember { mutableStateOf(false) }

    // The card whose status picker is open, or null. Screen-local on purpose: keeping it
    // out of the ViewModel's combine means opening the dialog can't re-sort the list and
    // recompose every row (see DeckDetailViewModel).
    var statusPickerCard by remember { mutableStateOf<Card?>(null) }

    val onGenerateCardsRequested: (String, DeckCreationMethod) -> Unit = { _, creationMethod ->
        onAction(DeckDetailAction.GenerateCardsRequested(creationMethod))
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fixed top bar
            NomiTopBar(
                title = deck?.name ?: "",
                onBackClick = onNavigateBack,
                centerTitle = true,
                actions = {
                    // Kept for archived decks too: EditDeckScreen is the entry point
                    // for deleting a deck (its other fields are read-only when archived).
                    NomiIconButton(
                        icon = "✏️",
                        onClick = { onNavigateToEditDeck(deckId) }
                    )
                },
                modifier = Modifier.padding(bottom = 4.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                if (isArchived) {
                    item {
                        ArchivedBanner(
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .padding(top = 4.dp, bottom = 12.dp)
                        )
                    }
                }

                deck?.let {
                    item {
                        DeckDetailHeader(
                            deckId = deckId,
                            deck = deck,
                            cardsCount = cards.size,
                            learnedCount = uiState.learnedCount,
                            learningCount = uiState.learningCount,
                            newCount = uiState.newCount,
                            isArchived = isArchived,
                            onNavigateToAddCard = onNavigateToAddCard,
                            onNavigateToGenerateCards = onGenerateCardsRequested,
                            onSortClick = { showSortDialog = true }
                        )
                    }
                }

                if (deck != null && cards.isEmpty()) {
                    item {
                        EmptyCardsMessage()
                    }
                }

                items(
                    items = cards,
                    key = { it.id },
                    // Single contentType lets LazyColumn reuse row slots during fast
                    // scroll and item prefetch instead of composing each row from
                    // scratch.
                    contentType = { "card" }
                ) { card ->
                    SwipeableWordListItem(
                        card = card,
                        statusLabel = statusLabels[card.status].orEmpty(),
                        showTranscription = showTranscription,
                        restoreToken = uiState.restoreToken,
                        isArchived = isArchived,
                        onEditClick = { onNavigateToEditCard(deckId, card.id) },
                        onStatusClick = { statusPickerCard = card },
                        onRemove = { onAction(DeckDetailAction.CardSwipedAway(card.id)) },
                        modifier = Modifier
                            // Keep the placement (reorder) animation for sorting and
                            // removal, but drop fade-in/fade-out: the list goes from
                            // empty to N items on first data emission — right in the
                            // middle of the navigation transition — and animating a
                            // fade on every row at once was a big part of the entry
                            // jank.
                            .animateItem(fadeInSpec = null, fadeOutSpec = null)
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 8.dp)
                    )
                }

                item { Spacer(Modifier.height(40.dp)) }
            }
        }

        // Sticky bottom area: pending-removal banner and study button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.pendingRemovedCount > 0) {
                RemovedWordsBanner(
                    count = uiState.pendingRemovedCount,
                    onCancel = { onAction(DeckDetailAction.RemovalCancelled) },
                    onDelete = { onAction(DeckDetailAction.RemovalRequested) }
                )
            }
            if ((deck?.cardsToReview ?: 0) > 0) {
                StudyButton(
                    count = deck?.cardsToReview ?: 0,
                    onClick = { onNavigateToStudy(deckId) }
                )
            }
        }

        NomiToast(message = toastMessage, onDismiss = onToastDismiss)
    }

    if (uiState.showDeleteConfirmDialog) {
        DeleteWordsDialog(
            count = uiState.pendingRemovedCount,
            onConfirm = { onAction(DeckDetailAction.RemovalConfirmed) },
            onDismiss = { onAction(DeckDetailAction.RemovalDismissed) }
        )
    }

    statusPickerCard?.let { card ->
        CardStatusPickerDialog(
            title = stringResource(Res.string.deck_detail_status_dialog_title),
            word = card.word,
            selectedStatus = card.status,
            onStatusSelected = { status ->
                onAction(DeckDetailAction.CardStatusSelected(card, status))
                statusPickerCard = null
            },
            onDismiss = { statusPickerCard = null }
        )
    }

    if (showSortDialog) {
        SortPickerDialog(
            title = stringResource(Res.string.deck_detail_sort_title),
            selectedOrder = uiState.sortOrder,
            onSortSelected = {
                onAction(DeckDetailAction.SortOrderSelected(it))
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false }
        )
    }
}

@Preview
@Composable
private fun DeckDetailScreenLightPreview() {
    NomiPreview {
        DeckDetailScreen(
            deckId = PreviewData.deck.id,
            uiState = DeckDetailUiState(
                deck = PreviewData.deck,
                cards = PreviewData.cards,
                learnedCount = 1,
                learningCount = 1,
                newCount = 1
            ),
            onAction = {},
            onNavigateBack = {},
            onNavigateToStudy = {},
            onNavigateToAddCard = {},
            onNavigateToEditDeck = {},
            onNavigateToEditCard = { _, _ -> }
        )
    }
}

@Preview
@Composable
private fun DeckDetailScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        DeckDetailScreen(
            deckId = PreviewData.deck.id,
            uiState = DeckDetailUiState(
                deck = PreviewData.deck,
                cards = PreviewData.cards,
                learnedCount = 1,
                learningCount = 1,
                newCount = 1
            ),
            onAction = {},
            onNavigateBack = {},
            onNavigateToStudy = {},
            onNavigateToAddCard = {},
            onNavigateToEditDeck = {},
            onNavigateToEditCard = { _, _ -> }
        )
    }
}
