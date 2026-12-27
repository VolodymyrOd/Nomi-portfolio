package com.nomi.app.feature.study.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.NomiToast
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.domain.study.StudyCompletion
import com.nomi.app.core.domain.study.StudyProgress
import com.nomi.app.core.domain.study.StudySession
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.core.model.StudyStage
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.feature.study.ui.components.DailyGoalCelebration
import com.nomi.app.feature.study.ui.components.LearningPathCard
import com.nomi.app.feature.study.ui.components.PracticeDialog
import com.nomi.app.feature.study.ui.components.StudyRatingButtons
import com.nomi.app.feature.study.ui.components.StudyStageDialog
import com.nomi.app.feature.study.ui.tabs.RevealState
import com.nomi.app.feature.study.ui.tabs.SwipeableFlashCardStack
import com.nomi.app.feature.study.ui.tabs.TappedSection
import com.nomi.app.feature.study.ui.tabs.TypingCardView
import com.nomi.app.feature.study.ui.tabs.backText
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_done
import com.nomi.app.resources.study_cards_left
import com.nomi.app.resources.study_deck_archived_toast
import com.nomi.app.resources.study_hint_rate
import com.nomi.app.resources.study_hint_tap_more
import com.nomi.app.resources.study_hint_tap_reveal
import com.nomi.app.resources.study_remaining_continue
import com.nomi.app.resources.study_remaining_message
import com.nomi.app.resources.study_remaining_title
import com.nomi.app.resources.study_stage_cards
import com.nomi.app.resources.study_stage_cards_done_continue
import com.nomi.app.resources.study_stage_cards_done_message
import com.nomi.app.resources.study_stage_cards_done_title
import com.nomi.app.resources.study_stage_typing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Study screen for flashcard sessions
 * Features: swipeable card stack, two-stage tap-to-reveal, always-visible rating buttons
 *
 * Gestures: swipe left = Again · swipe up = Good · swipe right = Easy
 */
@Composable
fun StudyRoute(
    viewModel: StudyViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPractice: (PracticeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Name of a deck that just auto-archived because its last word was learned; drives a
    // transient toast. Cleared when the toast finishes.
    var archivedDeckName by remember { mutableStateOf<String?>(null) }
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is StudyEffect.DeckArchived -> archivedDeckName = effect.deckName
        }
    }

    // Coming back from the background must re-sync the top bar: streak and today's
    // count are computed against the clock, so they go stale while hidden (e.g. over
    // midnight). Also fires on first entry, which is a harmless double-load.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAction(StudyAction.Resumed)
    }

    StudyScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onNavigateToPractice = onNavigateToPractice,
        modifier = modifier,
        archivedDeckName = archivedDeckName,
        onArchivedToastDismiss = { archivedDeckName = null }
    )
}

@Composable
fun StudyScreen(
    uiState: StudyUiState,
    onAction: (StudyAction) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToPractice: (PracticeMode) -> Unit,
    modifier: Modifier = Modifier,
    archivedDeckName: String? = null,
    onArchivedToastDismiss: () -> Unit = {}
) {
    val session = uiState.session

    // The stage decides what's on screen: flashcards, or typing in Hard mode. Extra
    // practice is a screen of its own (see [PracticeScreen]) precisely so it can't be
    // confused with the learning flow that moves progress.
    val flashcardItem = if (uiState.stage == StudyStage.Cards) session.currentItem else null
    val typingItem = if (uiState.stage == StudyStage.Typing) session.currentItem else null

    val currentCard = flashcardItem?.card
    val remainingCards = session.remainingCards

    // Sections the current flashcard actually has content for. A missing section is never
    // rendered, so it counts as already revealed for reveal-order and hint purposes.
    // Description and example share a single hidden section on the card face, so either
    // one being present means there is something to reveal there.
    val hasDescription = currentCard != null &&
        (!currentCard.description.isNullOrBlank() || !currentCard.example.isNullOrBlank())
    val hasBack = flashcardItem != null && flashcardItem.card.backText(flashcardItem.front).isNotBlank()

    // Reveal state is per-card view state. Keying on the flashcard session's studied count
    // resets it after each rating (including "Again", which re-shows the same card). Also
    // keying on the current item key (card + direction) recomputes the initial
    // hidden/revealed flags once the cards finish loading — otherwise the first card
    // latches the empty-session defaults (item == null -> both sections pre-revealed) and
    // never hides them.
    var revealState by remember(session.cardsStudied, flashcardItem?.key) {
        mutableStateOf(
            RevealState(
                descriptionRevealed = !hasDescription,
                translationRevealed = !hasBack
            )
        )
    }

    // Set by the rating buttons; consumed by the stack so button presses
    // play the same fling-off animation as a physical swipe.
    var pendingSwipe by remember { mutableStateOf<CardRating?>(null) }
    // Progress is shown per-day, not per-session: fold in the reviews already done today
    // so closing and reopening mid-day keeps the count instead of restarting at zero.
    val cardsStudied = uiState.studiedTodayBaseline + session.cardsStudied

    // The extra-practice picker, opened from the top bar's Practice button.
    var showPracticeDialog by remember { mutableStateOf(false) }

    // Fire the success animation exactly when a rating pushes today's total onto the daily
    // goal. Keyed on the session count alone so the late-arriving today-baseline (loaded
    // async from statistics) can't be mistaken for a crossing and celebrate on entry.
    var showGoalCelebration by remember { mutableStateOf(false) }
    var prevSessionStudied by remember { mutableStateOf(session.cardsStudied) }
    LaunchedEffect(session.cardsStudied) {
        val target = uiState.dailyTarget
        val prev = prevSessionStudied
        prevSessionStudied = session.cardsStudied
        if (target > 0 && session.cardsStudied > prev) {
            val before = uiState.studiedTodayBaseline + prev
            if (before < target && cardsStudied >= target) {
                showGoalCelebration = true
            }
        }
    }

    // Finishing everything left in the session is the other high point worth asking for a
    // store review at. Skipped while the celebration is up — the goal crossing and the last
    // card can land on the same rating, and the sheet must not cover the animation; that
    // overlay's own dismiss asks instead.
    LaunchedEffect(uiState.completion) {
        if (uiState.completion == StudyCompletion.AllDone && !showGoalCelebration) {
            onAction(StudyAction.HighPointReached)
        }
    }

    fun handleSectionTap(section: TappedSection) {
        revealState = revealState.withTappedSection(section)
    }

    // Once the stage's queue is exhausted the ViewModel derives what to offer next
    // (another pass, the typing stage, or all done). Dismissing the dialog falls back to
    // the completion card's "Done". Keyed on the session count, stage and learning path so
    // a restart, a stage transition or a path switch re-arms the dialog — each can change
    // what's still left to do.
    var stageDialogDismissed by remember(session.cardsStudied, uiState.stage, uiState.learningMode) {
        mutableStateOf(false)
    }

    Box(modifier = modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Shrink above the keyboard in typing mode so the card area gives way to
            // the IME (the typing view scrolls its hidden part); no-op when closed.
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        // Top bar: back, deck name with today's count, and the extra-practice entry point.
        StudyTopBar(
            deckName = uiState.deckName,
            cardsStudied = cardsStudied,
            dailyTarget = uiState.dailyTarget,
            streak = uiState.streakDays,
            onBackClick = onNavigateBack,
            onPracticeClick = { showPracticeDialog = true }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // The learning path: the Simple/Hard mode (switchable live), the stage stepper
        // with each stage's word count, and overall progress.
        LearningPathCard(
            learningMode = uiState.learningMode,
            stage = uiState.stage,
            totalWords = uiState.totalWords,
            cardsStageDone = uiState.progress.cardsStageDone,
            typingStageDone = uiState.progress.typingStageDone,
            cardsStageComplete = uiState.progress.cardsStageComplete,
            progressPercent = uiState.progress.stepsPercent,
            onSelectMode = { onAction(StudyAction.LearningModeSelected(it)) },
            onEnterTyping = { onAction(StudyAction.TypingStageRequested) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // What the area below is showing, and how much of it is left.
        StudySectionLabel(
            label =
                if (uiState.stage == StudyStage.Typing) stringResource(Res.string.study_stage_typing)
                else stringResource(Res.string.study_stage_cards),
            trailing = pluralStringResource(
                Res.plurals.study_cards_left, remainingCards, remainingCards
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Card stack area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when {
                flashcardItem != null -> SwipeableFlashCardStack(
                    items = session.items,
                    currentIndex = session.currentIndex,
                    // Label each card with its deck only in the mixed "All cards" session;
                    // a single-deck run already names the deck in the top bar.
                    deckNamesById = if (uiState.isAllCardsMode) uiState.deckNamesById else emptyMap(),
                    deckLanguagesById = uiState.deckLanguages,
                    revealState = revealState,
                    pendingSwipe = pendingSwipe,
                    onSectionTap = { handleSectionTap(it) },
                    onSwiped = { onAction(StudyAction.Rated(it)) },
                    onPendingSwipeConsumed = { pendingSwipe = null },
                    onSpeakWord = { onAction(StudyAction.SpeakRequested(it)) },
                    modifier = Modifier.fillMaxSize()
                )

                typingItem != null -> TypingCardView(
                    card = typingItem.card,
                    // Typing always drills production: the translation is the prompt,
                    // and the learner types the word in the learning language.
                    front = typingItem.front,
                    attempt = session.cardsStudied,
                    deckName = if (uiState.isAllCardsMode) uiState.deckNamesById[typingItem.card.deckId] else null,
                    onAnswered = { onAction(StudyAction.Rated(it)) },
                    onSpeakWord = { onAction(StudyAction.SpeakRequested(it)) },
                    language = uiState.deckLanguages[typingItem.card.deckId],
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                )

                uiState.isLoaded -> {
                    // The stage's queue is exhausted; the dialog above decides what's next,
                    // and this card is the fallback once it's dismissed.
                    CompletionCard(
                        cardsStudied = cardsStudied,
                        awaitingNewDayWords = uiState.progress.awaitingNewDayWords,
                        onDone = onNavigateBack
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Contextual hint — fixed height so the layout never jumps
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (flashcardItem != null) {
                Text(
                    text = when {
                        revealState.isFullyRevealed -> stringResource(Res.string.study_hint_rate)
                        // Only count sections the user can actually reveal; absent
                        // sections are pre-marked revealed and must not trigger "tap more".
                        (hasDescription && revealState.descriptionRevealed) ||
                            (hasBack && revealState.translationRevealed) -> stringResource(Res.string.study_hint_tap_more)
                        else -> stringResource(Res.string.study_hint_tap_reveal)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = NomiColors.TextTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (flashcardItem != null) {
            StudyRatingButtons(
                onRate = { rating ->
                    if (pendingSwipe != null) return@StudyRatingButtons
                    // "Easy"/"Good" claim the learner recalled the word, so the first press
                    // uncovers every hidden section at once to check that claim; only the
                    // second one rates. "Again" is an admission of not knowing, so it rates
                    // straight away.
                    if (rating != CardRating.Again && !revealState.translationRevealed) {
                        revealState = revealState.copy(
                            descriptionRevealed = true,
                            translationRevealed = true
                        )
                    } else {
                        // The stack replays this as a swipe, so the button is the only place
                        // the two input styles can still be told apart.
                        onAction(StudyAction.RatingButtonPressed)
                        pendingSwipe = rating
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(30.dp))
    }

        if (showGoalCelebration) {
            DailyGoalCelebration(
                cardsStudied = cardsStudied,
                onDismiss = {
                    showGoalCelebration = false
                    // Asked once the celebration has played out, never during it: the
                    // learner should see their own win before the store's sheet arrives.
                    onAction(StudyAction.HighPointReached)
                }
            )
        }

        // End-of-queue dialog. AllDone has no dialog: the completion card in the content
        // area already congratulates and its "Done" navigates back.
        val completion = uiState.completion
        if (!stageDialogDismissed) {
            when (completion) {
                is StudyCompletion.Remaining -> StudyStageDialog(
                    emoji = "💪",
                    title = stringResource(Res.string.study_remaining_title),
                    message = pluralStringResource(
                        Res.plurals.study_remaining_message,
                        completion.wordCount,
                        completion.wordCount
                    ),
                    primaryText = stringResource(Res.string.study_remaining_continue),
                    onPrimary = { onAction(StudyAction.ContinueWithRemaining) },
                    secondaryText = stringResource(Res.string.button_done),
                    onSecondary = onNavigateBack,
                    onDismiss = { stageDialogDismissed = true }
                )

                StudyCompletion.CardsStageDone -> StudyStageDialog(
                    emoji = "🎉",
                    title = stringResource(Res.string.study_stage_cards_done_title),
                    message = stringResource(Res.string.study_stage_cards_done_message),
                    primaryText = stringResource(Res.string.study_stage_cards_done_continue),
                    onPrimary = { onAction(StudyAction.TypingStageRequested) },
                    secondaryText = stringResource(Res.string.button_done),
                    onSecondary = onNavigateBack,
                    onDismiss = { stageDialogDismissed = true }
                )

                StudyCompletion.AllDone, null -> Unit
            }
        }

        if (showPracticeDialog) {
            PracticeDialog(
                // Cards practice unlocks once every word has passed both flashcard
                // directions, i.e. the cards stage is done in the learning path. Quiz and
                // typing need no unlock.
                cardsAvailable = uiState.progress.cardsStageComplete,
                onSelect = {
                    showPracticeDialog = false
                    onNavigateToPractice(it)
                },
                onDismiss = { showPracticeDialog = false }
            )
        }

        NomiToast(
            message = archivedDeckName?.let {
                stringResource(Res.string.study_deck_archived_toast, it)
            },
            onDismiss = onArchivedToastDismiss
        )
    }
}

@Preview
@Composable
private fun StudyScreenLightPreview() {
    NomiPreview {
        StudyScreen(
            uiState = StudyUiState(
                deckName = PreviewData.deck.name,
                session = StudySession(PreviewData.studyItems),
                streakDays = 7,
                studiedTodayBaseline = 18,
                dailyTarget = 40,
                deckLanguages = mapOf(PreviewData.deck.id to PreviewData.deck.learningLanguage),
                totalWords = PreviewData.cards.size,
                progress = StudyProgress(stepsPercent = 35, cardsStageDone = 1),
                isLoaded = true
            ),
            onAction = {},
            onNavigateBack = {},
            onNavigateToPractice = {}
        )
    }
}

@Preview
@Composable
private fun StudyScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        StudyScreen(
            uiState = StudyUiState(
                deckName = PreviewData.deck.name,
                session = StudySession(PreviewData.studyItems),
                streakDays = 7,
                studiedTodayBaseline = 18,
                dailyTarget = 40,
                deckLanguages = mapOf(PreviewData.deck.id to PreviewData.deck.learningLanguage),
                totalWords = PreviewData.cards.size,
                progress = StudyProgress(stepsPercent = 35, cardsStageDone = 1),
                isLoaded = true
            ),
            onAction = {},
            onNavigateBack = {},
            onNavigateToPractice = {}
        )
    }
}
