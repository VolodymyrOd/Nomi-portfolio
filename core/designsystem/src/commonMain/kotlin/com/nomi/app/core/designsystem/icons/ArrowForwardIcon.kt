package com.nomi.app.core.designsystem.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors

/**
 * Rightward arrow: a horizontal shaft with a chevron head.
 *
 * Drawn on Canvas rather than pulled from Material Icons, matching SpeakerIcon and the
 * bottom-nav icons — the project ships no icon dependency, and the multiplatform
 * material-icons artifact stopped at Compose 1.7.3, well behind this project.
 */
@Composable
fun ArrowForwardIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    color: Color = NomiColors.TextSecondary
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = Stroke(
            width = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        // Horizontal shaft.
        drawLine(
            color = color,
            start = Offset(s * 0.12f, s * 0.5f),
            end = Offset(s * 0.82f, s * 0.5f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
        // Arrowhead.
        val head = Path().apply {
            moveTo(s * 0.55f, s * 0.28f)
            lineTo(s * 0.85f, s * 0.5f)
            lineTo(s * 0.55f, s * 0.72f)
        }
        drawPath(head, color, style = stroke)
    }
}
