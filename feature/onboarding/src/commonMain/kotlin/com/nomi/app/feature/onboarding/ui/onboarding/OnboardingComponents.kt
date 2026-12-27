package com.nomi.app.feature.onboarding.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.resources.localizedDisplayName
import com.nomi.app.resources.Res
import com.nomi.app.resources.hint_languages_must_differ
import org.jetbrains.compose.resources.stringResource

/**
 * Step header with number badge
 */
@Composable
internal fun StepHeader(
    step: Int,
    title: String,
    isActive: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (isActive) {
                        Brush.linearGradient(
                            colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(NomiColors.SurfaceVariant, NomiColors.SurfaceVariant)
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = step.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isActive) Color.White else NomiColors.TextPrimary
            )
        }
        Text(
            text = title,
            style = NomiTextStyles.sectionHeader,
            color = NomiColors.TextSecondary
        )
    }
}

/**
 * Theme selection card
 */
@Composable
internal fun ThemeCard(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    color: Color?,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.Surface)
            .border(
                width = 1.5.dp,
                color = if (isSelected) NomiColors.AccentBlue else NomiColors.CardBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(
                    if (color != null) {
                        Modifier.background(color)
                    } else {
                        Modifier
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(NomiColors.LightAccentYellowBg, NomiColors.LightTextPrimary)
                                )
                            )
                    }
                )
                .border(1.dp, NomiColors.CardBorder.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary
        )
    }
}

/**
 * Hint explaining why one language chip is greyed out in the pickers
 */
@Composable
internal fun SameLanguageHint() {
    Text(
        text = stringResource(Res.string.hint_languages_must_differ),
        style = MaterialTheme.typography.labelSmall,
        color = NomiColors.TextTertiary,
        modifier = Modifier.padding(start = 30.dp, top = 4.dp)
    )
}

/**
 * Language selection grid.
 *
 * [disabledLanguage] is the language already picked in the other step: it stays visible
 * (so the grid doesn't reflow) but is dimmed and not selectable, since the learning and
 * native languages must differ.
 */
@Composable
internal fun LanguageGrid(
    languages: List<Language>,
    selectedLanguage: Language?,
    disabledLanguage: Language?,
    onLanguageSelected: (Language) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        languages.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { language ->
                    val isDisabled = language == disabledLanguage
                    val isSelected = !isDisabled && language == selectedLanguage
                    val interactionSource = remember { MutableInteractionSource() }
                    val contentAlpha = if (isDisabled) 0.35f else 1f

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.Surface)
                            .border(
                                width = 1.5.dp,
                                color = when {
                                    isSelected -> NomiColors.AccentBlue
                                    isDisabled -> NomiColors.CardBorder.copy(alpha = contentAlpha)
                                    else -> NomiColors.CardBorder
                                },
                                shape = RoundedCornerShape(15.dp)
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                enabled = !isDisabled,
                                onClick = { onLanguageSelected(language) }
                            )
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text(
                                text = language.flag,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.alpha(contentAlpha)
                            )
                            Text(
                                text = language.endonym,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = (if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary)
                                    .copy(alpha = contentAlpha)
                            )
                        }
                    }
                }
                // Fill remaining space if odd number
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Interest selection grid - 2-column multi-select chips used to theme future AI decks
 */
@Composable
internal fun InterestGrid(
    selectedInterests: Set<Interest>,
    onInterestToggled: (Interest) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Interest.entries.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { interest ->
                    val isSelected = interest in selectedInterests
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.Surface)
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) NomiColors.AccentBlue else NomiColors.CardBorder,
                                shape = RoundedCornerShape(15.dp)
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onInterestToggled(interest) }
                            )
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Text(text = interest.emoji, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = interest.localizedDisplayName(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary
                            )
                        }
                    }
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Level selection grid - 3-column vertical chips with equal heights per row
 */
@Composable
internal fun LevelGrid(
    selectedLevel: LanguageLevel?,
    onLevelSelected: (LanguageLevel) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LanguageLevel.entries.chunked(3).forEach { row ->
            // IntrinsicSize.Min keeps every chip in a row as tall as the tallest,
            // so a display name that wraps to two lines doesn't create uneven cards.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { level ->
                    LevelChip(
                        level = level,
                        isSelected = selectedLevel == level,
                        onClick = { onLevelSelected(level) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

/**
 * Level chip with code stacked above its display name, centered
 */
@Composable
internal fun LevelChip(
    level: LanguageLevel,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.Surface)
            .border(
                width = 1.5.dp,
                color = if (isSelected) NomiColors.AccentBlue else NomiColors.CardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = level.code,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = level.localizedDisplayName(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) NomiColors.AccentBlue.copy(alpha = 0.8f) else NomiColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
