package com.nomi.app.feature.study.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.icons.ArrowForwardIcon
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.StudyStage
import com.nomi.app.resources.Res
import com.nomi.app.resources.learning_mode_hard
import com.nomi.app.resources.learning_mode_simple
import com.nomi.app.resources.study_learning_path
import com.nomi.app.resources.study_overall_progress
import com.nomi.app.resources.study_stage_cards
import com.nomi.app.resources.study_stage_progress_format
import com.nomi.app.resources.study_stage_typing
import org.jetbrains.compose.resources.stringResource

/**
 * The gradient hero above the study card: what the learner is working through and how far
 * along the deck is.
 *
 * It carries the learning path — the Simple/Hard toggle switches it live, persisting onto
 * the deck in a single-deck run and staying session-scoped in the mixed "All cards" one —
 * the stage stepper (Cards, plus Typing in Hard) with each stage's word count, and the
 * overall step progress.
 *
 * The Typing step stays locked until every card direction is passed; tapping it once
 * unlocked enters the typing stage. Everything here is drawn on the gradient, so the colors
 * are fixed white-on-gradient rather than theme-aware.
 */
@Composable
fun LearningPathCard(
    learningMode: LearningMode,
    stage: StudyStage,
    totalWords: Int,
    cardsStageDone: Int,
    typingStageDone: Int,
    cardsStageComplete: Boolean,
    progressPercent: Int,
    onSelectMode: (LearningMode) -> Unit,
    onEnterTyping: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.study_learning_path).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                ),
                color = Color.White.copy(alpha = 0.9f)
            )
            ModeToggle(selected = learningMode, onSelect = onSelectMode)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StageChip(
                label = stringResource(Res.string.study_stage_cards),
                progress = stringResource(
                    Res.string.study_stage_progress_format, cardsStageDone, totalWords
                ),
                isActive = stage == StudyStage.Cards,
                isLocked = false,
                onClick = null
            )
            if (learningMode.requiresTyping) {
                ArrowForwardIcon(color = Color.White.copy(alpha = 0.75f))
                // Locked until the cards stage is genuinely finished; from then on the chip
                // is the way into typing.
                val typingUnlocked = cardsStageComplete || stage == StudyStage.Typing
                StageChip(
                    label = stringResource(Res.string.study_stage_typing),
                    progress =
                        if (typingUnlocked) {
                            stringResource(
                                Res.string.study_stage_progress_format, typingStageDone, totalWords
                            )
                        } else {
                            null
                        },
                    isActive = stage == StudyStage.Typing,
                    isLocked = !typingUnlocked,
                    onClick =
                        if (typingUnlocked && stage != StudyStage.Typing) onEnterTyping else null
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.study_overall_progress),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.9f)
            )
            Text(
                text = "$progressPercent%",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Animated so a rating — or a path switch, which re-bases the percent on a
        // different step count — slides the bar instead of snapping it.
        val progress by animateFloatAsState(
            targetValue = (progressPercent / 100f).coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 400),
            label = "learningPathProgress"
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(Color.White.copy(alpha = 0.28f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.White)
            )
        }
    }
}

/** Segmented Simple/Hard switch drawn on the gradient. */
@Composable
private fun ModeToggle(
    selected: LearningMode,
    onSelect: (LearningMode) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(Color.White.copy(alpha = 0.22f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ModeToggleOption(
            label = stringResource(Res.string.learning_mode_simple),
            isSelected = selected == LearningMode.Simple,
            onClick = { onSelect(LearningMode.Simple) }
        )
        ModeToggleOption(
            label = stringResource(Res.string.learning_mode_hard),
            isSelected = selected == LearningMode.Hard,
            onClick = { onSelect(LearningMode.Hard) }
        )
    }
}

@Composable
private fun ModeToggleOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (isSelected) Color.White else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            // The selected pill is always white, so its label needs the light-theme ink
            // regardless of the app theme.
            color = if (isSelected) NomiColors.LightTextPrimary else Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * One step of the learning path: its name, how many words have passed it, and — while the
 * step is still out of reach — a lock instead of the count.
 */
@Composable
private fun StageChip(
    label: String,
    progress: String?,
    isActive: Boolean,
    isLocked: Boolean,
    onClick: (() -> Unit)?
) {
    val interactionSource = remember { MutableInteractionSource() }
    val background = when {
        isActive -> Color.White
        isLocked -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.2f)
    }
    val labelColor = when {
        isActive -> NomiColors.LightTextPrimary
        isLocked -> Color.White.copy(alpha = 0.6f)
        else -> Color.White
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(background)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = labelColor
        )
        if (isLocked) {
            Text(text = "🔒", style = MaterialTheme.typography.labelMedium)
        } else if (progress != null) {
            Text(
                text = progress,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isActive) NomiColors.AccentBlue else Color.White.copy(alpha = 0.8f)
            )
        }
    }
}
