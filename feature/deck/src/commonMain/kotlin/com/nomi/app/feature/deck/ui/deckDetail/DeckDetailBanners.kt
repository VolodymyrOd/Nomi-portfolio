package com.nomi.app.feature.deck.ui.deckDetail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.button_delete
import com.nomi.app.resources.deck_detail_archived_banner
import com.nomi.app.resources.deck_detail_delete_dialog_message
import com.nomi.app.resources.deck_detail_delete_dialog_title
import com.nomi.app.resources.deck_detail_removed_count
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Read-only notice shown at the top of an archived deck.
 */
@Composable
internal fun ArchivedBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NomiColors.SurfaceVariant)
            .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = "🗄️", style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(Res.string.deck_detail_archived_banner),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = NomiColors.TextSecondary
        )
    }
}

/**
 * Banner shown while swiped-away words await confirmation:
 * count of removed items with cancel and delete actions.
 */
@Composable
internal fun RemovedWordsBanner(
    count: Int,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NomiColors.Surface)
            .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = pluralStringResource(Res.plurals.deck_detail_removed_count, count, count),
            style = MaterialTheme.typography.titleSmall,
            color = NomiColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(Res.string.button_cancel),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = NomiColors.AccentBlue,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onCancel)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(Res.string.button_delete),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = NomiColors.Error,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(NomiColors.ErrorBg)
                .clickable(onClick = onDelete)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

/**
 * Confirmation dialog before permanently deleting the swiped-away words.
 */
@Composable
internal fun DeleteWordsDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NomiColors.Surface,
        title = {
            Text(
                text = stringResource(Res.string.deck_detail_delete_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                color = NomiColors.TextPrimary
            )
        },
        text = {
            Text(
                text = pluralStringResource(
                    Res.plurals.deck_detail_delete_dialog_message,
                    count,
                    count
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.button_delete),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.Error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.button_cancel),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.AccentBlue
                )
            }
        }
    )
}
