package com.nomi.app.feature.study.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.icons.CheckIcon
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.resources.Res
import com.nomi.app.resources.study_goal_reached_count
import com.nomi.app.resources.study_goal_reached_keep_going
import com.nomi.app.resources.study_goal_reached_title
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Full-screen success overlay shown the moment the user crosses their daily study goal.
 *
 * It layers a confetti burst, a spring-in gradient badge with an animated check, a pulsing
 * halo and fading-in copy. Everything is driven by pure Compose animation so it runs the same
 * on Android and iOS. Auto-dismisses after a few seconds; a tap anywhere dismisses early.
 */
@Composable
fun DailyGoalCelebration(
    cardsStudied: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    // Confetti life (0..1), badge pop, and the fade of scrim + copy are separate drivers so
    // the pieces can overlap: particles fly while the badge springs and the text catches up.
    val burst = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }
    val scrimAlpha = remember { Animatable(0f) }

    // Generated once so recomposition keeps the same confetti; a burst of ~48 shards.
    val particles = remember { generateConfetti(count = 48) }

    var dismissing by remember { mutableStateOf(false) }
    fun dismiss() {
        if (dismissing) return
        dismissing = true
        scope.launch {
            launch { contentAlpha.animateTo(0f, tween(200)) }
            scrimAlpha.animateTo(0f, tween(260))
            onDismiss()
        }
    }

    LaunchedEffectEntry(
        burst = burst,
        badgeScale = badgeScale,
        contentAlpha = contentAlpha,
        scrimAlpha = scrimAlpha,
        onAutoDismiss = { dismiss() }
    )

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f * scrimAlpha.value))
            .clickable(interactionSource = interaction, indication = null) { dismiss() },
        contentAlignment = Alignment.Center
    ) {
        // Confetti radiates from the screen centre, right behind the badge.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val origin = Offset(size.width / 2f, size.height * 0.42f)
            val reach = size.maxDimension
            val t = burst.value
            // Shards stay opaque most of their flight, then fade out over the last third.
            val fade = if (t < 0.7f) 1f else (1f - (t - 0.7f) / 0.3f).coerceIn(0f, 1f)
            particles.forEach { p ->
                val distance = p.speed * reach * t
                val gravity = p.gravity * reach * t * t
                val x = origin.x + cos(p.angle) * distance
                val y = origin.y + sin(p.angle) * distance + gravity
                val half = p.size / 2f
                rotate(degrees = p.startRotation + p.spin * t, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = p.color.copy(alpha = p.color.alpha * fade),
                        topLeft = Offset(x - half, y - half * p.aspect),
                        size = Size(p.size, p.size * p.aspect),
                        cornerRadius = CornerRadius(p.size * 0.25f)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            CelebrationBadge(scale = badgeScale.value)

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(Res.string.study_goal_reached_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(contentAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = pluralStringResource(
                    Res.plurals.study_goal_reached_count,
                    cardsStudied,
                    cardsStudied
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(contentAlpha.value)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(Res.string.study_goal_reached_keep_going),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(contentAlpha.value)
            )
        }
    }
}

/**
 * The central gradient disc with a pulsing halo and a checkmark. [scale] drives the
 * spring-in pop; the halo pulses forever on its own transition.
 */
@Composable
private fun CelebrationBadge(scale: Float) {
    val pulse by rememberInfiniteTransition(label = "halo").animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo-scale"
    )

    Box(
        modifier = Modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft pulsing halo behind the disc.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f * pulse * scale.coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NomiColors.GradientEnd.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius.coerceAtLeast(1f)
                ),
                radius = radius.coerceAtLeast(1f)
            )
        }

        // Gradient disc.
        Box(
            modifier = Modifier
                .size(120.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            CheckIcon(size = 120.dp)
        }
    }
}

/** A single confetti shard with its flight parameters, all in size-relative units. */
private class ConfettiShard(
    val angle: Float,
    val speed: Float,
    val gravity: Float,
    val color: Color,
    val size: Float,
    val aspect: Float,
    val startRotation: Float,
    val spin: Float
)

private fun generateConfetti(count: Int): List<ConfettiShard> {
    val random = Random(0)
    val palette = listOf(
        NomiColors.GradientStart,
        NomiColors.GradientEnd,
        NomiColors.AccentBlue,
        NomiColors.AccentYellow,
        NomiColors.Success,
        NomiColors.StreakOrange,
        NomiColors.Error
    )
    return List(count) {
        // Bias upward so shards launch and then arc back down under gravity.
        val angle = (random.nextFloat() * 2f * PI.toFloat()) - (PI.toFloat() / 2f)
        ConfettiShard(
            angle = angle,
            speed = 0.18f + random.nextFloat() * 0.42f,
            gravity = 0.25f + random.nextFloat() * 0.45f,
            color = palette[random.nextInt(palette.size)],
            size = 14f + random.nextFloat() * 18f,
            aspect = 0.5f + random.nextFloat() * 0.9f,
            startRotation = random.nextFloat() * 360f,
            spin = (random.nextFloat() - 0.5f) * 720f
        )
    }
}

/** Runs the entry timeline once, then triggers auto-dismiss. */
@Composable
private fun LaunchedEffectEntry(
    burst: Animatable<Float, *>,
    badgeScale: Animatable<Float, *>,
    contentAlpha: Animatable<Float, *>,
    scrimAlpha: Animatable<Float, *>,
    onAutoDismiss: () -> Unit
) {
    LaunchedEffect(Unit) {
        launch { scrimAlpha.animateTo(1f, tween(220)) }
        launch { burst.animateTo(1f, tween(1600, easing = LinearEasing)) }
        launch {
            delay(100)
            badgeScale.animateTo(
                1f,
                spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow)
            )
        }
        launch {
            delay(320)
            contentAlpha.animateTo(1f, tween(380))
        }
        delay(2800)
        onAutoDismiss()
    }
}
