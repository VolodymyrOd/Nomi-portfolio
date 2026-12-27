package com.nomi.app.feature.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.NomiPillButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.model.Deck
import com.nomi.app.core.ui.notifications.NotificationPermissionGate
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.resources.Res
import com.nomi.app.resources.home_new_deck
import com.nomi.app.resources.home_your_decks
import org.jetbrains.compose.resources.stringResource

/**
 * Home screen.
 * Features: a gradient study hero with greeting + daily progress, and the deck list.
 */
@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onNavigateToDeck: (String) -> Unit,
    onNavigateToStudy: () -> Unit,
    onNavigateToStudyDeck: (String) -> Unit,
    onNavigateToCreateDeck: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotificationPermissionGate(
        shouldPrompt = uiState.shouldPromptForNotifications,
        onPrompted = { viewModel.onAction(HomeAction.NotificationPromptShown) },
        onResult = { viewModel.onAction(HomeAction.NotificationPermissionResult(it)) }
    )

    HomeScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateToDeck = onNavigateToDeck,
        onNavigateToStudy = onNavigateToStudy,
        onNavigateToStudyDeck = onNavigateToStudyDeck,
        onNavigateToCreateDeck = onNavigateToCreateDeck,
        onNavigateToStatistics = onNavigateToStatistics,
        modifier = modifier
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onAction: (HomeAction) -> Unit,
    onNavigateToDeck: (String) -> Unit,
    onNavigateToStudy: () -> Unit,
    onNavigateToStudyDeck: (String) -> Unit,
    onNavigateToCreateDeck: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val decks = uiState.decks
    val archivedDecks = uiState.archivedDecks
    val totalCards = uiState.cardsToReview

    // The archived section is collapsed by default; tapping its header toggles it.
    var archivedExpanded by remember { mutableStateOf(false) }
    // A deck awaiting archive confirmation (set on swipe, cleared on confirm/cancel).
    var deckPendingArchive by remember { mutableStateOf<Deck?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HomeHeader(
            streak = uiState.streakDays,
            onStreakClick = onNavigateToStatistics,
            modifier = Modifier.padding(top = 8.dp, bottom = 14.dp)
        )

        // Lazy so the deck list composes only what is visible: with an eager Column every
        // DeckCard composed in the same frame the screen entered, making the navigation
        // transition's first frame grow with the user's deck count.
        LazyColumn(modifier = modifier.fillMaxSize()) {

            item(key = "hero") {
                HeroStudyCard(
                    cardCount = totalCards,
                    reviewsToday = uiState.reviewsToday,
                    dailyTarget = uiState.dailyTarget,
                    onStudyClick = {
                        // Study every unlearned card across all decks
                        if (totalCards > 0) onNavigateToStudy()
                    }
                )
            }

            // Your decks section
            item(key = "decks-header") {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.home_your_decks),
                        style = MaterialTheme.typography.headlineMedium,
                        color = NomiColors.TextPrimary
                    )
                    NomiPillButton(
                        text = stringResource(Res.string.home_new_deck),
                        onClick = onNavigateToCreateDeck,
                        icon = {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleMedium,
                                color = NomiColors.AccentBlue
                            )
                        }
                    )
                }
            }

            // A user with no active decks gets a call to action in place of the list. Held
            // back until the first DB emission so it can't flash while decks load.
            if (uiState.isLoaded && decks.isEmpty()) {
                item(key = "decks-empty") {
                    EmptyDecksCard(
                        onCreateDeckClick = onNavigateToCreateDeck,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            // Deck list. Keyed on deck id so inserts/deletes move existing cards' state
            // instead of rebinding every row below the change. Swipe either way to archive
            // (confirmed through a dialog).
            items(decks, key = { it.id }) { deck ->
                SwipeableDeckCard(
                    deck = deck,
                    onClick = { onNavigateToDeck(deck.id) },
                    onSwiped = { deckPendingArchive = deck },
                    background = SwipeBackground.Archive,
                    onStudyClick = { onNavigateToStudyDeck(deck.id) },
                    onAddCardsClick = { onNavigateToDeck(deck.id) },
                    modifier = Modifier
                        .animateItem()
                        .padding(top = 12.dp)
                )
            }

            // Archived decks section: a collapsible header shown only when there is at
            // least one archived deck, with the archived decks below it while expanded.
            if (archivedDecks.isNotEmpty()) {
                item(key = "archived-header") {
                    ArchivedDecksHeader(
                        count = archivedDecks.size,
                        expanded = archivedExpanded,
                        onToggle = { archivedExpanded = !archivedExpanded },
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }

                if (archivedExpanded) {
                    items(archivedDecks, key = { it.id }) { deck ->
                        // Swipe restores an archived deck straight away — restoring is
                        // non-destructive, so no confirmation dialog is needed.
                        SwipeableDeckCard(
                            deck = deck,
                            onClick = { onNavigateToDeck(deck.id) },
                            onSwiped = { onAction(HomeAction.DeckUnarchived(deck.id)) },
                            background = SwipeBackground.Restore,
                            modifier = Modifier
                                .animateItem()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }

            // Bottom padding for navigation
            item(key = "bottom-spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    deckPendingArchive?.let { deck ->
        ArchiveDeckDialog(
            deckName = deck.name,
            onConfirm = {
                onAction(HomeAction.DeckArchived(deck.id))
                deckPendingArchive = null
            },
            onDismiss = { deckPendingArchive = null }
        )
    }
}

@Preview
@Composable
private fun HomeScreenLightPreview() {
    NomiPreview {
        HomeScreen(
            uiState = HomeUiState(
                decks = PreviewData.decks,
                archivedDecks = listOf(PreviewData.archivedDeck),
                cardsToReview = 12,
                streakDays = 7,
                reviewsToday = 18,
                isLoaded = true
            ),
            onAction = {},
            onNavigateToDeck = {},
            onNavigateToStudy = {},
            onNavigateToStudyDeck = {},
            onNavigateToCreateDeck = {},
            onNavigateToStatistics = {}
        )
    }
}

@Preview
@Composable
private fun HomeScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        HomeScreen(
            uiState = HomeUiState(
                decks = PreviewData.decks,
                archivedDecks = listOf(PreviewData.archivedDeck),
                cardsToReview = 12,
                streakDays = 7,
                reviewsToday = 18,
                isLoaded = true
            ),
            onAction = {},
            onNavigateToDeck = {},
            onNavigateToStudy = {},
            onNavigateToStudyDeck = {},
            onNavigateToCreateDeck = {},
            onNavigateToStatistics = {}
        )
    }
}
