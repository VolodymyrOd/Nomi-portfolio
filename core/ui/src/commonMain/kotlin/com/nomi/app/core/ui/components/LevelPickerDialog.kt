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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.resources.localizedDisplayName

/**
 * Modal dialog that lets the user pick their language level (CEFR).
 * Selecting a level invokes [onLevelSelected] and dismisses the dialog.
 */
@Composable
fun LevelPickerDialog(
    title: String,
    selectedLevel: LanguageLevel,
    onLevelSelected: (LanguageLevel) -> Unit,
    onDismiss: () -> Unit,
    levels: List<LanguageLevel> = LanguageLevel.entries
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

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(levels, key = { it.name }) { level ->
                    LevelOptionRow(
                        level = level,
                        isSelected = level == selectedLevel,
                        onClick = { onLevelSelected(level) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelOptionRow(
    level: LanguageLevel,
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
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Level code badge
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isSelected) NomiColors.AccentBlue else NomiColors.AccentYellow.copy(alpha = 0.3f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = level.code,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isSelected) Color.White else NomiColors.TextPrimary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = level.localizedDisplayName(),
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
