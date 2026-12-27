package com.nomi.app.feature.deck.domain

import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.ai.GeneratedCard
import com.nomi.app.core.ai.generateDeckByTextSuspend
import com.nomi.app.core.ai.generateDeckByTitleSuspend
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.analyticsErrorType
import com.nomi.app.core.analytics.logAiGenerationFailed
import com.nomi.app.core.analytics.logAiGenerationRequested
import com.nomi.app.core.analytics.logAiGenerationSucceeded
import com.nomi.app.core.analytics.logContentImportFailed
import com.nomi.app.core.analytics.logContentImportStarted
import com.nomi.app.core.analytics.logContentImportSucceeded
import com.nomi.app.core.analytics.logImportBlockedOffline
import com.nomi.app.core.analytics.logOcrScanCompleted
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.model.ContentImportError
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.network.ConnectivityChecker
import com.nomi.app.core.network.extract.ContentImportException
import com.nomi.app.core.network.extract.ExtractedContent

/**
 * Turns a [CardSource] into vocabulary: pulls the source's text where there is one, asks the
 * model for cards, and optionally drops the words the learner already has. Creating a deck and
 * adding cards to an existing one both run on this; they differ only in what they do with the
 * result.
 *
 * Nothing is written to the database here.
 */
class GenerateCardsUseCase(
    private val deckGenerator: DeckGenerator,
    private val contentReader: SourceContentReader,
    private val connectivity: ConnectivityChecker,
    private val deckRepository: DeckRepository,
    private val analytics: AnalyticsService,
    private val clock: () -> Long = ::currentTimeMillis
) {
    /**
     * @param deckName the prompt's topic. External sources (page, video, PDF) carry their own
     *   title, so it may be blank for them - see [fallbackName].
     * @param fallbackName asked for only when [deckName] is blank and the source has no title
     *   either, so a caller can read it from resources without paying for that on every run.
     * @param skipKnownWords drop generated words that are already in the learner's database.
     */
    class Request(
        val source: CardSource,
        val deckName: String,
        val fallbackName: suspend () -> String,
        val learningLanguage: Language,
        val nativeLanguage: Language,
        val level: LanguageLevel,
        val skipKnownWords: Boolean
    )

    sealed interface Result {
        /** [deckName] is the resolved name; [skipped] counts words dropped as already known. */
        class Success(
            val deckName: String,
            val cards: List<GeneratedCard>,
            val skipped: Int
        ) : Result

        /**
         * Every source ends in a model call, so being offline is a guaranteed failure - said
         * up front instead of after a spinner and a request timeout.
         */
        data object Offline : Result

        /** The source itself could not be read: dead link, captionless video, scanned PDF. */
        class ImportFailed(val error: ContentImportError) : Result

        /** The text was there but the model call failed. [message] is the provider's own. */
        class GenerationFailed(val errorType: String, val message: String?) : Result
    }

    suspend operator fun invoke(request: Request): Result {
        val method = request.source.method
        if (!connectivity.isOnline()) {
            analytics.logImportBlockedOffline(method)
            return Result.Offline
        }

        val startedAt = clock()
        analytics.logAiGenerationRequested(method, (request.source as? CardSource.Topic)?.wordCount ?: 0)
        return runSuspendCatching { generate(request) }.fold(
            onSuccess = { (deckName, generated) ->
                analytics.logAiGenerationSucceeded(
                    method = method,
                    generatedCount = generated.size,
                    durationMs = clock() - startedAt
                )
                val kept = if (request.skipKnownWords) generated.withoutKnownWords() else generated
                Result.Success(deckName, kept, skipped = generated.size - kept.size)
            },
            onFailure = { e ->
                if (e is ContentImportException) {
                    analytics.logContentImportFailed(method, e.error)
                    Result.ImportFailed(e.error)
                } else {
                    // Only the fetchers throw ContentImportException, so anything left here
                    // failed during generation - which is what makes this a usable AI failure
                    // rate.
                    analytics.logAiGenerationFailed(method, e.analyticsErrorType())
                    Result.GenerationFailed(e.analyticsErrorType(), e.message)
                }
            }
        )
    }

    private suspend fun generate(request: Request): Pair<String, List<GeneratedCard>> =
        when (val source = request.source) {
            is CardSource.Topic -> request.deckName to deckGenerator.generateDeckByTitleSuspend(
                request.deckName,
                request.learningLanguage,
                request.nativeLanguage,
                request.level,
                source.wordCount
            )

            is CardSource.Photo -> {
                val text = contentReader.recognizeText(source.bytes)
                analytics.logOcrScanCompleted(
                    wordsDetected = text.split(WHITESPACE).count { it.isNotBlank() }
                )
                request.deckName to generateFromText(text, request.deckName, request)
            }

            is CardSource.Text -> request.deckName to generateFromText(source.text, request.deckName, request)

            is CardSource.Url -> generateFromContent(request) { contentReader.fetchPage(source.url) }

            is CardSource.YouTube -> generateFromContent(request) {
                contentReader.fetchTranscript(source.url, request.learningLanguage.code)
            }

            is CardSource.Pdf -> generateFromContent(request) {
                contentReader.extractPdf(source.bytes, source.fileName)
            }
        }

    /**
     * Shared path for the external sources: pull the text, then run it through the same
     * generator the text import uses. The name is resolved here because the source's own title
     * is only known after the fetch.
     */
    private suspend fun generateFromContent(
        request: Request,
        fetch: suspend () -> ExtractedContent
    ): Pair<String, List<GeneratedCard>> {
        // Timed and reported apart from generation: a dead link and a failed model call look
        // identical to the learner but call for completely different fixes.
        val method = request.source.method
        val fetchStartedAt = clock()
        analytics.logContentImportStarted(method)
        val content = fetch()
        analytics.logContentImportSucceeded(
            source = method,
            charCount = content.text.length,
            durationMs = clock() - fetchStartedAt
        )
        val deckName = request.deckName.ifBlank { content.suggestedTitle ?: request.fallbackName() }
        return deckName to generateFromText(content.text, deckName, request)
    }

    private suspend fun generateFromText(
        text: String,
        deckName: String,
        request: Request
    ): List<GeneratedCard> = deckGenerator.generateDeckByTextSuspend(
        text,
        deckName,
        request.learningLanguage,
        request.nativeLanguage,
        request.level
    )

    /** Matched case-insensitively against every word in the database. */
    private suspend fun List<GeneratedCard>.withoutKnownWords(): List<GeneratedCard> {
        val existing = deckRepository.getExistingWords()
        return filterNot { it.word.trim().lowercase() in existing }
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
