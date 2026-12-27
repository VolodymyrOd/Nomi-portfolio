package com.nomi.app.core.model

import com.nomi.app.core.model.Language
import com.nomi.app.core.model.showsTranscription
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LanguageTranscriptionTest {

    @Test
    fun onlyOpaqueSpellingsShowATranscription() {
        val shown = Language.all.filter { it.showsTranscription }.map { it.code }.sorted()
        assertEquals(listOf("da", "en", "fr", "ga"), shown)
    }

    @Test
    fun everyTranscribedCodeIsARealLanguage() {
        // The allow-list is written as raw codes, so a typo (or a Language removed from
        // `all`) would otherwise just silently stop showing transcriptions.
        listOf(Language.English, Language.French, Language.Irish, Language.Danish).forEach {
            assertTrue(it in Language.all, "${it.code} is not in Language.all")
            assertTrue(it.showsTranscription, "${it.code} should show a transcription")
        }
    }
}
