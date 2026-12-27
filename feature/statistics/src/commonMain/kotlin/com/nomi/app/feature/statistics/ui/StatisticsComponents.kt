package com.nomi.app.feature.statistics.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles

/**
 * Deck mastery progress row
 */
@Composable
internal fun DeckMasteryRow(
    name: String,
    percent: Int,
    modifier: Modifier = Modifier
) {
    val progressColor = when {
        percent >= 80 -> NomiColors.Success
        percent >= 50 -> NomiColors.AccentBlue
        else -> NomiColors.Error
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = NomiColors.TextPrimary
            )

            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = progressColor
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Full-width progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(NomiColors.SurfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percent / 100f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(100.dp))
                    .background(progressColor)
            )
        }
    }
}

/**
 * Stat box component
 */
@Composable
internal fun StatBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = NomiColors.TextPrimary,
    sublabel: String? = null
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(NomiColors.Surface)
            .border(
                width = 1.dp,
                color = NomiColors.CardBorder,
                shape = RoundedCornerShape(22.dp)
            )
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = value,
                style = NomiTextStyles.statNumber,
                color = valueColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = NomiColors.TextSecondary
            )
            if (sublabel != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = NomiColors.AccentBlue
                )
            }
        }
    }
}
