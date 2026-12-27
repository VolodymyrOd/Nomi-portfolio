package com.nomi.app.core.designsystem.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors

/**
 * Speaker glyph: a filled cone with two sound waves radiating from its mouth.
 *
 * Drawn on Canvas rather than pulled from Material Icons, matching PencilIcon and the
 * bottom-nav icons — the project ships no icon dependency, and the multiplatform
 * material-icons artifact stopped at Compose 1.7.3, well behind this project.
 */
@Composable
fun SpeakerIcon(
    modifier: Modifier = Modifier,
    color: Color = NomiColors.TextSecondary
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val s = size.minDimension

        // Cone: a rectangular back plate on the left flaring into the horn on the right.
        val cone = Path().apply {
            moveTo(s * 0.08f, s * 0.37f)
            lineTo(s * 0.24f, s * 0.37f)
            lineTo(s * 0.46f, s * 0.15f)
            lineTo(s * 0.46f, s * 0.85f)
            lineTo(s * 0.24f, s * 0.63f)
            lineTo(s * 0.08f, s * 0.63f)
            close()
        }
        drawPath(cone, color)

        // Two arcs from the horn's mouth; the outer one is fainter so the glyph reads as
        // sound falling off with distance rather than as two equal strokes.
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        listOf(0.16f to 1f, 0.30f to 0.5f).forEach { (radiusFactor, alphaFactor) ->
            val r = s * radiusFactor
            drawArc(
                color = color.copy(alpha = color.alpha * alphaFactor),
                startAngle = -52f,
                sweepAngle = 104f,
                useCenter = false,
                topLeft = Offset(s * 0.54f - r, s * 0.5f - r),
                size = Size(r * 2f, r * 2f),
                style = stroke
            )
        }
    }
}
