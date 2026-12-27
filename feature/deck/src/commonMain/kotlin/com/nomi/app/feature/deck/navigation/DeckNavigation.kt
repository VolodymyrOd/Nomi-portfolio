package com.nomi.app.feature.deck.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.ui.navigation.AppNavKey
import com.nomi.app.feature.deck.ui.addCard.AddCardRoute
import com.nomi.app.feature.deck.ui.addCard.AddCardViewModel
import com.nomi.app.feature.deck.ui.createDeck.CreateDeckRoute
import com.nomi.app.feature.deck.ui.createDeck.CreateDeckViewModel
import com.nomi.app.feature.deck.ui.createDeck.DeckCreationListScreen
import com.nomi.app.feature.deck.ui.deckDetail.DeckDetailRoute
import com.nomi.app.feature.deck.ui.deckDetail.DeckDetailViewModel
import com.nomi.app.feature.deck.ui.editCard.EditCardRoute
import com.nomi.app.feature.deck.ui.editCard.EditCardViewModel
import com.nomi.app.feature.deck.ui.editDeck.EditDeckRoute
import com.nomi.app.feature.deck.ui.editDeck.EditDeckViewModel
import com.nomi.app.feature.deck.ui.generateCards.GenerateCardsRoute
import com.nomi.app.feature.deck.ui.generateCards.GenerateCardsViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val ENTRY_POINT_HOME = "home"
private const val ENTRY_POINT_DECK_DETAIL = "deck_detail"

/**
 * What the deck screens need from the rest of the app. Moves between the feature's own screens
 * go through [navigate]; everything that leaves the feature is a named callback, so this module
 * never has to know which screen is on the other side.
 */
class DeckNavigator(
    val navigate: (AppNavKey) -> Unit,
    val back: () -> Unit,
    val openStudy: (deckId: String) -> Unit,
    /** The new deck replaces the creation flow on the back stack instead of sitting on top of it. */
    val onDeckCreated: (deckId: String) -> Unit,
    val onDeckDeleted: () -> Unit,
    /** Top of the creation funnel, reported by the app shell: the source picked and from where. */
    val onCreationStarted: (method: DeckCreationMethod, entryPoint: String) -> Unit
)

fun EntryProviderScope<NavKey>.deckEntries(navigator: DeckNavigator) {
    deckDetailEntry(navigator)
    createDeckEntries(navigator)
    cardEntries(navigator)

    entry<EditDeckNavKey> { key ->
        EditDeckRoute(
            viewModel = koinViewModel<EditDeckViewModel> { parametersOf(key.deckId) },
            onNavigateBack = navigator.back,
            onDeckDeleted = navigator.onDeckDeleted
        )
    }
}

private fun EntryProviderScope<NavKey>.deckDetailEntry(navigator: DeckNavigator) {
    entry<DeckDetailNavKey> { key ->
        DeckDetailRoute(
            deckId = key.deckId,
            viewModel = koinViewModel<DeckDetailViewModel> { parametersOf(key.deckId) },
            onNavigateBack = navigator.back,
            onNavigateToStudy = navigator.openStudy,
            onNavigateToAddCard = { deckId ->
                navigator.onCreationStarted(DeckCreationMethod.Manual, ENTRY_POINT_DECK_DETAIL)
                navigator.navigate(AddCardNavKey(deckId))
            },
            onNavigateToGenerateCards = { deckId, method ->
                navigator.onCreationStarted(method, ENTRY_POINT_DECK_DETAIL)
                navigator.navigate(GenerateCardsNavKey(deckId, method))
            },
            onNavigateToEditDeck = { navigator.navigate(EditDeckNavKey(it)) },
            onNavigateToEditCard = { deckId, cardId ->
                navigator.navigate(EditCardNavKey(deckId, cardId))
            }
        )
    }
}

private fun EntryProviderScope<NavKey>.createDeckEntries(navigator: DeckNavigator) {
    entry<CreateDeckNavKey> {
        DeckCreationListScreen(
            onNavigateBack = navigator.back,
            onNavigateToMethod = { method ->
                navigator.onCreationStarted(method, ENTRY_POINT_HOME)
                navigator.navigate(CreateDeckSourceNavKey(method))
            }
        )
    }

    entry<CreateDeckSourceNavKey> { key ->
        CreateDeckRoute(
            method = key.method,
            viewModel = koinViewModel<CreateDeckViewModel>(),
            onNavigateBack = navigator.back,
            onDeckCreated = navigator.onDeckCreated
        )
    }
}

private fun EntryProviderScope<NavKey>.cardEntries(navigator: DeckNavigator) {
    entry<AddCardNavKey> { key ->
        AddCardRoute(
            viewModel = koinViewModel<AddCardViewModel> { parametersOf(key.deckId) },
            onNavigateBack = navigator.back
        )
    }

    entry<GenerateCardsNavKey> { key ->
        GenerateCardsRoute(
            method = key.method,
            viewModel = koinViewModel<GenerateCardsViewModel> { parametersOf(key.deckId) },
            onNavigateBack = navigator.back,
            onCardsAdded = navigator.back
        )
    }

    entry<EditCardNavKey> { key ->
        EditCardRoute(
            viewModel = koinViewModel<EditCardViewModel> { parametersOf(key.cardId) },
            onNavigateBack = navigator.back
        )
    }
}
