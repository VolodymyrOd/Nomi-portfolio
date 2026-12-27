package com.nomi.app.feature.home.ui

import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.testing.CountingReminderRefresher
import com.nomi.app.core.testing.CountingWidgetRefresher
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.FakeSettingsRepository
import com.nomi.app.core.testing.FakeStatisticsRepository
import com.nomi.app.core.testing.RecordingAnalyticsService
import com.nomi.app.core.testing.TestDispatcherProvider
import com.nomi.app.core.testing.emptyOverallStatistics
import com.nomi.app.core.testing.keepCollected
import com.nomi.app.core.testing.runViewModelTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val decks = FakeDeckRepository()
    private val statistics = FakeStatisticsRepository()
    private val settings = FakeSettingsRepository().apply { dailyTarget = 25 }
    private val widget = CountingWidgetRefresher()
    private val reminders = CountingReminderRefresher()
    private val analytics = RecordingAnalyticsService()

    private fun deck(id: String, archived: Boolean = false) = Deck(
        id = id,
        name = id,
        cardsToReview = 0,
        totalCards = 0,
        progressPercent = 0,
        sourceType = DeckSource.Manual,
        isArchived = archived
    )

    private fun TestScope.newViewModel() = HomeViewModel(
        repository = decks,
        statisticsRepository = statistics,
        settings = settings,
        widgetRefresher = widget,
        reminders = reminders,
        dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)),
        analytics = analytics
    )

    /** A ViewModel whose state is being collected, as it is while Home is on screen. */
    private fun TestScope.viewModel(): HomeViewModel = newViewModel().also { keepCollected(it.uiState) }

    @Test
    fun startsUnloadedWithTheSavedDailyTarget() = runViewModelTest {
        val viewModel = newViewModel()

        // Nobody is collecting yet, so this is the placeholder the screen first draws.
        assertFalse(viewModel.uiState.value.isLoaded)
        assertEquals(25, viewModel.uiState.value.dailyTarget)
    }

    @Test
    fun splitsActiveAndArchivedDecks() = runViewModelTest {
        decks.insertDeck(deck("travel"))
        decks.insertDeck(deck("basics", archived = true))
        decks.insertCard(Card(id = "1", deckId = "travel", word = "gate", translation = "вихід"))
        decks.insertCard(Card(id = "2", deckId = "basics", word = "hello", translation = "привіт"))
        statistics.overall.value = emptyOverallStatistics(streakDays = 4, reviewsToday = 7)

        val state = viewModel().uiState.value

        assertTrue(state.isLoaded)
        assertEquals(listOf("travel"), state.decks.map { it.id })
        assertEquals(listOf("basics"), state.archivedDecks.map { it.id })
        // Words in an archived deck are not offered for study.
        assertEquals(1, state.cardsToReview)
        assertEquals(4, state.streakDays)
        assertEquals(7, state.reviewsToday)
    }

    @Test
    fun openingHomeRefreshesTheWidgetAndAsksForAYearOfStreakHistory() = runViewModelTest {
        viewModel()

        assertEquals(1, widget.refreshCount)
        assertEquals(listOf(365), statistics.requestedActivityDays)
    }

    @Test
    fun archivingMovesTheDeckAndIsReported() = runViewModelTest {
        decks.insertDeck(deck("travel"))
        val viewModel = viewModel()

        viewModel.onAction(HomeAction.DeckArchived("travel"))

        assertTrue(viewModel.uiState.value.decks.isEmpty())
        assertEquals(listOf("travel"), viewModel.uiState.value.archivedDecks.map { it.id })
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.DECK_ARCHIVED).size)

        viewModel.onAction(HomeAction.DeckUnarchived("travel"))

        assertEquals(listOf("travel"), viewModel.uiState.value.decks.map { it.id })
    }

    @Test
    fun notificationPromptIsOwedOnceAndThenRemembered() = runViewModelTest {
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.shouldPromptForNotifications)

        viewModel.onAction(HomeAction.NotificationPromptShown)

        assertFalse(viewModel.uiState.value.shouldPromptForNotifications)
        assertTrue(settings.notificationPromptShown)
        // A later Home does not ask again.
        assertFalse(viewModel().uiState.value.shouldPromptForNotifications)
    }

    @Test
    fun remindersAreArmedOnlyWhenPermissionIsGranted() = runViewModelTest {
        val viewModel = viewModel()

        viewModel.onAction(HomeAction.NotificationPermissionResult(granted = false))
        assertEquals(0, reminders.refreshCount)

        viewModel.onAction(HomeAction.NotificationPermissionResult(granted = true))
        assertEquals(1, reminders.refreshCount)
        assertEquals(2, analytics.eventsNamed(AnalyticsEvents.NOTIFICATION_PERMISSION_RESULT).size)
    }
}
