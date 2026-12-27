package com.nomi.app.feature.home.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.Deck
import com.nomi.app.core.ui.resources.localizedDisplayName
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_study
import com.nomi.app.resources.deck_completed_badge
import com.nomi.app.resources.deck_summary_format
import com.nomi.app.resources.home_add_cards
import com.nomi.app.resources.home_cards_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Deck card for the home deck list.
 *
 * Layout: title + source/summary line on the left, a single trailing action on the right,
 * and a thin mastery progress bar spanning the bottom once the deck has any cards. The
 * trailing action adapts to the deck's state:
 *  - an empty deck ([totalCards] == 0) offers "Add cards" (via [onAddCardsClick]);
 *  - a deck with cards due offers "{n} Study" (via [onStudyClick]);
 *  - a finished deck shows the "Done" badge.
 * Passing `null` for a callback suppresses that action (e.g. archived decks get neither).
 */
@Composable
fun DeckCard(
    deck: Deck,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onStudyClick: (() -> Unit)? = null,
    onAddCardsClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = if (isPressed) 0.98f else 1f

    val showStudy = onStudyClick != null && !deck.isCompleted && deck.cardsToReview > 0
    val showAdd = onAddCardsClick != null && deck.totalCards == 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(22.dp))
            .background(NomiColors.Surface)
            .border(
                width = 1.dp,
                color = NomiColors.CardBorder,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = deck.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = NomiColors.TextPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SourceTag(sourceType = deck.sourceType.localizedDisplayName())
                        Text(
                            text = stringResource(
                                Res.string.deck_summary_format,
                                pluralStringResource(Res.plurals.home_cards_count, deck.totalCards, deck.totalCards),
                                deck.progressPercent
                            ),
                            style = NomiTextStyles.chip,
                            color = NomiColors.TextTertiary
                        )
                    }
                }

                when {
                    showStudy -> {
                        Spacer(modifier = Modifier.width(12.dp))
                        DeckStudyButton(count = deck.cardsToReview, onClick = onStudyClick!!)
                    }
                    showAdd -> {
                        Spacer(modifier = Modifier.width(12.dp))
                        AddCardsButton(onClick = onAddCardsClick!!)
                    }
                    deck.isCompleted -> {
                        Spacer(modifier = Modifier.width(12.dp))
                        CompletedBadge()
                    }
                }
            }

            // Mastery bar. Empty decks have nothing to show, so it's hidden until there's a
            // deck to make progress against.
            if (deck.totalCards > 0) {
                DeckProgressBar(fraction = deck.progressPercent / 100f)
            }
        }
    }
}

/**
 * Thin mastery bar with a gradient fill. [fraction] is clamped to 0..1.
 */
@Composable
private fun DeckProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val target = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(targetValue = target, label = "deckMastery")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(NomiColors.SurfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(RoundedCornerShape(100.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
                    )
                )
        )
    }
}

/**
 * Trailing "{count} Study" pill that starts studying this deck directly. Owns its own
 * clickable so a tap here studies rather than opening the deck detail behind it.
 */
@Composable
private fun DeckStudyButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = if (isPressed) 0.94f else 1f

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(100.dp))
            .background(NomiColors.AccentBlueBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = NomiColors.AccentBlue
        )
        Text(
            text = stringResource(Res.string.button_study),
            style = MaterialTheme.typography.labelLarge,
            color = NomiColors.AccentBlue
        )
    }
}

/**
 * Trailing outlined "+ Add cards" pill for empty decks. Owns its own clickable so a tap here
 * jumps to adding cards rather than opening the deck detail behind it.
 */
@Composable
private fun AddCardsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = if (isPressed) 0.94f else 1f

    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(100.dp))
            .border(
                width = 1.5.dp,
                color = NomiColors.AccentBlue,
                shape = RoundedCornerShape(100.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "+",
            style = MaterialTheme.typography.titleMedium,
            color = NomiColors.AccentBlue
        )
        Text(
            text = stringResource(Res.string.home_add_cards),
            style = MaterialTheme.typography.labelMedium,
            color = NomiColors.AccentBlue
        )
    }
}

/**
 * Badge showing completed status
 */
@Composable
private fun CompletedBadge() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(NomiColors.SuccessBg)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = stringResource(Res.string.deck_completed_badge),
            style = NomiTextStyles.chip,
            color = NomiColors.Success
        )
    }
}

/**
 * Source type tag
 */
@Composable
private fun SourceTag(sourceType: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(NomiColors.AccentBlueBg)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = sourceType,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = NomiColors.AccentBlue
        )
    }
}
