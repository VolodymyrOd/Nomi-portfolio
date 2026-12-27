package com.nomi.app.core.domain.study

import com.nomi.app.core.domain.study.EXAMPLE_CLOZE_MASK
import com.nomi.app.core.domain.study.findWordRange
import com.nomi.app.core.domain.study.maskWordInExample
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExampleSentenceTest {

    @Test
    fun findsWordCaseInsensitively() {
        assertEquals(0..6, findWordRange("Seagull cries at dawn.", "seagull"))
        assertEquals(2..8, findWordRange("A seagull flew by.", "Seagull"))
    }

    @Test
    fun trimsWordBeforeMatching() {
        assertEquals(2..8, findWordRange("A seagull flew by.", " seagull "))
    }

    @Test
    fun returnsNullWhenWordAbsentOrBlank() {
        assertNull(findWordRange("The birds flew away.", "seagull"))
        assertNull(findWordRange("Anything", ""))
        assertNull(findWordRange("Anything", "   "))
    }

    @Test
    fun masksFirstOccurrenceOnly() {
        assertEquals(
            "The $EXAMPLE_CLOZE_MASK saw another seagull.",
            maskWordInExample("The seagull saw another seagull.", "seagull")
        )
    }

    @Test
    fun maskingPreservesSurroundingPunctuation() {
        assertEquals(
            "Is that a $EXAMPLE_CLOZE_MASK?",
            maskWordInExample("Is that a seagull?", "seagull")
        )
    }

    @Test
    fun maskingReturnsNullWhenWordNotFound() {
        // e.g. the sentence uses an inflected form the plain match can't find
        assertNull(maskWordInExample("The seagulls' nest was empty.", "goose"))
    }
}
