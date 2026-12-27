package com.nomi.app.feature.deck.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.resources.localizedDisplayName
import com.nomi.app.resources.Res
import com.nomi.app.resources.create_deck_generating_ai
import com.nomi.app.resources.create_deck_level_override_hint
import com.nomi.app.resources.create_deck_section_difficulty
import com.nomi.app.resources.create_deck_section_word_count
import com.nomi.app.resources.create_deck_skip_learned_deleted
import org.jetbrains.compose.resources.stringResource

/**
 * Reusable AI/photo generation building blocks shared by the create-deck flow
 * (a brand-new deck) and the deck-detail flow (adding cards to an existing deck).
 */

/**
 * Shared defaults for the word-count slider used across the AI generation flows.
 */
object AiGenerationOptionsDefaults {
    const val MIN_WORD_COUNT = 10f
    const val MAX_WORD_COUNT = 50f
    const val WORD_COUNT_STEPS = (((MAX_WORD_COUNT - MIN_WORD_COUNT) / 5) - 1).toInt()
    const val DEFAULT_WORD_COUNT = 20f
}

/**
 * AI-generation options: difficulty level, word-count slider, the "skip learned & deleted"
 * toggle and (while generating) a progress indicator.
 */
@Composable
internal fun AiGenerationOptions(
    selectedLevel: LanguageLevel,
    onLevelSelected: (LanguageLevel) -> Unit,
    wordCount: Float,
    onWordCountChange: (Float) -> Unit,
    skipLearnedAndDeleted: Boolean,
    onSkipChange: (Boolean) -> Unit,
    isProcessing: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.create_deck_section_difficulty),
            style = NomiTextStyles.sectionHeader,
            color = NomiColors.TextSecondary
        )
        Text(
            text = stringResource(Res.string.create_deck_level_override_hint),
            style = MaterialTheme.typography.labelSmall,
            color = NomiColors.TextTertiary
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    LevelSelector(
        selectedLevel = selectedLevel,
        onLevelSelected = onLevelSelected
    )

    Spacer(modifier = Modifier.height(16.dp))

    // Word count with slider
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.create_deck_section_word_count),
            style = NomiTextStyles.sectionHeader,
            color = NomiColors.TextSecondary
        )
        Text(
            text = wordCount.toInt().toString(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = NomiColors.TextPrimary
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Slider(
        value = wordCount,
        onValueChange = onWordCountChange,
        valueRange = AiGenerationOptionsDefaults.MIN_WORD_COUNT..AiGenerationOptionsDefaults.MAX_WORD_COUNT,
        steps = AiGenerationOptionsDefaults.WORD_COUNT_STEPS,
        colors = SliderDefaults.colors(
            thumbColor = NomiColors.AccentBlue,
            activeTrackColor = NomiColors.AccentBlue,
            inactiveTrackColor = NomiColors.SurfaceVariant
        ),
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = AiGenerationOptionsDefaults.MIN_WORD_COUNT.toInt().toString(),
            style = MaterialTheme.typography.labelSmall,
            color = NomiColors.TextTertiary
        )
        Text(
            text = AiGenerationOptionsDefaults.MAX_WORD_COUNT.toInt().toString(),
            style = MaterialTheme.typography.labelSmall,
            color = NomiColors.TextTertiary
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    SkipLearnedDeletedCheckbox(
        checked = skipLearnedAndDeleted,
        onCheckedChange = onSkipChange
    )

    if (isProcessing) {
        Spacer(modifier = Modifier.height(16.dp))
        ProcessingIndicator(text = stringResource(Res.string.create_deck_generating_ai))
    }
}

/**
 * Toggle for skipping words the learner has already learned or deleted when generating cards.
 */
@Composable
internal fun SkipLearnedDeletedCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = NomiColors.AccentBlue,
                uncheckedColor = NomiColors.InputBorder,
                checkmarkColor = NomiColors.Surface
            )
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(Res.string.create_deck_skip_learned_deleted),
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextPrimary
        )
    }
}

/**
 * Caption plus indeterminate progress bar shown while cards are being generated or scanned.
 */
@Composable
internal fun ProcessingIndicator(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = NomiColors.TextTertiary
    )
    Spacer(modifier = Modifier.height(6.dp))
    LinearProgressIndicator(
        color = NomiColors.AccentBlue,
        trackColor = NomiColors.SurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(100.dp))
    )
}

/**
 * Level selector chips in wrapped layout
 */
@Composable
private fun LevelSelector(
    selectedLevel: LanguageLevel,
    onLevelSelected: (LanguageLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // First row: A1, A2
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LevelChip(
                level = LanguageLevel.A1,
                isSelected = selectedLevel == LanguageLevel.A1,
                onClick = { onLevelSelected(LanguageLevel.A1) }
            )
            LevelChip(
                level = LanguageLevel.A2,
                isSelected = selectedLevel == LanguageLevel.A2,
                onClick = { onLevelSelected(LanguageLevel.A2) }
            )
        }
        // Second row: B1, B2, C1
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LevelChip(
                level = LanguageLevel.B1,
                isSelected = selectedLevel == LanguageLevel.B1,
                onClick = { onLevelSelected(LanguageLevel.B1) }
            )
            LevelChip(
                level = LanguageLevel.B2,
                isSelected = selectedLevel == LanguageLevel.B2,
                onClick = { onLevelSelected(LanguageLevel.B2) }
            )
            LevelChip(
                level = LanguageLevel.C1,
                isSelected = selectedLevel == LanguageLevel.C1,
                onClick = { onLevelSelected(LanguageLevel.C1) }
            )
        }
        // Third row: C2
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LevelChip(
                level = LanguageLevel.C2,
                isSelected = selectedLevel == LanguageLevel.C2,
                onClick = { onLevelSelected(LanguageLevel.C2) }
            )
        }
    }
}

@Composable
private fun LevelChip(
    level: LanguageLevel,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.Surface)
            .border(
                width = 1.5.dp,
                color = if (isSelected) NomiColors.AccentBlue else NomiColors.CardBorder,
                shape = RoundedCornerShape(100.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = level.code,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary
            )
            Text(
                text = level.localizedDisplayName(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) NomiColors.AccentBlue.copy(alpha = 0.7f) else NomiColors.TextTertiary
            )
        }
    }
}
