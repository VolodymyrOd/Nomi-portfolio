package com.nomi.app.feature.deck.domain

import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.ContentImportError
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.network.extract.ContentImportException
import com.nomi.app.core.network.extract.ExtractedContent
import com.nomi.app.core.testing.FakeDeckRepository
import com.nomi.app.core.testing.RecordingAnalyticsService
import com.nomi.app.feature.deck.FakeDeckGenerator
import com.nomi.app.feature.deck.FakeSourceContentReader
import com.nomi.app.feature.deck.generatedCard
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GenerateCardsUseCaseTest {
    private val generator = FakeDeckGenerator(cards = listOf(generatedCard("ticket"), generatedCard("gate")))
    private val reader = FakeSourceContentReader()
    private val decks = FakeDeckRepository()
    private val analytics = RecordingAnalyticsService()
    private var online = true

    private val generateCards = GenerateCardsUseCase(
        deckGenerator = generator,
        contentReader = reader,
        connectivity = { online },
        deckRepository = decks,
        analytics = analytics,
        clock = { 0L }
    )

    private fun request(
        source: CardSource,
        deckName: String = "Travel",
        skipKnownWords: Boolean = false
    ) = GenerateCardsUseCase.Request(
        source = source,
        deckName = deckName,
        fallbackName = { "Untitled" },
        learningLanguage = Language.English,
        nativeLanguage = Language.Ukrainian,
        level = LanguageLevel.B1,
        skipKnownWords = skipKnownWords
    )

    @Test
    fun offlineFailsBeforeAnythingIsRequested() = runTest {
        online = false

        val result = generateCards(request(CardSource.Topic(wordCount = 10)))

        assertIs<GenerateCardsUseCase.Result.Offline>(result)
        assertTrue(generator.titleRequests.isEmpty())
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.IMPORT_BLOCKED_OFFLINE).size)
        assertTrue(analytics.eventsNamed(AnalyticsEvents.AI_GENERATION_REQUESTED).isEmpty())
    }

    @Test
    fun topicIsGeneratedFromTheDeckName() = runTest {
        val result = generateCards(request(CardSource.Topic(wordCount = 10)))

        val success = assertIs<GenerateCardsUseCase.Result.Success>(result)
        assertEquals("Travel", success.deckName)
        assertEquals(listOf("ticket", "gate"), success.cards.map { it.word })
        assertEquals(0, success.skipped)
        assertEquals(listOf("Travel"), generator.titleRequests)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.AI_GENERATION_SUCCEEDED).size)
    }

    @Test
    fun knownWordsAreDroppedAndCountedWhenAsked() = runTest {
        decks.insertCard(Card(id = "1", deckId = "other", word = " Ticket ", translation = "квиток"))

        val result = generateCards(request(CardSource.Topic(wordCount = 10), skipKnownWords = true))

        val success = assertIs<GenerateCardsUseCase.Result.Success>(result)
        assertEquals(listOf("gate"), success.cards.map { it.word })
        assertEquals(1, success.skipped)
    }

    @Test
    fun knownWordsAreKeptByDefault() = runTest {
        decks.insertCard(Card(id = "1", deckId = "other", word = "ticket", translation = "квиток"))

        val result = generateCards(request(CardSource.Topic(wordCount = 10)))

        assertEquals(2, assertIs<GenerateCardsUseCase.Result.Success>(result).cards.size)
    }

    @Test
    fun photoTextIsReadOnDeviceThenSentToTheModel() = runTest {
        reader.ocrText = "boarding pass"

        generateCards(request(CardSource.Photo(ByteArray(1))))

        assertEquals(listOf("boarding pass" to "Travel"), generator.textRequests)
    }

    @Test
    fun externalSourceNamesTheDeckWhenTheLearnerDidNot() = runTest {
        reader.content = ExtractedContent(text = "an article", suggestedTitle = "Lisbon guide")

        val result = generateCards(request(CardSource.Url("https://example.com"), deckName = ""))

        assertEquals("Lisbon guide", assertIs<GenerateCardsUseCase.Result.Success>(result).deckName)
        assertEquals(listOf("an article" to "Lisbon guide"), generator.textRequests)
    }

    @Test
    fun theLearnersNameWinsOverTheSourceTitle() = runTest {
        reader.content = ExtractedContent(text = "an article", suggestedTitle = "Lisbon guide")

        val result = generateCards(request(CardSource.Url("https://example.com"), deckName = "Mine"))

        assertEquals("Mine", assertIs<GenerateCardsUseCase.Result.Success>(result).deckName)
    }

    @Test
    fun untitledSourceFallsBackToTheGivenName() = runTest {
        val result = generateCards(request(CardSource.Pdf(ByteArray(1), fileName = null), deckName = " "))

        assertEquals("Untitled", assertIs<GenerateCardsUseCase.Result.Success>(result).deckName)
    }

    @Test
    fun transcriptIsRequestedInTheLearningLanguage() = runTest {
        generateCards(request(CardSource.YouTube("https://youtu.be/abc")))

        assertEquals(listOf("https://youtu.be/abc" to Language.English.code), reader.transcriptRequests)
    }

    @Test
    fun unreadableSourceIsReportedAsAnImportFailure() = runTest {
        reader.failure = ContentImportException(ContentImportError.entries.first())

        val result = generateCards(request(CardSource.Url("https://example.com")))

        val failed = assertIs<GenerateCardsUseCase.Result.ImportFailed>(result)
        assertEquals(ContentImportError.entries.first(), failed.error)
        // The model was never called, so this must not count against the AI failure rate.
        assertTrue(generator.textRequests.isEmpty())
        assertTrue(analytics.eventsNamed(AnalyticsEvents.AI_GENERATION_FAILED).isEmpty())
    }

    @Test
    fun modelFailureCarriesTheProvidersMessage() = runTest {
        generator.failure = IllegalStateException("quota exceeded")

        val result = generateCards(request(CardSource.Text("some text")))

        val failed = assertIs<GenerateCardsUseCase.Result.GenerationFailed>(result)
        assertEquals("quota exceeded", failed.message)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.AI_GENERATION_FAILED).size)
    }
}
