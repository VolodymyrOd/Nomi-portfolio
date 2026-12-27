package com.nomi.app.feature.study.ui.tabs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.domain.study.findWordRange
import com.nomi.app.core.domain.study.maskWordInExample
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.showsTranscription
import com.nomi.app.feature.study.ui.components.DeckNameChip
import com.nomi.app.feature.study.ui.components.StudyWordBlock
import com.nomi.app.resources.Res
import com.nomi.app.resources.study_stub_tap_to_reveal
import org.jetbrains.compose.resources.stringResource

/** The always-visible front text for this card given its resolved [front] side. */
fun Card.frontText(front: ResolvedCardFront): String =
    if (front == ResolvedCardFront.Word) word else translation

/** The revealed "back" text (the side not shown on the front) for this card. */
fun Card.backText(front: ResolvedCardFront): String =
    if (front == ResolvedCardFront.Word) translation else word

/**
 * A single card face with two-stage reveal.
 * Supports tapping on specific HiddenStub sections to control reveal order.
 *
 * The front shows either the word or its translation per [front]; the opposite
 * side is the revealable "translation" section. The description and back sections
 * are omitted entirely when the card has no text for them.
 *
 * The transcription follows the word to whichever side it lands on, so it stays hidden
 * with the word when studying translation-first — showing it up front would give the
 * pronunciation away before the learner recalls the word. The speaker travels with the
 * word for the same reason, and because only the word is ever spoken: the translation is
 * in the learner's native language, so pronouncing it teaches nothing.
 *
 * The example sentence (when the card has one) lives inside the description section and
 * uncovers with it on a single tap — the two are read together as one explanation, so
 * splitting them across two taps only added a step. The section therefore exists whenever
 * the card has a description *or* an example. Word-first the sentence shows in full with
 * the word highlighted; translation-first the word is cloze-masked (`_____`) so the
 * sentence stays a recall cue without spelling out the answer, and un-masks once the word
 * side is revealed. If the word can't be found in the sentence (e.g. it appears inflected),
 * the sentence stays hidden until the word is revealed instead of leaking it.
 *
 * [onSpeakWord] is null for the non-interactive cards behind the top one, which renders
 * no speaker at all — their word area is covered by the top card anyway.
 *
 * [deckName], when non-null, is shown as a small chip at the top of the card — used by the
 * mixed "All cards" session so the learner can see which deck each card comes from.
 */
@Composable
fun FlashCardFace(
    card: Card,
    front: ResolvedCardFront,
    revealState: RevealState,
    onSectionTap: (TappedSection) -> Unit,
    modifier: Modifier = Modifier,
    onSpeakWord: (() -> Unit)? = null,
    deckName: String? = null,
    language: Language? = null
) {
    val backText = card.backText(front)
    val description = card.description?.takeIf { it.isNotBlank() }
    val example = card.example?.takeIf { it.isNotBlank() }
    // Description and example share one hidden section, so it exists if either does.
    val hasDescription = description != null || example != null
    val hasBack = backText.isNotBlank()
    // Most spellings say enough on their own; only a few languages earn the extra line
    // (see Language.showsTranscription).
    val transcription = card.transcription
        ?.takeIf { it.isNotBlank() && language?.showsTranscription == true }
    NomiCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (deckName != null) {
                DeckNameChip(name = deckName)
            }

            Spacer(modifier = Modifier.weight(1f))

            // Always visible: the front side (word or translation, per the resolved front)
            StudyWordBlock(
                text = card.frontText(front),
                style = NomiTextStyles.flashcardWord,
                transcription = transcription?.takeIf { front == ResolvedCardFront.Word },
                onSpeakWord = onSpeakWord?.takeIf { front == ResolvedCardFront.Word }
            )

            // Description + example section — one stub, revealed together
            if (hasDescription) {
                Spacer(modifier = Modifier.height(24.dp))
                key(card.id) {
                    RevealableSection(
                        revealed = revealState.descriptionRevealed,
                        minHeight = 52.dp,
                        onClick = { onSectionTap(TappedSection.Description) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (description != null) {
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = NomiColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (example != null) {
                                ExampleSentenceBlock(
                                    sentence = example,
                                    word = card.word,
                                    // Translation-first the word stays cloze-masked
                                    // until its own section is revealed.
                                    wordVisible = front == ResolvedCardFront.Word ||
                                        revealState.translationRevealed,
                                    topSpacing = if (description != null) 16.dp else 0.dp
                                )
                            }
                        }
                    }
                }
            }

            // Back section (the side not shown on the front) — omitted when empty
            if (hasBack) {
                Spacer(modifier = Modifier.height(20.dp))
                key(card.id) {
                    RevealableSection(
                        revealed = revealState.translationRevealed,
                        minHeight = 96.dp,
                        onClick = { onSectionTap(TappedSection.Translation) }
                    ) {
                        StudyWordBlock(
                            text = backText,
                            style = NomiTextStyles.flashcardTranslation,
                            transcription = transcription
                                ?.takeIf { front == ResolvedCardFront.Translation },
                            onSpeakWord = onSpeakWord
                                ?.takeIf { front == ResolvedCardFront.Translation },
                            accessorySpacing = 6.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

/**
 * The card's example sentence, shown inside the description section.
 *
 * With [wordVisible] the full sentence renders with the target word bolded; otherwise
 * the word is cloze-masked, and when masking fails (inflected word) nothing renders at
 * all so the hidden word never leaks.
 *
 * [topSpacing] is the gap above the sentence — zero when it is the section's only content,
 * so it doesn't hang below the stub's top edge.
 */
@Composable
internal fun ExampleSentenceBlock(
    sentence: String,
    word: String,
    wordVisible: Boolean,
    modifier: Modifier = Modifier,
    topSpacing: Dp = 16.dp
) {
    val text = if (wordVisible) {
        highlightWordInExample(sentence, word, NomiColors.TextPrimary)
    } else {
        maskWordInExample(sentence, word)?.let { AnnotatedString(it) }
    }
    if (text == null) return

    Spacer(modifier = Modifier.height(topSpacing))
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
            color = NomiColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * [sentence] as an [AnnotatedString] with the first occurrence of [word] bolded and drawn
 * in [wordColor] — bold alone barely registers against the sentence's italic secondary
 * text, so the target word also steps up to the primary text color.
 */
internal fun highlightWordInExample(
    sentence: String,
    word: String,
    wordColor: Color
): AnnotatedString =
    buildAnnotatedString {
        val range = findWordRange(sentence, word)
        if (range == null) {
            append(sentence)
        } else {
            append(sentence.substring(0, range.first))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = wordColor)) {
                append(sentence.substring(range.first, range.last + 1))
            }
            append(sentence.substring(range.last + 1))
        }
    }

/**
 * A card section that keeps its size whether or not it is revealed.
 *
 * [content] is always measured — while hidden it is simply drawn fully transparent and the
 * stub is laid over it at exactly its size. That is what stops the card from reflowing on
 * reveal: the space is already reserved, so nothing below it shifts. [minHeight] is only a
 * floor for content shorter than a comfortable tap target.
 *
 * The hidden content is stripped of semantics so screen readers can't read out an answer
 * the learner hasn't uncovered yet, and the stub sits on top so its click — not any
 * control inside the content, such as the translation's speaker button — takes the tap.
 */
@Composable
internal fun RevealableSection(
    revealed: Boolean,
    minHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val contentAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "reveal"
    )
    Box(modifier = modifier.fillMaxWidth().heightIn(min = minHeight)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .graphicsLayer { alpha = contentAlpha }
                .then(if (revealed) Modifier else Modifier.clearAndSetSemantics {})
        ) {
            content()
        }
        if (contentAlpha < 1f) {
            HiddenStub(
                onClick = onClick,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 1f - contentAlpha }
            )
        }
    }
}

/**
 * Placeholder for hidden card content: a dashed outline enclosing a "Tap to reveal"
 * label. Left unfilled so it reads as an empty slot waiting to be opened rather than as
 * a disabled surface. Sized by the caller — see [RevealableSection]. Clickable when
 * onClick is provided.
 */
@Composable
fun HiddenStub(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val outlineColor = NomiColors.TextTertiary.copy(alpha = 0.45f)
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                val dash = 6.dp.toPx()
                val gap = 6.dp.toPx()
                val radius = 16.dp.toPx()
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap))
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(Res.string.study_stub_tap_to_reveal),
            style = MaterialTheme.typography.bodyLarge,
            color = NomiColors.TextSecondary
        )
    }
}

/** Small translucent chip shown while dragging, indicating the rating direction. */
@Composable
internal fun SwipeHintBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = color
        )
    }
}
