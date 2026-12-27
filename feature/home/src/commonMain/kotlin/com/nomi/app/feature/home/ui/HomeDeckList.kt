// The file is named for the list it draws; the enum is a detail of the swipe rows in it.
@file:Suppress("MatchingDeclarationName")

package com.nomi.app.feature.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.icons.ChevronRight
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.Deck
import com.nomi.app.resources.Res
import com.nomi.app.resources.home_archive_dialog_cancel
import com.nomi.app.resources.home_archive_dialog_confirm
import com.nomi.app.resources.home_archive_dialog_message
import com.nomi.app.resources.home_archive_dialog_title
import com.nomi.app.resources.home_archived_decks
import com.nomi.app.resources.home_empty_cta
import com.nomi.app.resources.home_empty_message
import com.nomi.app.resources.home_empty_title
import org.jetbrains.compose.resources.stringResource

/** Which action a deck-card swipe performs, and how the revealed background reads. */
internal enum class SwipeBackground { Archive, Restore }

/**
 * A [DeckCard] that can be swiped either direction to trigger an action. The gesture never
 * actually dismisses the card ([confirmValueChange] returns false, springing it back): the
 * card leaves this list through the resulting data change, not the swipe itself.
 */
@Composable
internal fun SwipeableDeckCard(
    deck: Deck,
    onClick: () -> Unit,
    onSwiped: () -> Unit,
    background: SwipeBackground,
    modifier: Modifier = Modifier,
    onStudyClick: (() -> Unit)? = null,
    onAddCardsClick: (() -> Unit)? = null
) {
    val currentOnSwiped by rememberUpdatedState(onSwiped)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled) currentOnSwiped()
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val bg = when (background) {
                SwipeBackground.Archive -> NomiColors.AccentYellowBg
                SwipeBackground.Restore -> NomiColors.SuccessBg
            }
            val emoji = when (background) {
                SwipeBackground.Archive -> "🗄️"
                SwipeBackground.Restore -> "♻️"
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .background(bg),
                contentAlignment = when (dismissState.dismissDirection) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    else -> Alignment.CenterEnd
                }
            ) {
                Text(
                    text = emoji,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }
    ) {
        DeckCard(
            deck = deck,
            onClick = onClick,
            onStudyClick = onStudyClick,
            onAddCardsClick = onAddCardsClick
        )
    }
}

/**
 * Shown in place of the deck list when the user has no active decks: an illustration, a short
 * explanation of what a deck is for, and a primary call to action that opens deck creation.
 * Borrows [DeckCard]'s surface so it reads as the first row of the list rather than a banner.
 */
@Composable
internal fun EmptyDecksCard(
    onCreateDeckClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NomiColors.Surface)
            .border(
                width = 1.dp,
                color = NomiColors.CardBorder,
                shape = RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(NomiColors.AccentBlueBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "🗂️",
                style = MaterialTheme.typography.displaySmall
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = stringResource(Res.string.home_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = NomiColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.home_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        NomiPrimaryButton(
            text = stringResource(Res.string.home_empty_cta),
            onClick = onCreateDeckClick
        )
    }
}

/**
 * Collapsible header for the archived-decks section: title, deck count and a chevron that
 * rotates to indicate whether the section is expanded.
 */
@Composable
internal fun ArchivedDecksHeader(
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(Res.string.home_archived_decks),
                style = MaterialTheme.typography.titleLarge,
                color = NomiColors.TextSecondary
            )
            Text(
                text = count.toString(),
                style = NomiTextStyles.chip,
                color = NomiColors.TextTertiary
            )
        }
        // Points right when collapsed, rotated down (90°) when expanded.
        ChevronRight(
            color = NomiColors.TextSecondary,
            modifier = Modifier.rotate(if (expanded) 90f else 0f)
        )
    }
}

/** Confirmation dialog shown before archiving a deck the user swiped away. */
@Composable
internal fun ArchiveDeckDialog(
    deckName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NomiColors.Surface,
        title = {
            Text(
                text = stringResource(Res.string.home_archive_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                color = NomiColors.TextPrimary
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.home_archive_dialog_message, deckName),
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.home_archive_dialog_confirm),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.AccentBlue
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.home_archive_dialog_cancel),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.TextSecondary
                )
            }
        }
    )
}
