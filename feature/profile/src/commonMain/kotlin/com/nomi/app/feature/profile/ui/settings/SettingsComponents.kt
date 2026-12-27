package com.nomi.app.feature.profile.ui.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.button_reset
import com.nomi.app.resources.settings_reset_progress_dialog_message
import com.nomi.app.resources.settings_reset_progress_dialog_title
import org.jetbrains.compose.resources.stringResource

/** Header above each group of settings. */
@Composable
internal fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = NomiTextStyles.sectionHeader,
        color = NomiColors.TextSecondary,
        modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
    )
}

/** Hairline between rows that share a card. */
@Composable
internal fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(NomiColors.SurfaceVariant)
    )
}

/**
 * The one row of the Data section. Shaped like ProfileScreen's MenuRow, with a hint line
 * under the title: the promise that statistics and the streak survive is the whole reason
 * this is safe to tap.
 */
@Composable
internal fun ResetProgressRow(
    title: String,
    hint: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(NomiColors.AccentYellowBg),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "♻️", style = MaterialTheme.typography.titleMedium)
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = NomiColors.TextSecondary
            )
        }
    }
}

/**
 * Confirmation dialog shown before clearing the learning progress of every deck.
 */
@Composable
internal fun ResetAllProgressDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NomiColors.Surface,
        title = {
            Text(
                text = stringResource(Res.string.settings_reset_progress_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                color = NomiColors.TextPrimary
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.settings_reset_progress_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.button_reset),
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

internal fun formatMinutesOfDay(minutes: Int): String {
    val hours = (minutes / 60).toString().padStart(2, '0')
    val mins = (minutes % 60).toString().padStart(2, '0')
    return "$hours:$mins"
}

/**
 * Theme selection option
 */
@Composable
internal fun ThemeOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.SurfaceVariant)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) NomiColors.AccentBlue else NomiColors.CardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary
        )
    }
}

/**
 * Settings row with a trailing switch
 */
@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.4f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = NomiColors.TextPrimary
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = NomiColors.AccentBlue,
                uncheckedTrackColor = NomiColors.SurfaceVariant,
                uncheckedBorderColor = NomiColors.CardBorder,
                disabledCheckedTrackColor = NomiColors.AccentBlue,
                disabledUncheckedTrackColor = NomiColors.SurfaceVariant,
                disabledUncheckedBorderColor = NomiColors.CardBorder
            )
        )
    }
}

/**
 * Reminder time row: a trailing switch that toggles custom (manual) time, with the
 * currently scheduled time shown under the title. The time is only tappable while the
 * switch is on and the row is enabled (master reminders on).
 */
@Composable
internal fun ReminderTimeRow(
    title: String,
    time: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onTimeClick: () -> Unit,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val timeInteractive = enabled && checked

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.4f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = NomiColors.TextPrimary
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = NomiColors.AccentBlue,
                    uncheckedTrackColor = NomiColors.SurfaceVariant,
                    uncheckedBorderColor = NomiColors.CardBorder,
                    disabledCheckedTrackColor = NomiColors.AccentBlue,
                    disabledUncheckedTrackColor = NomiColors.SurfaceVariant,
                    disabledUncheckedBorderColor = NomiColors.CardBorder
                )
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = time,
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary,
            modifier = Modifier
                .alpha(if (checked) 1f else 0.4f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = timeInteractive,
                    onClick = onTimeClick
                )
        )
    }
}

/**
 * Learning mode option chip
 */
@Composable
internal fun ModeOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (isSelected) NomiColors.AccentBlue else NomiColors.SurfaceVariant)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isSelected) NomiColors.Surface else NomiColors.TextPrimary
        )
    }
}

/**
 * Stepper button for +/-
 */
@Composable
internal fun StepperButton(
    text: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NomiColors.SurfaceVariant)
            .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = NomiColors.TextSecondary
        )
    }
}
