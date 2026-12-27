package com.nomi.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nomi.app.core.designsystem.icons.ChevronDownIcon
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.AppLanguage
import com.nomi.app.resources.Res
import com.nomi.app.resources.settings_app_language_label
import org.jetbrains.compose.resources.stringResource

/**
 * Lets the user switch the app UI language (English / Українська / Español).
 * A pill-shaped trigger shows the current selection and opens a modal dialog
 * with the full list.
 */
@Composable
fun AppLanguageSwitcher(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    // Trigger field
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NomiColors.SurfaceVariant)
            .border(
                width = 1.dp,
                color = NomiColors.CardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { showDialog = true }
            )
            .padding(horizontal = 16.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = selected.endonym,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = NomiColors.TextPrimary
        )
        ChevronDownIcon(color = NomiColors.TextSecondary)
    }

    if (showDialog) {
        AppLanguageDialog(
            selected = selected,
            onSelect = {
                showDialog = false
                onSelect(it)
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun AppLanguageDialog(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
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
                text = stringResource(Res.string.settings_app_language_label),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { language ->
                    AppLanguageOptionRow(
                        label = language.endonym,
                        isSelected = language == selected,
                        onClick = { onSelect(language) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppLanguageOptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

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
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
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
