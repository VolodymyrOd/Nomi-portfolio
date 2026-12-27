package com.nomi.app.feature.study.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.domain.study.QuizEngine
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.feature.study.ui.Constants.ADVANCE_DELAY_MILLIS
import com.nomi.app.feature.study.ui.components.StudyPromptCard
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_continue
import com.nomi.app.resources.quiz_choose_translation
import com.nomi.app.resources.quiz_choose_word
import com.nomi.app.resources.quiz_correct_label
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.random.Random


/**
 * Multiple-choice question for the current card: the front text as the prompt and
 * up to four answers to pick from. A correct pick glows and auto-advances as Good;
 * a wrong pick reveals the correct choice and continues as Again.
 */
@Composable
fun QuizCardView(
    card: Card,
    front: ResolvedCardFront,
    pool: List<Card>,
    attempt: Int,
    deckName: String?,
    onAnswered: (CardRating) -> Unit,
    onSpeakWord: (Card) -> Unit,
    modifier: Modifier = Modifier,
    language: Language? = null
) {
    // Keyed on card + attempt so "Again" re-asks the same card with reshuffled choices.
    val choices = remember(card.id, attempt) {
        QuizEngine.buildChoices(card, pool, front, Random(card.id.hashCode() * 31 + attempt))
    }
    var selected by remember(card.id, attempt) { mutableStateOf<String?>(null) }
    val isCorrect = selected != null && QuizEngine.isChoiceCorrect(card, front, selected!!)

    LaunchedEffect(selected) {
        if (selected != null && isCorrect) {
            delay(ADVANCE_DELAY_MILLIS)
            onAnswered(CardRating.Good)
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StudyPromptCard(
            card = card,
            front = front,
            deckName = deckName,
            instruction = stringResource(
                if (front == ResolvedCardFront.Word) {
                    Res.string.quiz_choose_translation
                } else {
                    Res.string.quiz_choose_word
                }
            ),
            onSpeakWord = onSpeakWord,
            language = language
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            choices.forEach { choice ->
                val choiceIsCorrect = QuizEngine.isChoiceCorrect(card, front, choice)
                val background = when {
                    selected == null -> NomiColors.Surface
                    choiceIsCorrect -> NomiColors.RatingEasyBg
                    choice == selected -> NomiColors.RatingAgainBg
                    else -> NomiColors.Surface
                }
                val textColor = when {
                    selected == null -> NomiColors.TextPrimary
                    choiceIsCorrect -> NomiColors.RatingEasy
                    choice == selected -> NomiColors.RatingAgain
                    else -> NomiColors.TextTertiary
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(background)
                        .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(16.dp))
                        .clickable(enabled = selected == null) { selected = choice }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = choice,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Fixed-height slot so the continue button doesn't jump the layout in.
        Spacer(modifier = Modifier.height(12.dp))
        if (selected != null && !isCorrect) {
            NomiPrimaryButton(
                text = stringResource(Res.string.button_continue),
                onClick = { onAnswered(CardRating.Again) },
                modifier = Modifier.fillMaxWidth()
            )
        } else if (selected != null) {
            Text(
                text = stringResource(Res.string.quiz_correct_label),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.RatingEasy
            )
        }
    }
}
