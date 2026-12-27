package com.nomi.app.feature.study.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.BackButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.domain.study.StudySession
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.feature.study.ui.components.StudyRatingButtons
import com.nomi.app.feature.study.ui.tabs.QuizCardView
import com.nomi.app.feature.study.ui.tabs.RevealState
import com.nomi.app.feature.study.ui.tabs.SwipeableFlashCardStack
import com.nomi.app.feature.study.ui.tabs.TappedSection
import com.nomi.app.feature.study.ui.tabs.TypingCardView
import com.nomi.app.feature.study.ui.tabs.backText
import com.nomi.app.resources.Res
import com.nomi.app.resources.study_hint_rate
import com.nomi.app.resources.study_hint_tap_more
import com.nomi.app.resources.study_hint_tap_reveal
import com.nomi.app.resources.study_practice_answered
import com.nomi.app.resources.study_practice_extra
import com.nomi.app.resources.study_practice_subtitle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Extra practice, on its own screen.
 *
 * It shows no deck progress by design: nothing answered here moves the learning path, the
 * stage counts or the deck percent, and putting a progress bar on top of that would promise
 * otherwise. The header says so outright, and the only figure on screen counts the answers
 * given in this run.
 *
 * The queue never runs out — it reshuffles — so there is no completion state either. The
 * learner leaves with the back button.
 */
@Composable
fun PracticeRoute(
    viewModel: PracticeViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PracticeScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun PracticeScreen(
    uiState: PracticeUiState,
    onAction: (PracticeAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session = uiState.session
    val item = session.currentItem

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        PracticeTopBar(
            deckName = uiState.deckName,
            answered = uiState.answered,
            onBackClick = onNavigateBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (item != null) {
                when (uiState.mode) {
                    PracticeMode.Quiz -> QuizCardView(
                        card = item.card,
                        front = item.front,
                        // Distractors come from every word, not just the ones still in the
                        // queue, so the options stay varied as words are learned.
                        pool = uiState.quizPool,
                        attempt = session.cardsStudied,
                        deckName =
                            if (uiState.isAllCardsMode) uiState.deckNamesById[item.card.deckId]
                            else null,
                        onAnswered = { onAction(PracticeAction.Rated(it)) },
                        onSpeakWord = { onAction(PracticeAction.SpeakRequested(it)) },
                        language = uiState.deckLanguages[item.card.deckId],
                        // Question views read top-down, so anchor them to the top instead
                        // of the box's centered default.
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                    )

                    PracticeMode.Cards -> PracticeFlashcards(
                        uiState = uiState,
                        onAction = onAction,
                        modifier = Modifier.fillMaxSize()
                    )

                    PracticeMode.Typing -> TypingCardView(
                        card = item.card,
                        // Always the translation up front (see the queue builder), so this
                        // drills production just like the typing stage does.
                        front = item.front,
                        attempt = session.cardsStudied,
                        deckName =
                            if (uiState.isAllCardsMode) uiState.deckNamesById[item.card.deckId]
                            else null,
                        onAnswered = { onAction(PracticeAction.Rated(it)) },
                        onSpeakWord = { onAction(PracticeAction.SpeakRequested(it)) },
                        language = uiState.deckLanguages[item.card.deckId],
                        // Reads top-down like the quiz, so anchor it to the top.
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

/**
 * The flashcard format: the same stack, reveal behaviour and rating buttons as the learning
 * flow, wired to the practice session so ratings only reshuffle the queue.
 */
@Composable
private fun PracticeFlashcards(
    uiState: PracticeUiState,
    onAction: (PracticeAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val session = uiState.session
    val item = session.currentItem ?: return

    // Sections this card actually has content for. A missing section is never rendered, so
    // it counts as already revealed for reveal-order and hint purposes.
    val hasDescription = !item.card.description.isNullOrBlank()
    val hasBack = item.card.backText(item.front).isNotBlank()

    // Per-card view state: keying on the answer count resets it after each rating
    // (including "Again", which re-shows the same card), and on the item key so the flags
    // recompute when the card changes.
    var revealState by remember(session.cardsStudied, item.key) {
        mutableStateOf(
            RevealState(
                descriptionRevealed = !hasDescription,
                translationRevealed = !hasBack
            )
        )
    }

    // Set by the rating buttons; consumed by the stack so button presses play the same
    // fling-off animation as a physical swipe.
    var pendingSwipe by remember { mutableStateOf<CardRating?>(null) }

    Column(modifier = modifier) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            SwipeableFlashCardStack(
                items = session.items,
                currentIndex = session.currentIndex,
                deckNamesById = if (uiState.isAllCardsMode) uiState.deckNamesById else emptyMap(),
                deckLanguagesById = uiState.deckLanguages,
                revealState = revealState,
                pendingSwipe = pendingSwipe,
                onSectionTap = { section: TappedSection ->
                    revealState = revealState.withTappedSection(section)
                },
                onSwiped = { onAction(PracticeAction.Rated(it)) },
                onPendingSwipeConsumed = { pendingSwipe = null },
                onSpeakWord = { onAction(PracticeAction.SpeakRequested(it)) },
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Contextual hint — fixed height so the layout never jumps.
        Box(
            modifier = Modifier.fillMaxWidth().height(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = when {
                    revealState.isFullyRevealed -> stringResource(Res.string.study_hint_rate)
                    // Only count sections the user can actually reveal; absent sections are
                    // pre-marked revealed and must not trigger "tap more".
                    (hasDescription && revealState.descriptionRevealed) ||
                        (hasBack && revealState.translationRevealed) ->
                        stringResource(Res.string.study_hint_tap_more)
                    else -> stringResource(Res.string.study_hint_tap_reveal)
                },
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextTertiary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        StudyRatingButtons(
            onRate = { if (pendingSwipe == null) pendingSwipe = it }
        )
    }
}

/**
 * Practice header: what this is, and the promise that it costs nothing. The answer counter
 * replaces the study screen's daily/deck figures — it measures effort, not progress.
 */
@Composable
private fun PracticeTopBar(
    deckName: String,
    answered: Int,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackButton(onClick = onBackClick)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.study_practice_extra),
                    style = MaterialTheme.typography.headlineSmall,
                    color = NomiColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = deckName,
                    style = MaterialTheme.typography.labelSmall,
                    color = NomiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (answered > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(NomiColors.AccentBlueBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = pluralStringResource(
                            Res.plurals.study_practice_answered, answered, answered
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = NomiColors.AccentBlue
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = stringResource(Res.string.study_practice_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextTertiary
            )
        }
    }
}

@Preview
@Composable
private fun PracticeScreenLightPreview() {
    NomiPreview {
        PracticeScreen(
            uiState = PracticeUiState(
                mode = PracticeMode.Quiz,
                deckName = PreviewData.deck.name,
                session = StudySession(PreviewData.studyItems),
                quizPool = PreviewData.cards,
                deckLanguages = mapOf(PreviewData.deck.id to PreviewData.deck.learningLanguage),
                answered = 4,
                isLoaded = true
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun PracticeScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        PracticeScreen(
            uiState = PracticeUiState(
                mode = PracticeMode.Quiz,
                deckName = PreviewData.deck.name,
                session = StudySession(PreviewData.studyItems),
                quizPool = PreviewData.cards,
                deckLanguages = mapOf(PreviewData.deck.id to PreviewData.deck.learningLanguage),
                answered = 4,
                isLoaded = true
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
