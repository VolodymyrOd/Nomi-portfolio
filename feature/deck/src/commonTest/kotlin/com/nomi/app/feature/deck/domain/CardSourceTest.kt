package com.nomi.app.feature.deck.domain

import com.nomi.app.core.model.DeckCreationMethod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CardSourceTest {
    private fun source(
        method: DeckCreationMethod,
        photo: ByteArray? = null,
        text: String = "",
        url: String = "",
        pdf: ByteArray? = null
    ) = CardSource.from(method, wordCount = 12, photo = photo, text = text, url = url, pdf = pdf, pdfName = "a.pdf")

    @Test
    fun topicNeedsNothingButAWordCount() {
        assertEquals(12, assertIs<CardSource.Topic>(source(DeckCreationMethod.AI)).wordCount)
    }

    @Test
    fun sourcesStayNullUntilTheirInputIsThere() {
        assertNull(source(DeckCreationMethod.Photo))
        assertNull(source(DeckCreationMethod.Text, text = "  "))
        assertNull(source(DeckCreationMethod.Url, url = ""))
        assertNull(source(DeckCreationMethod.YouTube, url = " "))
        assertNull(source(DeckCreationMethod.Pdf))
    }

    @Test
    fun sourcesAreBuiltOnceTheirInputIsThere() {
        assertIs<CardSource.Photo>(source(DeckCreationMethod.Photo, photo = ByteArray(1)))
        assertIs<CardSource.Text>(source(DeckCreationMethod.Text, text = "hello"))
        assertIs<CardSource.Url>(source(DeckCreationMethod.Url, url = "https://example.com"))
        assertIs<CardSource.YouTube>(source(DeckCreationMethod.YouTube, url = "https://youtu.be/abc"))
        assertEquals("a.pdf", assertIs<CardSource.Pdf>(source(DeckCreationMethod.Pdf, pdf = ByteArray(1))).fileName)
    }

    @Test
    fun manualAndFileDecksGenerateNothing() {
        assertNull(source(DeckCreationMethod.Manual, text = "hello"))
        assertNull(source(DeckCreationMethod.File, text = "hello"))
    }
}
