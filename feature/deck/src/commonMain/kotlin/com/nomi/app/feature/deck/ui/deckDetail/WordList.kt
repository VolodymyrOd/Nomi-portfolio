package com.nomi.app.feature.deck.ui.deckDetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.icons.ChevronRight
import com.nomi.app.core.designsystem.icons.PencilIcon
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardStatus
import com.nomi.app.resources.Res
import com.nomi.app.resources.deck_detail_empty_cards
import org.jetbrains.compose.resources.stringResource

/**
 * Placeholder shown in the word list area when the deck has no cards yet.
 */
@Composable
internal fun EmptyCardsMessage(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(Res.string.deck_detail_empty_cards),
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextTertiary,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Word list item that can be swiped away horizontally (either direction)
 * to mark it for removal.
 */
@Composable
internal fun SwipeableWordListItem(
    card: Card,
    statusLabel: String,
    showTranscription: Boolean,
    restoreToken: Int,
    isArchived: Boolean,
    onEditClick: () -> Unit,
    onStatusClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Archived decks are read-only: render a visually identical row that can't be
    // swiped away, with the edit affordance shown but disabled (not clickable).
    if (isArchived) {
        WordListItem(
            card = card,
            statusLabel = statusLabel,
            showTranscription = showTranscription,
            onEditClick = onEditClick,
            onStatusClick = onStatusClick,
            editEnabled = false,
            modifier = modifier
        )
        return
    }

    val currentOnRemove by rememberUpdatedState(onRemove)
    // Keyed on restoreToken: after a Cancel the row is recreated with a fresh, un-swiped
    // state rather than restoring the saved dismissed value (which would re-remove it).
    val dismissState = key(restoreToken) { rememberSwipeToDismissBoxState() }

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            currentOnRemove()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(17.dp))
                    .background(NomiColors.ErrorBg),
                contentAlignment = when (dismissState.dismissDirection) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    else -> Alignment.CenterEnd
                }
            ) {
                Text(
                    text = "🗑️",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    ) {
        WordListItem(
            card = card,
            statusLabel = statusLabel,
            showTranscription = showTranscription,
            onEditClick = onEditClick,
            onStatusClick = onStatusClick
        )
    }
}

/**
 * Word list item with expandable detail
 */
@Composable
internal fun WordListItem(
    card: Card,
    statusLabel: String,
    showTranscription: Boolean,
    onEditClick: () -> Unit,
    onStatusClick: () -> Unit,
    editEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val statusInteractionSource = remember { MutableInteractionSource() }

    val statusColor = when (card.status) {
        CardStatus.Learned -> NomiColors.Success
        CardStatus.Learning -> NomiColors.StreakOrange
        CardStatus.New -> NomiColors.TextTertiary
    }
    val statusBg = when (card.status) {
        CardStatus.Learned -> NomiColors.SuccessBg
        CardStatus.Learning -> NomiColors.AccentYellowBg
        CardStatus.New -> NomiColors.SurfaceVariant
    }
    val dotColor = when (card.status) {
        CardStatus.Learned -> NomiColors.MasteryLearned
        CardStatus.Learning -> NomiColors.MasteryLearning
        CardStatus.New -> NomiColors.MasteryNew
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(NomiColors.Surface)
            .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(17.dp))
    ) {
        // Main row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { isExpanded = !isExpanded }
                )
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )

            Spacer(modifier = Modifier.width(13.dp))

            // Word, with its phonetic transcription underneath when the card has one and
            // the deck's language is one where it earns its place (see the study cards,
            // which apply the same rule via Language.showsTranscription).
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.word,
                    style = MaterialTheme.typography.titleMedium,
                    color = NomiColors.TextPrimary
                )
                card.transcription
                    ?.takeIf { it.isNotBlank() && showTranscription }
                    ?.let { transcription ->
                        Text(
                            text = transcription,
                            style = MaterialTheme.typography.bodySmall,
                            color = NomiColors.TextTertiary
                        )
                    }
            }

            // Status badge. Tapping it opens the status picker; the tap is consumed
            // here so it never reaches the row's expand/collapse click. Archived decks
            // are read-only, so there the badge is a plain label again.
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(statusBg)
                    .then(
                        if (editEnabled) {
                            Modifier.clickable(
                                interactionSource = statusInteractionSource,
                                indication = null,
                                onClick = onStatusClick
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = statusColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Chevron
            Box(
                modifier = Modifier.size(22.dp),
                contentAlignment = Alignment.Center
            ) {
                ChevronRight(
                    color = NomiColors.TextSecondary,
                    modifier = Modifier.rotate(if (isExpanded) 90f else 0f)
                )
            }
        }

        // Expanded detail
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier.padding(start = 36.dp, end = 15.dp, bottom = 15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    // Centers the pencil button vertically relative to the text block.
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center // 2. Optional: ensures text itself balances nicely
                    ) {
                        Text(
                            text = card.translation,
                            style = MaterialTheme.typography.titleMedium,
                            color = NomiColors.AccentOrange
                        )
                        card.description?.let { description ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = NomiColors.TextMuted
                            )
                        }
                        card.example?.takeIf { it.isNotBlank() }?.let { example ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = example,
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = NomiColors.TextTertiary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Edit affordance stays visible for archived (read-only) decks but
                    // is dimmed and non-clickable so the layout is unchanged.
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(NomiColors.SurfaceVariant)
                            .then(
                                if (editEnabled) {
                                    Modifier.clickable(onClick = onEditClick)
                                } else {
                                    Modifier
                                }
                            )
                            .alpha(if (editEnabled) 1f else 0.3f),
                        contentAlignment = Alignment.Center
                    ) {
                        PencilIcon(
                            color = NomiColors.AccentBlue,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
