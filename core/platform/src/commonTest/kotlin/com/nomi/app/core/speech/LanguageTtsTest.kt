package com.nomi.app.core.speech

import com.nomi.app.core.model.Language
import com.nomi.app.core.speech.TTS_TAGS
import com.nomi.app.core.speech.ttsTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LanguageTtsTest {

    @Test
    fun everyLanguageHasAnExplicitTag() {
        // Guards the `?: code` fallback in ttsTag(): adding a Language without a tag
        // fails here rather than shipping a speaker button that silently does nothing.
        val missing = Language.all.filterNot { it.code in TTS_TAGS }.map { it.code }
        assertTrue(missing.isEmpty(), "languages with no TTS tag: $missing")
    }

    @Test
    fun everyTagIsWellFormedBcp47() {
        val shape = Regex("^[a-z]{2}(-[A-Z]{2})?$")
        Language.all.forEach {
            assertTrue(shape.matches(it.ttsTag()), "${it.code} -> ${it.ttsTag()}")
        }
    }

    @Test
    fun macrolanguagesAndUnsupportedCodesMapToRealVoices() {
        assertEquals("nb-NO", Language.Norwegian.ttsTag(), "no voice exists for the 'no' macrolanguage")
        assertEquals("sr-ME", Language.Montenegrin.ttsTag(), "'cnr' is ISO 639-3 and has no voice")
        assertEquals("de-AT", Language.AustrianGerman.ttsTag(), "already BCP-47, passes through")
    }
}
