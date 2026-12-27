package com.nomi.app.feature.study.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nomi.app.core.designsystem.components.NomiSecondaryButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.study_practice_cards
import com.nomi.app.resources.study_practice_cards_hint
import com.nomi.app.resources.study_practice_extra
import com.nomi.app.resources.study_practice_quiz
import com.nomi.app.resources.study_practice_quiz_hint
import com.nomi.app.resources.study_practice_subtitle
import com.nomi.app.resources.study_practice_typing
import com.nomi.app.resources.study_practice_typing_hint
import org.jetbrains.compose.resources.stringResource

/**
 * The extra-practice picker behind the top bar's "Practice" button. Each format drills the
 * session's words in a different shape and none of them touch SRS progress — which the
 * subtitle says outright, since that is the one thing the learner needs to trust before
 * tapping in.
 *
 * Picking a format leaves the study screen for [PracticeScreen], so the drill can't be
 * mistaken for the learning flow — there is no deck progress on it at all.
 *
 * Quiz and typing are always offered. [cardsAvailable] holds the flashcard drill back
 * until the cards stage is finished: before that the learner still has flashcards in the
 * main flow, where they do move progress, and an identical-looking drill that doesn't
 * would be the confusing option.
 */
@Composable
fun PracticeDialog(
    cardsAvailable: Boolean,
    onSelect: (PracticeMode) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(NomiColors.Surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(Res.string.study_practice_extra),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(Res.string.study_practice_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            PracticeOption(
                emoji = "🎯",
                title = stringResource(Res.string.study_practice_quiz),
                description = stringResource(Res.string.study_practice_quiz_hint),
                onClick = { onSelect(PracticeMode.Quiz) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            PracticeOption(
                emoji = "⌨️",
                title = stringResource(Res.string.study_practice_typing),
                description = stringResource(Res.string.study_practice_typing_hint),
                onClick = { onSelect(PracticeMode.Typing) }
            )

            // Last, so unlocking it appends an option instead of shifting the two the
            // learner already knows the position of.
            if (cardsAvailable) {
                Spacer(modifier = Modifier.height(10.dp))
                PracticeOption(
                    emoji = "🃏",
                    title = stringResource(Res.string.study_practice_cards),
                    description = stringResource(Res.string.study_practice_cards_hint),
                    onClick = { onSelect(PracticeMode.Cards) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            NomiSecondaryButton(
                text = stringResource(Res.string.button_cancel),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** One selectable practice format. */
@Composable
private fun PracticeOption(
    emoji: String,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NomiColors.SurfaceVariant)
            .border(
                width = 1.dp,
                color = NomiColors.CardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NomiColors.Surface),
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoji, style = MaterialTheme.typography.titleMedium)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextSecondary
            )
        }
    }
}
