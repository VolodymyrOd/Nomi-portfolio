package com.nomi.app.feature.study.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.CardRating
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_rating_again
import com.nomi.app.resources.button_rating_easy
import com.nomi.app.resources.button_rating_good
import org.jetbrains.compose.resources.stringResource

/**
 * The three-way rating row under a flashcard, shared by the learning flow and by extra
 * practice so both rate the same way. Always visible and active while a card is on screen,
 * regardless of reveal state; the arrows teach the matching swipe direction.
 *
 * Typing and quiz rate implicitly from the answer, so they get no button row.
 */
@Composable
fun StudyRatingButtons(
    onRate: (CardRating) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudyRatingButton(
            text = stringResource(Res.string.button_rating_again),
            arrow = "←",
            onClick = { onRate(CardRating.Again) },
            backgroundColor = NomiColors.RatingAgainBg,
            textColor = NomiColors.RatingAgain,
            modifier = Modifier.weight(1f)
        )

        StudyRatingButton(
            text = stringResource(Res.string.button_rating_good),
            arrow = "↑",
            onClick = { onRate(CardRating.Good) },
            textColor = Color.White,
            isGradient = true,
            modifier = Modifier.weight(1f)
        )

        StudyRatingButton(
            text = stringResource(Res.string.button_rating_easy),
            arrow = "→",
            arrowLeading = false,
            onClick = { onRate(CardRating.Easy) },
            backgroundColor = NomiColors.RatingEasyBg,
            textColor = NomiColors.RatingEasy,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Rating button with a directional arrow hint and a single text label
 * (no time-interval subtitles).
 */
@Composable
private fun StudyRatingButton(
    text: String,
    arrow: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    textColor: Color = Color.White,
    isGradient: Boolean = false,
    arrowLeading: Boolean = true
) {
    val backgroundModifier = if (isGradient) {
        Modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
            )
        )
    } else {
        Modifier.background(backgroundColor)
    }

    Box(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(backgroundModifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (arrowLeading) ArrowLabel(arrow, textColor)
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
            if (!arrowLeading) ArrowLabel(arrow, textColor)
        }
    }
}

@Composable
private fun ArrowLabel(arrow: String, color: Color) {
    Text(
        text = arrow,
        style = MaterialTheme.typography.titleMedium,
        color = color.copy(alpha = 0.65f)
    )
}
