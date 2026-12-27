package com.nomi.app.core.ai

import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DemoDeckGeneratorTest {
    private val generator = DemoDeckGenerator()

    private suspend fun byTitle(name: String, count: Int, native: Language = Language.Ukrainian) =
        generator.generateDeckByTitleSuspend(name, Language.English, native, LanguageLevel.B1, count)

    private suspend fun byText(text: String, native: Language = Language.Ukrainian) =
        generator.generateDeckByTextSuspend(text, "Deck", Language.English, native, LanguageLevel.B1)

    @Test
    fun aTopicGetsTheRequestedNumberOfDistinctCards() = runTest {
        val cards = byTitle("Travel", count = 10)

        assertEquals(10, cards.size)
        assertEquals(10, cards.map { it.word }.toSet().size)
        assertTrue(cards.all { it.translation.isNotBlank() && it.description.isNotBlank() })
    }

    @Test
    fun differentTopicsStartFromDifferentWords() = runTest {
        assertNotEquals(byTitle("Travel", 3).first().word, byTitle("Cooking at home", 3).first().word)
    }

    @Test
    fun translationsFollowTheNativeLanguage() = runTest {
        assertEquals("подорож", byText("journey").single().translation)
        assertEquals("viaje", byText("journey", Language.Spanish).single().translation)
        // No translation for this one: the definition stands in.
        assertEquals("A trip from one place to another.", byText("journey", Language.German).single().translation)
    }

    @Test
    fun aTextKeepsTheListWordsItContains() = runTest {
        val cards = byText("We checked the weather before the journey to the market.")

        assertTrue(cards.map { it.word }.containsAll(listOf("weather", "journey", "market")))
        assertTrue(cards.size >= 3)
    }

    @Test
    fun aSingleUnknownWordStillGetsACard() = runTest {
        assertEquals("serendipity", byText("Serendipity").single().word)
    }

    @Test
    fun starterDecksAreGeneratedForEveryInterest() = runTest {
        val interests = Interest.entries.take(2)

        val decks = generator.generateDeckByTitlesSuspend(
            interests.map { it.topic },
            Language.English,
            Language.Ukrainian,
            LanguageLevel.A2
        )

        assertEquals(interests.toSet(), decks.keys)
        assertTrue(decks.values.all { it.isNotEmpty() })
    }
}
