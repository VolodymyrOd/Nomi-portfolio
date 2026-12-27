package com.nomi.app.feature.study.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_done
import com.nomi.app.resources.study_completion_awaiting_new_day
import com.nomi.app.resources.study_completion_reviewed_count
import com.nomi.app.resources.study_completion_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Caption above the card area naming what is on screen, with the stage's remaining count
 * on the right. Practice has no count — its queue reshuffles endlessly.
 */
@Composable
internal fun StudySectionLabel(
    label: String,
    trailing: String?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            ),
            color = NomiColors.TextSecondary
        )
        if (trailing != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(NomiColors.SurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = NomiColors.TextSecondary
                )
            }
        }
    }
}

/**
 * Completion card when all cards are studied. [awaitingNewDayWords] words passed every
 * step in this run but still need a confirming "Easy" on a later day before they count as
 * learned — said out loud here, because otherwise finishing everything and seeing the words
 * still unlearned looks like a bug.
 */
@Composable
internal fun CompletionCard(
    cardsStudied: Int,
    awaitingNewDayWords: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    NomiCard(modifier = modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 32.dp)
        ) {
            Text(
                text = "🎉",
                style = MaterialTheme.typography.displayLarge
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.study_completion_title),
                style = MaterialTheme.typography.headlineMedium,
                color = NomiColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = pluralStringResource(Res.plurals.study_completion_reviewed_count, cardsStudied, cardsStudied),
                style = MaterialTheme.typography.bodyLarge,
                color = NomiColors.TextSecondary
            )
            if (awaitingNewDayWords > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pluralStringResource(
                        Res.plurals.study_completion_awaiting_new_day,
                        awaitingNewDayWords,
                        awaitingNewDayWords
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NomiColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            NomiPrimaryButton(
                text = stringResource(Res.string.button_done),
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(0.6f)
            )
        }
    }
}
