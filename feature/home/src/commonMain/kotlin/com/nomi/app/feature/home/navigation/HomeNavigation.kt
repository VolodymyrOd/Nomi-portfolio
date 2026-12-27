package com.nomi.app.feature.home.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.nomi.app.feature.home.ui.HomeRoute
import com.nomi.app.feature.home.ui.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.homeEntries(
    onNavigateToDeck: (deckId: String) -> Unit,
    onNavigateToStudy: (deckId: String?) -> Unit,
    onNavigateToCreateDeck: () -> Unit,
    onNavigateToStatistics: () -> Unit
) {
    entry<HomeNavKey> {
        HomeRoute(
            viewModel = koinViewModel<HomeViewModel>(),
            onNavigateToDeck = onNavigateToDeck,
            // No deckId: study all unlearned cards across every deck
            onNavigateToStudy = { onNavigateToStudy(null) },
            // Study just this deck, straight from its card
            onNavigateToStudyDeck = { onNavigateToStudy(it) },
            onNavigateToCreateDeck = onNavigateToCreateDeck,
            onNavigateToStatistics = onNavigateToStatistics
        )
    }
}
