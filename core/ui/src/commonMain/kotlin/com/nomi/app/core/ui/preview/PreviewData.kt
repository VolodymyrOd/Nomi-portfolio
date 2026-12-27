package com.nomi.app.core.ui.preview

import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.DailyActivity
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyItem

/** Sample content for `@Preview` composables. Never read by production code paths. */
object PreviewData {
    val deck = Deck(
        id = "travel",
        name = "Travel essentials",
        cardsToReview = 12,
        totalCards = 40,
        learnedCards = 14,
        progressPercent = 35,
        sourceType = DeckSource.AIGenerated
    )

    val decks = listOf(
        deck,
        deck.copy(id = "work", name = "Business English", sourceType = DeckSource.Manual, progressPercent = 70),
        deck.copy(id = "food", name = "Food and cooking", sourceType = DeckSource.PhotoImport, cardsToReview = 0)
    )

    val archivedDeck = deck.copy(
        id = "basics",
        name = "First 100 words",
        progressPercent = 100,
        cardsToReview = 0,
        isArchived = true
    )

    val cards = listOf(
        Card(
            id = "1",
            deckId = deck.id,
            word = "itinerary",
            transcription = "/aɪˈtɪnəreri/",
            translation = "маршрут",
            description = "A planned route or journey.",
            example = "Our itinerary includes three days in Lisbon.",
            status = CardStatus.Learned
        ),
        Card(
            id = "2",
            deckId = deck.id,
            word = "layover",
            transcription = "/ˈleɪoʊvər/",
            translation = "пересадка",
            description = "A short stop between flights.",
            status = CardStatus.Learning
        ),
        Card(id = "3", deckId = deck.id, word = "boarding pass", translation = "посадковий талон")
    )

    val studyItems = cards.map { StudyItem(it, ResolvedCardFront.Word) }

    private const val DAY_MILLIS = 86_400_000L

    /** Thirty days ending on a fixed date, with a few gaps so the calendar isn't uniform. */
    val activity = List(30) { day ->
        DailyActivity(
            dayStartMillis = 1_760_000_000_000L + day * DAY_MILLIS,
            reviewCount = if (day % 6 == 4) 0 else 10 + day % 5 * 9,
            newCardsStudied = day % 4
        )
    }
}
