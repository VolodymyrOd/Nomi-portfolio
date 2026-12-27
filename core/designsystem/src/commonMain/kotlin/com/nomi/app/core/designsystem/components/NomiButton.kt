package com.nomi.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.theme.LocalIsDarkTheme
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTheme

/**
 * Primary gradient button used throughout the app
 * Matches design: height 54dp, border-radius 17dp, gradient background
 */
@Composable
fun NomiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale = if (isPressed) 0.96f else 1f
    val translateY = if (isPressed) 1f else 0f

    val gradient = if (enabled) {
        Brush.linearGradient(
            colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(NomiColors.InputBorder, NomiColors.InputBorder)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.translationY = translateY
            }
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = RoundedCornerShape(17.dp),
                ambientColor = NomiColors.GradientStart.copy(alpha = 0.35f),
                spotColor = NomiColors.GradientStart.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(17.dp))
            .background(gradient)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) Color.White else NomiColors.TextTertiary
        )
    }
}

/**
 * Secondary button with border (outline style)
 */
@Composable
fun NomiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale = if (isPressed) 0.96f else 1f

    val contentColor = when {
        !enabled -> NomiColors.TextTertiary
        LocalIsDarkTheme.current -> NomiColors.TextPrimary
        else -> NomiColors.TextMuted
    }
    val borderColor = if (enabled) NomiColors.InputBorder else NomiColors.InputBorder.copy(alpha = 0.5f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .background(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(1.dp)
            .background(
                color = borderColor,
                shape = RoundedCornerShape(15.dp)
            )
            .padding(1.dp)
            .background(
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            ),
            color = contentColor
        )
    }
}

/**
 * Small pill button used in headers (e.g., "New deck" button)
 */
@Composable
fun NomiPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale = if (isPressed) 0.94f else 1f

    Box(
        modifier = modifier
            .height(34.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(100.dp),
                ambientColor = NomiColors.ShadowColor.copy(alpha = 0.05f)
            )
            .clip(RoundedCornerShape(100.dp))
            .background(NomiColors.SurfaceVariant)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                icon()
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.TextPrimary
            )
        }
    }
}

/**
 * Rating button used in study screen (Again, Good, Easy)
 */
@Composable
fun NomiRatingButton(
    text: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    textColor: Color,
    isGradient: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale = if (isPressed) 0.93f else 1f

    val background = if (isGradient) {
        Modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            ),
            shape = RoundedCornerShape(18.dp)
        )
    } else {
        Modifier.background(
            color = backgroundColor,
            shape = RoundedCornerShape(18.dp)
        )
    }

    Box(
        modifier = modifier
            .height(58.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(
                if (isGradient) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = NomiColors.GradientStart.copy(alpha = 0.35f),
                        spotColor = NomiColors.GradientStart.copy(alpha = 0.35f)
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(18.dp))
            .then(background)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                color = textColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = textColor.copy(alpha = 0.7f)
            )
        }
    }
}
