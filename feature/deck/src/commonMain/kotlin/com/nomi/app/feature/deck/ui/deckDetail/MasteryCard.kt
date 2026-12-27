package com.nomi.app.feature.deck.ui.deckDetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.resources.Res
import com.nomi.app.resources.deck_detail_legend_learned_format
import com.nomi.app.resources.deck_detail_legend_learning_format
import com.nomi.app.resources.deck_detail_legend_new_format
import com.nomi.app.resources.deck_detail_mastery_label
import org.jetbrains.compose.resources.stringResource

/**
 * Mastery progress card
 */
@Composable
internal fun MasteryCard(
    progressPercent: Int,
    learnedCount: Int,
    learningCount: Int,
    newCount: Int,
    modifier: Modifier = Modifier
) {
    NomiCard(modifier = modifier) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.deck_detail_mastery_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = NomiColors.TextPrimary
                )
                Text(
                    text = "$progressPercent%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.Success
                )
            }

            Spacer(modifier = Modifier.height(11.dp))

            // Progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(NomiColors.MasteryNew),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (learnedCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(learnedCount.toFloat())
                            .fillMaxHeight()
                            .background(NomiColors.MasteryLearned)
                    )
                }
                if (learningCount > 0) {
                    Box(
                        modifier = Modifier
                            .weight(learningCount.toFloat())
                            .fillMaxHeight()
                            .background(NomiColors.MasteryLearning)
                    )
                }
                // Unfilled remainder: weighted so the learned/learning segments take only
                // their real share of the bar instead of stretching across it.
                if (newCount > 0) {
                    Spacer(modifier = Modifier.weight(newCount.toFloat()))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendItem(
                    color = NomiColors.MasteryLearned,
                    label = stringResource(
                        Res.string.deck_detail_legend_learned_format,
                        learnedCount
                    )
                )
                LegendItem(
                    color = NomiColors.MasteryLearning,
                    label = stringResource(
                        Res.string.deck_detail_legend_learning_format,
                        learningCount
                    )
                )
                LegendItem(
                    color = NomiColors.MasteryNew,
                    label = stringResource(Res.string.deck_detail_legend_new_format, newCount)
                )
            }
        }
    }
}

@Composable
internal fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = NomiColors.TextSecondary
        )
    }
}
