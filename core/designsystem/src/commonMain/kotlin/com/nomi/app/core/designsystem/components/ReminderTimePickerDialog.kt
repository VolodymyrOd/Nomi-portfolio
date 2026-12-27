package com.nomi.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.button_save
import org.jetbrains.compose.resources.stringResource

/**
 * Modal dialog for picking the daily reminder time (24h clock).
 * Confirming reports the choice as minutes of day (hour * 60 + minute).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePickerDialog(
    title: String,
    initialMinutesOfDay: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutesOfDay / 60,
        initialMinute = initialMinutesOfDay % 60,
        is24Hour = true
    )

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(NomiColors.Surface)
                .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(22.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(14.dp))

            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = NomiColors.SurfaceVariant,
                    selectorColor = NomiColors.AccentBlue,
                    clockDialSelectedContentColor = NomiColors.Surface,
                    clockDialUnselectedContentColor = NomiColors.TextPrimary,
                    timeSelectorSelectedContainerColor = NomiColors.AccentBlueBg,
                    timeSelectorSelectedContentColor = NomiColors.AccentBlue,
                    timeSelectorUnselectedContainerColor = NomiColors.SurfaceVariant,
                    timeSelectorUnselectedContentColor = NomiColors.TextPrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(Res.string.button_cancel),
                        color = NomiColors.TextSecondary
                    )
                }
                TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                    Text(
                        text = stringResource(Res.string.button_save),
                        color = NomiColors.AccentBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
