package com.nomi.app.feature.onboarding.ui.onboarding

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.ai.DeckGenerator
import com.nomi.app.core.ai.generateDeckByTitlesSuspend
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsParams
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.UserPropertiesRefresher
import com.nomi.app.core.analytics.logDeckCreated
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.analytics.logLogin
import com.nomi.app.core.analytics.logOnboardingStepCompleted
import com.nomi.app.core.analytics.logStarterDecksGenerated
import com.nomi.app.core.analytics.logTutorialComplete
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.auth.signInAnonymouslySuspend
import com.nomi.app.core.common.KmpLogger
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.runSuspendCatching
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.resources.nameResource
import com.nomi.app.resources.Res
import com.nomi.app.resources.error_generic
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Immutable
data class OnboardingUiState(
    /** Applied app-wide the moment it is picked, so the rest of the form is seen in it. */
    val theme: AppTheme = AppTheme.System,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface OnboardingAction {
    /** First composition of the onboarding screen - the top of the activation funnel. */
    data object Started : OnboardingAction
    data class ThemeSelected(val theme: AppTheme) : OnboardingAction

    /** A section of the form the learner has now filled in. */
    data class StepCompleted(val step: String) : OnboardingAction

    data class ContinueClicked(
        val learningLanguage: Language,
        val nativeLanguage: Language,
        val level: LanguageLevel,
        val interests: Set<Interest>
    ) : OnboardingAction
}

sealed interface OnboardingEffect {
    /** The profile is saved and the starter decks are in the database. */
    data object Completed : OnboardingEffect
}

/**
 * Drives the final step of onboarding: persists the learner's profile, signs them in
 * anonymously, generates one starter deck per picked interest via Gemini, and stores
 * them locally before handing off to Home. Runs in [viewModelScope] so an in-flight
 * generation survives recomposition.
 */
@OptIn(ExperimentalUuidApi::class)
class OnboardingViewModel(
    private val authProvider: AuthProvider,
    private val authState: AuthState,
    private val deckGenerator: DeckGenerator,
    private val repository: DeckRepository,
    private val settings: SettingsRepository,
    private val analytics: AnalyticsService,
    private val userProperties: UserPropertiesRefresher,
) : ViewModel() {

    private val status = MutableStateFlow(OnboardingUiState(theme = settings.theme.value))

    val uiState: StateFlow<OnboardingUiState> = combine(status, settings.theme) { status, theme ->
        status.copy(theme = theme)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), status.value)

    private val _effects = Channel<OnboardingEffect>(Channel.BUFFERED)
    val effects: Flow<OnboardingEffect> = _effects.receiveAsFlow()

    fun onAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Started -> onOnboardingStarted()

            is OnboardingAction.ThemeSelected -> settings.setTheme(action.theme)

            is OnboardingAction.StepCompleted -> onStepCompleted(action.step)

            is OnboardingAction.ContinueClicked -> completeOnboarding(
                action.learningLanguage,
                action.nativeLanguage,
                action.level,
                action.interests
            )
        }
    }

    /** Steps already reported, so revising an earlier answer doesn't re-report it. */
    private val reportedSteps = mutableSetOf<String>()
    private var startReported = false

    private fun onOnboardingStarted() {
        if (startReported) return
        startReported = true
        analytics.logEvent(AnalyticsEvents.TUTORIAL_BEGIN)
    }

    /**
     * A section the learner has now filled in. Reported once per step, so the funnel measures how
     * far people get rather than how often they change their mind.
     *
     * The appearance step is not reported: the theme always has a value (System), so it has no
     * empty-to-filled transition to observe.
     */
    private fun onStepCompleted(step: String) {
        if (!reportedSteps.add(step)) return
        analytics.logOnboardingStepCompleted(step)
    }

    /**
     * Invoked when the user taps Continue. On success the profile is saved, an anonymous
     * account exists, and one AI-generated deck per interest is in the database; only then
     * is onboarding marked complete and [OnboardingEffect.Completed] sent. Any failure surfaces
     * as an error message and leaves onboarding incomplete so the user can retry.
     */
    private fun completeOnboarding(
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        interests: Set<Interest>
    ) {
        if (status.value.isLoading) return
        viewModelScope.launch {
            status.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                runSuspendCatching {
                    // Persist the learner's profile. Theme was saved when it was picked.
                    settings.learningLanguage = learningLanguage
                    settings.nativeLanguage = nativeLanguage
                    settings.level = level
                    settings.interests = interests

                    // Ensure an account exists before generating and storing content.
                    authProvider.signInAnonymouslySuspend()
                    authState.refresh()
                    analytics.logLogin(method = "anonymous")
                    delay(500)

                    createStarterDecks(interests, learningLanguage, nativeLanguage, level)

                    settings.onboardingCompleted = true
                    analytics.logTutorialComplete(
                        learningLanguage = learningLanguage.code,
                        nativeLanguage = nativeLanguage.code,
                        level = level.code,
                        interestsCount = interests.size
                    )
                    // The one moment the profile goes from empty to complete inside a session, so the
                    // startup snapshot taken in App.kt is already stale.
                    userProperties.refresh()
                    _effects.send(OnboardingEffect.Completed)
                }.onFailure { e ->
                    KmpLogger.d("OnboardingViewModel", e.message ?: "empty")
                    val message = e.message ?: getString(Res.string.error_generic)
                    status.update { it.copy(errorMessage = message) }
                }
            } finally {
                status.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * Generates one themed deck per interest and persists each with its cards atomically.
     * This is the longest wait a new learner ever sits through, so it is timed and its
     * shortfall counted - the model returning fewer decks than interests is otherwise silent.
     */
    private suspend fun createStarterDecks(
        interests: Set<Interest>,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel
    ) {
        val generationStartedAt = currentTimeMillis()
        val generatedDecks = deckGenerator.generateDeckByTitlesSuspend(
            interests.toList().map { it.topic }, learningLanguage, nativeLanguage, level
        )
        analytics.logStarterDecksGenerated(
            deckCount = generatedDecks.size,
            failedCount = (interests.size - generatedDecks.size).coerceAtLeast(0),
            durationMs = currentTimeMillis() - generationStartedAt
        )
        generatedDecks.forEach { (interest, generatedCards) ->
            val deckId = Uuid.random().toString()
            repository.createDeckWithCards(
                Deck(
                    id = deckId,
                    name = getString(interest.nameResource()),
                    cardsToReview = 0,
                    totalCards = 0,
                    progressPercent = 0,
                    sourceType = DeckSource.AIGenerated,
                    learningLanguage = learningLanguage,
                    nativeLanguage = nativeLanguage,
                ),
                generatedCards.map { generated ->
                    Card(
                        id = Uuid.random().toString(),
                        deckId = deckId,
                        word = generated.word,
                        transcription = generated.transcription,
                        translation = generated.translation,
                        description = generated.description,
                    )
                }
            )
            // origin=onboarding is what keeps these out of the method-demand reports.
            // Without it every new learner would look like they chose AI up to ten times.
            analytics.logDeckCreated(
                method = DeckCreationMethod.AI,
                cardCount = generatedCards.size,
                isFirstDeck = false,
                origin = AnalyticsParams.ORIGIN_ONBOARDING
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
