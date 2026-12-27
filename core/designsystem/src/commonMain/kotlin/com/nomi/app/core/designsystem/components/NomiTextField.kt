package com.nomi.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles

/**
 * Styled text input matching the design
 */
@Composable
fun NomiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    labelEnd: String? = null,
    labelEndColor: Color = NomiColors.AccentBlue,
    height: Dp = 50.dp,
    singleLine: Boolean = true,
    maxLength: Int? = null,
    enabled: Boolean = true,
    textStyle: TextStyle = NomiTextStyles.inputValue,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor = if (isFocused) NomiColors.InputBorderFocused else NomiColors.InputBorder

    Column(modifier = modifier) {
        if (label != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    style = NomiTextStyles.sectionHeader,
                    color = NomiColors.TextSecondary
                )
                if (labelEnd != null) {
                    Text(
                        text = labelEnd,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        ),
                        color = labelEndColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(16.dp))
                .background(NomiColors.SurfaceVariant)
                .border(
                    width = 1.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(16.dp)
                )
                .alpha(if (enabled) 1f else 0.4f)
                .padding(horizontal = 15.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = NomiTextStyles.inputPlaceholder,
                    color = NomiColors.TextTertiary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = { if (maxLength == null || it.length <= maxLength) onValueChange(it) },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                textStyle = textStyle.copy(color = NomiColors.TextPrimary),
                singleLine = singleLine,
                keyboardOptions = KeyboardOptions(
                    capitalization = capitalization,
                    keyboardType = keyboardType
                ),
                visualTransformation = visualTransformation,
                cursorBrush = SolidColor(NomiColors.AccentBlue),
                interactionSource = interactionSource
            )
        }
    }
}

/**
 * Multiline text area
 */
@Composable
fun NomiTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    height: Dp = 72.dp,
    maxLength: Int? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor = if (isFocused) NomiColors.InputBorderFocused else NomiColors.InputBorder

    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label.uppercase(),
                style = NomiTextStyles.sectionHeader,
                color = NomiColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(7.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(15.dp))
                .background(NomiColors.SurfaceVariant)
                .border(
                    width = 1.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(15.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.TopStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NomiColors.TextTertiary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = { if (maxLength == null || it.length <= maxLength) onValueChange(it) },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = NomiColors.TextPrimary,
                    lineHeight = 21.sp
                ),
                singleLine = false,
                cursorBrush = SolidColor(NomiColors.AccentBlue),
                interactionSource = interactionSource
            )
        }
    }
}

/**
 * Search input with icon
 */
@Composable
fun NomiSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search..."
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor = if (isFocused) NomiColors.InputBorderFocused else NomiColors.InputBorder

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(NomiColors.SurfaceVariant)
            .border(
                width = 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(17.dp)
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = NomiTextStyles.inputPlaceholder,
                    color = NomiColors.TextTertiary
                )
            }
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = NomiTextStyles.inputPlaceholder.copy(
                color = NomiColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            ),
            singleLine = true,
            cursorBrush = SolidColor(NomiColors.AccentBlue),
            interactionSource = interactionSource
        )
    }
}
