package com.nomi.app.feature.home.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runComposeUiTest
import com.nomi.app.core.designsystem.theme.NomiTheme
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.resources.Res
import com.nomi.app.resources.home_archived_decks
import com.nomi.app.resources.home_empty_title
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The stateless Home screen rendered for real. Runs on the iOS simulator, where the common
 * Compose test API has a renderer; labels are read from resources so the simulator's locale
 * does not matter.
 */
@OptIn(ExperimentalTestApi::class)
class HomeScreenTest {
    private val openedDecks = mutableListOf<String>()

    private fun ComposeUiTest.show(state: HomeUiState) = setContent {
        NomiTheme(theme = AppTheme.Light) {
            HomeScreen(
                uiState = state,
                onAction = {},
                onNavigateToDeck = { openedDecks += it },
                onNavigateToStudy = {},
                onNavigateToStudyDeck = {},
                onNavigateToCreateDeck = {},
                onNavigateToStatistics = {}
            )
        }
    }

    private fun string(resource: StringResource): String = runBlocking { getString(resource) }

    private fun ComposeUiTest.count(text: String): Int = onAllNodes(hasText(text)).fetchSemanticsNodes().size

    @Test
    fun activeDecksAreListedAndOpenOnTap() = runComposeUiTest {
        show(HomeUiState(decks = PreviewData.decks, cardsToReview = 12, isLoaded = true))

        onNodeWithText("Business English").assertIsDisplayed()
        onNodeWithText("Travel essentials").performClick()

        assertEquals(listOf("travel"), openedDecks)
    }

    @Test
    fun archivedDecksStayFoldedUntilTheirHeaderIsTapped() = runComposeUiTest {
        val archivedLabel = string(Res.string.home_archived_decks)
        show(
            HomeUiState(
                decks = listOf(PreviewData.deck),
                archivedDecks = listOf(PreviewData.archivedDeck),
                isLoaded = true
            )
        )
        onNode(hasScrollAction()).performScrollToNode(hasText(archivedLabel))
        assertEquals(0, count("First 100 words"))

        onNodeWithText(archivedLabel).performClick()
        onNode(hasScrollAction()).performScrollToNode(hasText("First 100 words"))

        onNodeWithText("First 100 words").assertIsDisplayed()
    }

    @Test
    fun theEmptyStateWaitsForTheFirstLoad() = runComposeUiTest {
        val emptyTitle = string(Res.string.home_empty_title)

        // Before the database answers, "no decks" is not yet a fact - showing the empty state
        // here is the flash the isLoaded flag exists to prevent.
        show(HomeUiState(isLoaded = false))
        assertEquals(0, count(emptyTitle))
    }

    @Test
    fun aLearnerWithNoDecksSeesTheEmptyState() = runComposeUiTest {
        show(HomeUiState(isLoaded = true))

        onNode(hasScrollAction()).performScrollToNode(hasText(string(Res.string.home_empty_title)))
        onNodeWithText(string(Res.string.home_empty_title)).assertIsDisplayed()
    }
}
