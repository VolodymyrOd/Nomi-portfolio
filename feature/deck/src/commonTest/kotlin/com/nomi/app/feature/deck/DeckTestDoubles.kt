package com.nomi.app.feature.deck

import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.ai.GeneratedCard
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.network.extract.ExtractedContent
import com.nomi.app.feature.deck.domain.SourceContentReader

fun generatedCard(word: String) = GeneratedCard(
    word = word,
    description = "about $word",
    translation = "$word-uk"
)

/** Answers every request with [cards], or fails with [failure] when one is set. */
class FakeDeckGenerator(
    var cards: List<GeneratedCard> = emptyList(),
    var failure: Throwable? = null
) : DeckGenerator {
    /** The deck name of every by-title request. */
    val titleRequests = mutableListOf<String>()

    /** (source text, deck name) of every by-text request. */
    val textRequests = mutableListOf<Pair<String, String>>()

    override fun generateDeckByTitle(
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        wordCount: Int,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        titleRequests += name
        answer(onResult, onError)
    }

    override fun generateDeckByTitles(
        names: List<String>,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (Map<String, List<GeneratedCard>>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        titleRequests += names
        failure?.let(onError) ?: onResult(names.associateWith { cards })
    }

    override fun generateDeckByText(
        text: String,
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        textRequests += text to name
        answer(onResult, onError)
    }

    private fun answer(onResult: (List<GeneratedCard>) -> Unit, onError: (Throwable) -> Unit) {
        failure?.let(onError) ?: onResult(cards)
    }
}

/** Returns [content] for every external source and [ocrText] for a photo. */
class FakeSourceContentReader(
    var content: ExtractedContent = ExtractedContent(text = "source text"),
    var ocrText: String = "recognized text",
    var failure: Throwable? = null
) : SourceContentReader {
    /** (url, language code) of every transcript request. */
    val transcriptRequests = mutableListOf<Pair<String, String>>()

    override suspend fun recognizeText(image: ByteArray): String = ocrText

    override suspend fun fetchPage(url: String): ExtractedContent = read()

    override suspend fun fetchTranscript(url: String, languageCode: String): ExtractedContent {
        transcriptRequests += url to languageCode
        return read()
    }

    override suspend fun extractPdf(bytes: ByteArray, fileName: String?): ExtractedContent = read()

    private fun read(): ExtractedContent = failure?.let { throw it } ?: content
}
