package com.nomi.app.core.domain.usecase

import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyStage
import com.nomi.app.core.testing.CountingReminderRefresher
import com.nomi.app.core.testing.CountingWidgetRefresher
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.FakeSettingsRepository
import com.nomi.app.core.testing.FakeSrsRepository
import com.nomi.app.core.testing.RecordingAnalyticsService
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecordReviewUseCaseTest {

    private val srs = FakeSrsRepository(clock = { NOON })
    private val decks = FakeDeckRepository()
    private val settings = FakeSettingsRepository().apply { dailyTarget = 3 }
    private val analytics = RecordingAnalyticsService()
    private val reminders = CountingReminderRefresher()
    private val widget = CountingWidgetRefresher()

    private val recordReview = RecordReviewUseCase(
        srsRepository = srs,
        deckRepository = decks,
        settings = settings,
        analytics = analytics,
        reminders = reminders,
        widget = widget,
        clock = { NOON },
        timeZone = { TimeZone.UTC }
    )

    private val deck = Deck(
        id = "deck",
        name = "Travel",
        cardsToReview = 0,
        totalCards = 2,
        progressPercent = 0,
        sourceType = DeckSource.Manual
    )

    private fun card(id: String, status: CardStatus = CardStatus.New) =
        Card(id = id, deckId = deck.id, word = id, translation = id, status = status)

    private suspend fun rate(card: Card) = recordReview(
        card = card,
        rating = CardRating.Good,
        front = ResolvedCardFront.Word,
        stage = StudyStage.Cards,
        mode = LearningMode.Simple,
        streakDays = 5
    )

    @Test
    fun persistsTheAnswerAndRefreshesTheWidget() = runTest {
        decks.createDeckWithCards(deck, listOf(card("a"), card("b")))

        val outcome = rate(card("a"))

        assertEquals("a", outcome.state.cardId)
        assertEquals(1, srs.currentLogs.size)
        assertEquals(1, widget.refreshCount)
    }

    @Test
    fun belowTheTargetNothingIsReportedOrReplanned() = runTest {
        decks.createDeckWithCards(deck, listOf(card("a"), card("b")))

        val outcome = rate(card("a"))

        assertFalse(outcome.dailyGoalReached)
        assertEquals(0, reminders.refreshCount)
        assertTrue(analytics.eventsNamed(AnalyticsEvents.DAILY_GOAL_REACHED).isEmpty())
    }

    @Test
    fun theAnswerThatMeetsTheTargetReportsTheGoalAndReplansReminders() = runTest {
        decks.createDeckWithCards(deck, listOf(card("a"), card("b")))
        srs.addReviews(count = 2, reviewedAt = NOON)

        val outcome = rate(card("a"))

        assertTrue(outcome.dailyGoalReached)
        assertEquals(1, reminders.refreshCount)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.DAILY_GOAL_REACHED).size)
    }

    @Test
    fun answersPastTheTargetDoNotReportTheGoalAgain() = runTest {
        decks.createDeckWithCards(deck, listOf(card("a"), card("b")))
        srs.addReviews(count = 3, reviewedAt = NOON)

        val outcome = rate(card("a"))

        assertFalse(outcome.dailyGoalReached)
        assertEquals(0, reminders.refreshCount)
    }

    @Test
    fun yesterdaysReviewsDoNotCountTowardTodaysTarget() = runTest {
        decks.createDeckWithCards(deck, listOf(card("a"), card("b")))
        srs.addReviews(count = 2, reviewedAt = NOON - DAY)

        val outcome = rate(card("a"))

        assertFalse(outcome.dailyGoalReached)
    }

    @Test
    fun aDeckWhoseLastWordIsLearnedIsArchivedAndReturned() = runTest {
        decks.createDeckWithCards(
            deck,
            listOf(card("a", CardStatus.Learned), card("b", CardStatus.Learned))
        )

        val outcome = rate(card("a"))

        assertEquals("Travel", outcome.archivedDeck?.name)
        assertTrue(decks.currentDecks.single().isArchived)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.DECK_ARCHIVED).size)
    }

    @Test
    fun aDeckWithUnlearnedWordsStaysActive() = runTest {
        decks.createDeckWithCards(deck, listOf(card("a", CardStatus.Learned), card("b")))

        val outcome = rate(card("a"))

        assertNull(outcome.archivedDeck)
        assertFalse(decks.currentDecks.single().isArchived)
    }

    @Test
    fun anAlreadyArchivedDeckIsNotReportedAgain() = runTest {
        decks.createDeckWithCards(
            deck.copy(isArchived = true),
            listOf(card("a", CardStatus.Learned))
        )

        val outcome = rate(card("a"))

        assertNull(outcome.archivedDeck)
        assertTrue(analytics.eventsNamed(AnalyticsEvents.DECK_ARCHIVED).isEmpty())
    }

    private companion object {
        const val DAY = 86_400_000L

        /** 12:00 UTC on some day, far enough from midnight for the day window to be obvious. */
        const val NOON = 20_000 * DAY + DAY / 2
    }
}
