package com.nomi.app.feature.deck.domain

import com.nomi.app.core.model.DeckCreationMethod

/** Where the words of a generated deck come from. Every source ends in one AI call. */
sealed interface CardSource {
    val method: DeckCreationMethod

    /** The deck's own title is the prompt; [wordCount] words are asked for. */
    class Topic(val wordCount: Int) : CardSource {
        override val method = DeckCreationMethod.AI
    }

    /** A photographed page, read with on-device OCR. */
    class Photo(val bytes: ByteArray) : CardSource {
        override val method = DeckCreationMethod.Photo
    }

    /** Text the learner pasted or typed. */
    class Text(val text: String) : CardSource {
        override val method = DeckCreationMethod.Text
    }

    /** A web page, reduced to its readable prose. */
    class Url(val url: String) : CardSource {
        override val method = DeckCreationMethod.Url
    }

    /** A video's caption track; the audio is never touched. */
    class YouTube(val url: String) : CardSource {
        override val method = DeckCreationMethod.YouTube
    }

    class Pdf(val bytes: ByteArray, val fileName: String?) : CardSource {
        override val method = DeckCreationMethod.Pdf
    }

    companion object {
        /**
         * The source a creation form describes, or null while the input [method] needs is
         * still missing - and for the methods that generate nothing (manual entry, file).
         */
        fun from(
            method: DeckCreationMethod,
            wordCount: Int,
            photo: ByteArray?,
            text: String,
            url: String,
            pdf: ByteArray?,
            pdfName: String?
        ): CardSource? = when (method) {
            DeckCreationMethod.AI -> Topic(wordCount)
            DeckCreationMethod.Photo -> photo?.let(::Photo)
            DeckCreationMethod.Text -> text.takeIf { it.isNotBlank() }?.let(::Text)
            DeckCreationMethod.Url -> url.takeIf { it.isNotBlank() }?.let(::Url)
            DeckCreationMethod.YouTube -> url.takeIf { it.isNotBlank() }?.let(::YouTube)
            DeckCreationMethod.Pdf -> pdf?.let { Pdf(it, pdfName) }
            DeckCreationMethod.File, DeckCreationMethod.Manual -> null
        }
    }
}
