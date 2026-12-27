package com.nomi.app.feature.study.ui.tabs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.components.NomiSecondaryButton
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.domain.study.QuizEngine
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.feature.study.ui.Constants.ADVANCE_DELAY_MILLIS
import com.nomi.app.feature.study.ui.components.StudyPromptCard
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_check
import com.nomi.app.resources.button_continue
import com.nomi.app.resources.button_skip
import com.nomi.app.resources.quiz_correct_label
import com.nomi.app.resources.quiz_wrong_format
import com.nomi.app.resources.typing_placeholder
import com.nomi.app.resources.typing_type_translation
import com.nomi.app.resources.typing_type_word
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource


/**
 * Typing exercise for the current card: the front text as the prompt and a free-text
 * field. Any listed answer variant counts; a correct answer auto-advances as Good,
 * a wrong one reveals the expected answer and continues as Again.
 */
@Composable
fun TypingCardView(
    card: Card,
    front: ResolvedCardFront,
    attempt: Int,
    deckName: String?,
    onAnswered: (CardRating) -> Unit,
    onSpeakWord: (Card) -> Unit,
    modifier: Modifier = Modifier,
    language: Language? = null
) {
    var typed by remember(card.id, attempt) { mutableStateOf("") }
    var submitted by remember(card.id, attempt) { mutableStateOf(false) }
    val isCorrect = submitted && QuizEngine.isTypedCorrect(card, front, typed)

    LaunchedEffect(submitted) {
        if (submitted && isCorrect) {
            delay(ADVANCE_DELAY_MILLIS)
            onAnswered(CardRating.Good)
        }
    }

    val scrollState = rememberScrollState()
    // When the keyboard opens, the available height shrinks; scroll to the bottom so
    // the input and Check button stay visible and the top of the prompt card is what
    // gets hidden. The IME animates in over several frames (maxValue keeps growing),
    // so follow it until the layout settles instead of scrolling once too early.
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            var target = -1
            while (scrollState.maxValue != target) {
                target = scrollState.maxValue
                scrollState.animateScrollTo(target)
            }
        }
    }

    Column(
        modifier = modifier.verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StudyPromptCard(
            card = card,
            front = front,
            deckName = deckName,
            instruction = stringResource(
                if (front == ResolvedCardFront.Word) {
                    Res.string.typing_type_translation
                } else {
                    Res.string.typing_type_word
                }
            ),
            onSpeakWord = onSpeakWord,
            language = language
        )

        Spacer(modifier = Modifier.height(16.dp))

        NomiTextField(
            value = typed,
            onValueChange = { if (!submitted) typed = it },
            placeholder = stringResource(Res.string.typing_placeholder),
            modifier = Modifier.fillMaxWidth(),
            maxLength = InputLimits.SHORT_TEXT_MAX_LENGTH
        )

        Spacer(modifier = Modifier.height(12.dp))

        when {
            !submitted -> {
                Row(Modifier.fillMaxWidth()) {
                    NomiSecondaryButton(
                        text = stringResource(Res.string.button_skip),
                        onClick = { onAnswered(CardRating.Again) },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    NomiPrimaryButton(
                        text = stringResource(Res.string.button_check),
                        onClick = { if (typed.isNotBlank()) submitted = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            isCorrect -> Text(
                text = stringResource(Res.string.quiz_correct_label),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.RatingEasy
            )
            else -> {
                Text(
                    text = stringResource(
                        Res.string.quiz_wrong_format, QuizEngine.answerText(card, front)
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = NomiColors.RatingAgain,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                NomiPrimaryButton(
                    text = stringResource(Res.string.button_continue),
                    onClick = { onAnswered(CardRating.Again) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}