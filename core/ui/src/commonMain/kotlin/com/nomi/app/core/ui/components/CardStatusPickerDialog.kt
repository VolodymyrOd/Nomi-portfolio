package com.nomi.app.core.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.ui.resources.localizedDisplayName

/**
 * Modal dialog for setting a word's learning status by hand. Built like
 * [SortPickerDialog] — same shell, same option row — so the deck screen's two pickers
 * read as one control.
 */
@Composable
fun CardStatusPickerDialog(
    title: String,
    word: String,
    selectedStatus: CardStatus,
    onStatusSelected: (CardStatus) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(NomiColors.Surface)
                .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary
            )
            Text(
                text = word,
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardStatus.entries.forEach { status ->
                    StatusOptionRow(
                        status = status,
                        isSelected = status == selectedStatus,
                        onClick = { onStatusSelected(status) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusOptionRow(
    status: CardStatus,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    // Same dot colours as the word list, so a row in the dialog and a row in the list
    // are recognisably the same status.
    val dotColor = when (status) {
        CardStatus.Learned -> NomiColors.MasteryLearned
        CardStatus.Learning -> NomiColors.MasteryLearning
        CardStatus.New -> NomiColors.MasteryNew
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.SurfaceVariant)
            .border(
                width = 1.5.dp,
                color = if (isSelected) NomiColors.AccentBlue else NomiColors.CardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = status.localizedDisplayName(),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Text(
                text = "✓",
                style = NomiTextStyles.chip,
                color = NomiColors.AccentBlue
            )
        }
    }
}
