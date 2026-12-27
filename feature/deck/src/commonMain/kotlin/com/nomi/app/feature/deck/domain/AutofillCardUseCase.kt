package com.nomi.app.feature.deck.domain

import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.ai.GeneratedCard
import com.nomi.app.core.ai.generateDeckByTextSuspend
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.analyticsErrorType
import com.nomi.app.core.analytics.logAiGenerationFailed
import com.nomi.app.core.analytics.logAiGenerationRequested
import com.nomi.app.core.analytics.logAiGenerationSucceeded
import com.nomi.app.core.analytics.logImportBlockedOffline
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.network.ConnectivityChecker

/**
 * Asks the model to fill in the rest of a card for the single word the learner typed. Nothing
 * is written to the database - the learner still reviews the result and presses Add.
 */
class AutofillCardUseCase(
    private val deckGenerator: DeckGenerator,
    private val connectivity: ConnectivityChecker,
    private val settings: SettingsRepository,
    private val analytics: AnalyticsService
) {
    sealed interface Result {
        class Filled(val card: GeneratedCard) : Result

        /** The call succeeded but produced no card. */
        data object Empty : Result

        data object Offline : Result

        class Failed(val message: String?) : Result
    }

    suspend operator fun invoke(word: String, deck: Deck): Result {
        if (!connectivity.isOnline()) {
            analytics.logImportBlockedOffline(METHOD)
            return Result.Offline
        }
        val startedAt = currentTimeMillis()
        analytics.logAiGenerationRequested(METHOD, requestedCount = 1)
        return runSuspendCatching {
            // Reuses the text template: a one-word "text" makes it describe exactly that word.
            deckGenerator.generateDeckByTextSuspend(
                text = word,
                name = deck.name,
                learningLanguage = deck.learningLanguage,
                nativeLanguage = deck.nativeLanguage,
                level = settings.level
            )
        }.fold(
            onSuccess = { generated ->
                // The template may add related words; the one the learner typed wins.
                val card = generated.firstOrNull { it.word.equals(word, ignoreCase = true) }
                    ?: generated.firstOrNull()
                if (card == null) {
                    analytics.logAiGenerationFailed(METHOD, ERROR_EMPTY_RESULT)
                    Result.Empty
                } else {
                    analytics.logAiGenerationSucceeded(
                        method = METHOD,
                        generatedCount = 1,
                        durationMs = currentTimeMillis() - startedAt
                    )
                    Result.Filled(card)
                }
            },
            onFailure = { e ->
                analytics.logAiGenerationFailed(METHOD, e.analyticsErrorType())
                Result.Failed(e.message)
            }
        )
    }

    private companion object {
        val METHOD = DeckCreationMethod.Manual

        /** Distinct from an exception in the report. */
        const val ERROR_EMPTY_RESULT = "empty_result"
    }
}
