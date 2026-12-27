package com.nomi.app.feature.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.resources.Res
import com.nomi.app.resources.home_all_caught_up
import com.nomi.app.resources.home_cards_waiting
import com.nomi.app.resources.home_hero_greeting
import com.nomi.app.resources.home_start_studying
import com.nomi.app.resources.home_title
import com.nomi.app.resources.home_today
import com.nomi.app.resources.nomi_logo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Home header: brand avatar + name on the left, streak pill on the right.
 */
@Composable
internal fun HomeHeader(
    streak: Int,
    onStreakClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(Res.drawable.nomi_logo),
                contentDescription = "Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
            )

            Text(
                text = "Nomi",
                style = MaterialTheme.typography.headlineMedium,
                color = NomiColors.TextPrimary
            )
        }

        StreakPill(streak = streak, onClick = onStreakClick)
    }
}

/** Small pill in the header showing the current day streak. Tapping it opens statistics. */
@Composable
internal fun StreakPill(streak: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .background(NomiColors.StreakBg.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "🔥",
            style = MaterialTheme.typography.labelMedium
        )
        Text(
            text = streak.toString(),
            style = NomiTextStyles.chip,
            color = NomiColors.StreakOrange
        )
    }
}

/**
 * Gradient study hero: greeting, cards-waiting count, a "start studying" call to action, and
 * the day's review progress. When there is nothing due it shows an "all caught up" state and
 * dims the button.
 */
@Composable
internal fun HeroStudyCard(
    cardCount: Int,
    reviewsToday: Int,
    dailyTarget: Int,
    onStudyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasCards = cardCount > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
                )
            )
            .padding(22.dp)
    ) {
        Column {
            Text(
                text = stringResource(Res.string.home_hero_greeting),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.home_title),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (hasCards) cardCount.toString() else "🎉",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp, lineHeight = 50.sp),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (hasCards) Res.string.home_cards_waiting else Res.string.home_all_caught_up
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                StartStudyingButton(enabled = hasCards, onClick = onStudyClick)
            }

            Spacer(modifier = Modifier.height(20.dp))

            HeroTodayRow(current = reviewsToday, target = dailyTarget)
        }
    }
}

/** White pill CTA inside the hero. Dims and ignores taps when there's nothing to study. */
@Composable
internal fun StartStudyingButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = if (isPressed && enabled) 0.94f else 1f

    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color.Black.copy(alpha = 0.15f),
                spotColor = Color.Black.copy(alpha = 0.15f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = if (enabled) 1f else 0.55f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(Res.string.home_start_studying),
            style = MaterialTheme.typography.labelLarge,
            color = NomiColors.AccentBlue
        )
    }
}

/** "Today [progress bar] current/target" row at the bottom of the hero. */
@Composable
internal fun HeroTodayRow(
    current: Int,
    target: Int,
    modifier: Modifier = Modifier
) {
    val fraction = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.home_today),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(Color.White.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.White)
            )
        }
        Text(
            text = "$current/$target",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}
