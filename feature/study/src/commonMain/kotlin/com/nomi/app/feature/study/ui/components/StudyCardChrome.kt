package com.nomi.app.feature.study.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.icons.SpeakerIcon
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.resources.Res
import com.nomi.app.resources.study_speak_word
import org.jetbrains.compose.resources.stringResource

/**
 * Shared card chrome for the study modes (flashcard, typing, quiz), so the deck label,
 * the transcription+speaker row and the speaker touch target look identical no matter
 * which mode the learner is in.
 */

/**
 * Small pill naming the deck a card belongs to, sitting at the top of a study card.
 * Shown only in the mixed "All cards" session, where cards come from several decks.
 */
@Composable
fun DeckNameChip(
    name: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(NomiColors.SurfaceVariant)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = NomiColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * A study card's headline text plus whatever accessories belong to it.
 *
 * Two layouts, picked by whether there is a transcription to show (which is a per-language
 * decision — see [com.nomi.app.core.model.showsTranscription]):
 *  - With one, the transcription and speaker sit on their own row underneath, so the word
 *    keeps the full card width. Putting an icon inline next to centered text means
 *    reserving mirrored space on the leading side, which costs the word roughly 96dp of
 *    the ~240dp it has on a small phone — around half of what fits before wrapping.
 *  - Without one, that row would hold nothing but the speaker, and a lone icon stranded
 *    under the word reads as unrelated to it. It goes inline on the right instead; the
 *    pair is centered as a unit, which is close enough to centered for a single icon.
 */
@Composable
fun StudyWordBlock(
    text: String,
    style: TextStyle,
    transcription: String?,
    onSpeakWord: (() -> Unit)?,
    modifier: Modifier = Modifier,
    accessorySpacing: Dp = 8.dp
) {
    if (transcription != null) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                style = style,
                color = NomiColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(accessorySpacing))
            WordAccessoryRow(transcription = transcription, onSpeakWord = onSpeakWord)
        }
        return
    }
    if (onSpeakWord == null) {
        Text(
            text = text,
            style = style,
            color = NomiColors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth()
        )
        return
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = style,
            color = NomiColors.TextPrimary,
            textAlign = TextAlign.Center,
            // fill = false so the pair hugs its content and stays centered, while a long
            // word still wraps instead of pushing the speaker off the card.
            modifier = Modifier.weight(1f, fill = false)
        )
        SpeakerButton(onClick = onSpeakWord)
    }
}

/**
 * The row directly under the learning-language word: its phonetic transcription and the
 * speaker, either of which may be absent.
 *
 * Prefer [StudyWordBlock], which owns the choice between this row and the inline layout.
 */
@Composable
fun WordAccessoryRow(
    transcription: String?,
    onSpeakWord: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (transcription == null && onSpeakWord == null) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (transcription != null) {
            Text(
                text = transcription,
                style = NomiTextStyles.flashcardTranscription,
                color = NomiColors.TextTertiary,
                textAlign = TextAlign.Center,
                // fill = false so the row hugs its content and stays centered, while a long
                // transcription still wraps instead of pushing the speaker off the card.
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (onSpeakWord != null) {
            SpeakerButton(onClick = onSpeakWord)
        }
    }
}

/**
 * Speaker touch target. The press-scale (rather than a ripple) matches the rest of the
 * design system.
 *
 * The click consumes the pointer-down, which is what keeps a card's own detectTapGestures
 * from also firing a reveal.
 */
@Composable
fun SpeakerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val label = stringResource(Res.string.study_speak_word)
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = label,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        SpeakerIcon(
            color = NomiColors.TextSecondary,
            modifier = Modifier.graphicsLayer {
                val pressScale = if (isPressed) 0.86f else 1f
                scaleX = pressScale
                scaleY = pressScale
            }
        )
    }
}
