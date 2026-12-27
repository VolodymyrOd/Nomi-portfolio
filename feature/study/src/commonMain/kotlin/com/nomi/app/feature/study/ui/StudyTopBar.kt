package com.nomi.app.feature.study.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.BackButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.resources.Res
import com.nomi.app.resources.study_card_progress_format
import com.nomi.app.resources.study_practice_button
import org.jetbrains.compose.resources.stringResource

/**
 * Study screen top bar: where you are (deck, today's count, streak) on the left, and the
 * only control that isn't part of the learning flow — extra practice — on the right.
 */
@Composable
internal fun StudyTopBar(
    deckName: String,
    cardsStudied: Int,
    dailyTarget: Int,
    streak: Int,
    onBackClick: () -> Unit,
    onPracticeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackButton(onClick = onBackClick)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = deckName,
                style = MaterialTheme.typography.headlineSmall,
                color = NomiColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Show the card you're currently on. Once the daily target is passed the
                // denominator grows with it, so the real studied count is shown instead of
                // being clamped to the target (e.g. "Card 26 of 26 today", never "21 of 20").
                Text(
                    text = stringResource(
                        Res.string.study_card_progress_format,
                        cardsStudied,
                        dailyTarget,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = NomiColors.TextSecondary
                )
                if (streak > 0) {
                    Text(
                        text = "🔥 $streak",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = NomiColors.StreakOrange
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        PracticeButton(onClick = onPracticeClick)
    }
}

/** Opens the extra-practice picker, which leaves this screen for a drill of its own. */
@Composable
internal fun PracticeButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(NomiColors.Surface)
            .border(
                width = 1.dp,
                color = NomiColors.CardBorder,
                shape = RoundedCornerShape(100.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.study_practice_button),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = NomiColors.TextPrimary
        )
    }
}
