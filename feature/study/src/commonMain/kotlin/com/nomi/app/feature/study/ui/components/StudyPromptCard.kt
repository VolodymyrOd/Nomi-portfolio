package com.nomi.app.feature.study.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.domain.study.QuizEngine
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.showsTranscription

/**
 * The shared question header of the active-recall modes: instruction line, the
 * prompted text, its transcription, and — when the prompt is the foreign word —
 * a speaker to hear it.
 *
 * Shares its chrome — the [DeckNameChip], the [NomiTextStyles.flashcardWord] prompt and
 * the [WordAccessoryRow] transcription/speaker — with [com.nomi.app.feature.study.ui.tabs.FlashCardFace],
 * so the word looks the same whether the learner is flipping, typing or picking a choice.
 */
@Composable
fun StudyPromptCard(
    card: Card,
    front: ResolvedCardFront,
    deckName: String?,
    instruction: String,
    onSpeakWord: (Card) -> Unit,
    language: Language? = null
) {
    NomiCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            if (deckName != null) {
                DeckNameChip(name = deckName)
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = instruction,
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            // The transcription and speaker travel with the foreign word only; see
            // StudyViewModel.speakWord and FlashCardFace for the same rule. The
            // transcription additionally depends on the language — most spellings say
            // enough on their own (see Language.showsTranscription).
            val transcription = card.transcription?.takeIf {
                it.isNotBlank() &&
                    front == ResolvedCardFront.Word &&
                    language?.showsTranscription == true
            }
            val onSpeak = { onSpeakWord(card) }.takeIf { front == ResolvedCardFront.Word }
            StudyWordBlock(
                text = QuizEngine.promptText(card, front),
                style = NomiTextStyles.flashcardWord,
                transcription = transcription,
                onSpeakWord = onSpeak
            )
        }
    }
}
