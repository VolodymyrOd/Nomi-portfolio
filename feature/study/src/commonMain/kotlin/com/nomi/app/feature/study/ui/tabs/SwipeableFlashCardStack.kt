package com.nomi.app.feature.study.ui.tabs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.StudyItem
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_rating_again
import com.nomi.app.resources.button_rating_easy
import com.nomi.app.resources.button_rating_good
import com.nomi.app.resources.swipe_hint_again_format
import com.nomi.app.resources.swipe_hint_easy_format
import com.nomi.app.resources.swipe_hint_good_format
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * Swipeable flashcard stack.
 *
 * - Drag left / right / up to rate (Again / Easy / Good) with spring-back
 *   below the threshold and a fling-off animation above it.
 * - [pendingSwipe] lets the rating buttons trigger the same fling animation
 *   programmatically; the stack calls [onPendingSwipeConsumed] once handled.
 * - Uses only common Compose Multiplatform APIs (foundation gestures +
 *   animation), so behavior is identical on Android and iOS.
 * - [onSectionTap] is called when user taps on card or a specific HiddenStub section
 * - [onSpeakWord] is called with the top card when its speaker is tapped
 */
@Composable
fun SwipeableFlashCardStack(
    items: List<StudyItem>,
    currentIndex: Int,
    revealState: RevealState,
    pendingSwipe: CardRating?,
    onSectionTap: (TappedSection) -> Unit,
    onSwiped: (CardRating) -> Unit,
    onPendingSwipeConsumed: () -> Unit,
    onSpeakWord: (Card) -> Unit,
    modifier: Modifier = Modifier,
    // Deck display names keyed by deck id. Empty outside the "All cards" session; when a
    // card's deck is present, its name is shown as a chip at the top of the card face.
    deckNamesById: Map<String, String> = emptyMap(),
    // Learning language per deck id, which decides whether a card shows its transcription.
    deckLanguagesById: Map<String, Language> = emptyMap()
) {
    val topItem = items.getOrNull(currentIndex) ?: return
    val topCard = topItem.card

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val thresholdPx = widthPx * 0.28f
        val stackOffsetPx = with(LocalDensity.current) { 14.dp.toPx() }

        // Keyed on the card id so offsets reset whenever a new card comes on top
        val offsetX = remember(topItem.key) { Animatable(0f) }
        val offsetY = remember(topItem.key) { Animatable(0f) }
        var isAnimatingOut by remember(topItem.key) { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        val springBack = spring<Float>(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )

        suspend fun animateOff(rating: CardRating) {
            isAnimatingOut = true
            val spec = tween<Float>(durationMillis = 240, easing = FastOutLinearInEasing)
            when (rating) {
                CardRating.Again -> offsetX.animateTo(-widthPx * 1.4f, spec)
                CardRating.Easy -> offsetX.animateTo(widthPx * 1.4f, spec)
                CardRating.Good -> offsetY.animateTo(-heightPx * 1.3f, spec)
            }
        }

        suspend fun resetPosition() {
            // If the same card instance stays on top (e.g. "Again" with a single
            // remaining card), the Animatables are reused — snap them back.
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
            isAnimatingOut = false
        }

        // Programmatic swipes triggered by the always-visible rating buttons
        LaunchedEffect(pendingSwipe, topItem.key) {
            val rating = pendingSwipe ?: return@LaunchedEffect
            if (!isAnimatingOut) {
                animateOff(rating)
                onPendingSwipeConsumed()
                onSwiped(rating)
                resetPosition()
            } else {
                onPendingSwipeConsumed()
            }
        }

        // ---- Back cards (up to two), scaling up as the top card is dragged ----
        listOf(2, 1).forEach { depth ->
            val itemIndex = currentIndex + depth
            if (itemIndex <= items.lastIndex) {
                val backItem = items[itemIndex]
                FlashCardFace(
                    card = backItem.card,
                    front = backItem.front,
                    revealState = RevealState(),
                    onSectionTap = {},
                    deckName = deckNamesById[backItem.card.deckId],
                    language = deckLanguagesById[backItem.card.deckId],
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val dragProgress =
                                (maxOf(abs(offsetX.value), abs(offsetY.value)) / thresholdPx)
                                    .coerceIn(0f, 1f)
                            val t = depth - dragProgress
                            scaleX = 1f - 0.045f * t
                            scaleY = 1f - 0.045f * t
                            translationY = stackOffsetPx * t
                        }
                )
            }
        }

        // ---- Top (interactive) card ----
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offsetX.value
                    translationY = offsetY.value
                    rotationZ = (offsetX.value / thresholdPx).coerceIn(-1.5f, 1.5f) * 7f
                }
                .pointerInput(topItem.key) {
                    detectTapGestures {
                        if (!isAnimatingOut) onSectionTap(TappedSection.Card)
                    }
                }
                .pointerInput(topItem.key) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            if (isAnimatingOut) return@detectDragGestures
                            change.consume()
                            scope.launch {
                                offsetX.snapTo(offsetX.value + dragAmount.x)
                                offsetY.snapTo(offsetY.value + dragAmount.y)
                            }
                        },
                        onDragEnd = {
                            if (!isAnimatingOut) {
                                scope.launch {
                                    val rating =
                                        resolveSwipe(offsetX.value, offsetY.value, thresholdPx)
                                    if (rating != null) {
                                        animateOff(rating)
                                        onSwiped(rating)
                                        resetPosition()
                                    } else {
                                        launch { offsetX.animateTo(0f, springBack) }
                                        launch { offsetY.animateTo(0f, springBack) }
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                launch { offsetX.animateTo(0f, springBack) }
                                launch { offsetY.animateTo(0f, springBack) }
                            }
                        }
                    )
                }
        ) {
            FlashCardFace(
                card = topCard,
                front = topItem.front,
                revealState = revealState,
                onSectionTap = onSectionTap,
                onSpeakWord = { onSpeakWord(topCard) },
                deckName = deckNamesById[topCard.deckId],
                language = deckLanguagesById[topCard.deckId],
                modifier = Modifier.fillMaxSize()
            )

            // Directional feedback while dragging — fades in with drag distance
            SwipeHintBadge(
                label = stringResource(Res.string.swipe_hint_again_format, stringResource(Res.string.button_rating_again)),
                color = NomiColors.RatingAgain,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
                    .graphicsLayer {
                        alpha = if (abs(offsetX.value) >= abs(offsetY.value)) {
                            (-offsetX.value / thresholdPx).coerceIn(0f, 1f)
                        } else 0f
                    }
            )
            SwipeHintBadge(
                label = stringResource(Res.string.swipe_hint_easy_format, stringResource(Res.string.button_rating_easy)),
                color = NomiColors.RatingEasy,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp)
                    .graphicsLayer {
                        alpha = if (abs(offsetX.value) >= abs(offsetY.value)) {
                            (offsetX.value / thresholdPx).coerceIn(0f, 1f)
                        } else 0f
                    }
            )
            SwipeHintBadge(
                label = stringResource(Res.string.swipe_hint_good_format, stringResource(Res.string.button_rating_good)),
                color = NomiColors.GradientStart,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(20.dp)
                    .graphicsLayer {
                        alpha = if (abs(offsetY.value) > abs(offsetX.value)) {
                            (-offsetY.value / thresholdPx).coerceIn(0f, 1f)
                        } else 0f
                    }
            )
        }
    }
}

/** Maps a released drag position to a rating, or null if below the threshold. */
private fun resolveSwipe(x: Float, y: Float, threshold: Float): CardRating? {
    val horizontalDominant = abs(x) >= abs(y)
    return when {
        !horizontalDominant && y < -threshold -> CardRating.Good
        horizontalDominant && x < -threshold -> CardRating.Again
        horizontalDominant && x > threshold -> CardRating.Easy
        else -> null
    }
}
