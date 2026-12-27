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
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors

/**
 * Compact pencil (edit) icon
 */
@Composable
fun PencilIcon(
    modifier: Modifier = Modifier,
    color: Color = NomiColors.AccentBlue
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val s = size.minDimension
        val strokeWidth = 1.5.dp.toPx()

        val stroke = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Diagonal axis: eraser at upper-left, tip at lower-right
        val end = Offset(s * 0.16f, s * 0.16f)     // eraser end (upper-left)
        val neck = Offset(s * 0.32f, s * 0.32f)    // ferrule / wood start
        val shoulder = Offset(s * 0.70f, s * 0.70f) // where wood narrows to point
        val tip = Offset(s * 0.86f, s * 0.86f)     // graphite point (lower-right)

        // Half-width perpendicular to the 45° axis
        val half = s * 0.11f
        val perp = Offset(-half * 0.707f, half * 0.707f)

        // Body: eraser end -> down one side to shoulder -> tip -> back up other side
        val body = Path().apply {
            moveTo(end.x + perp.x, end.y + perp.y)
            lineTo(shoulder.x + perp.x, shoulder.y + perp.y)
            lineTo(tip.x, tip.y)
            lineTo(shoulder.x - perp.x, shoulder.y - perp.y)
            lineTo(end.x - perp.x, end.y - perp.y)
            close()
        }
        drawPath(body, color, style = stroke)

        // Ferrule band (metal collar between eraser and wood)
        drawLine(
            color = color,
            start = Offset(neck.x + perp.x, neck.y + perp.y),
            end = Offset(neck.x - perp.x, neck.y - perp.y),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        // Shoulder line where the wood tapers to the point
        drawLine(
            color = color,
            start = Offset(shoulder.x + perp.x, shoulder.y + perp.y),
            end = Offset(shoulder.x - perp.x, shoulder.y - perp.y),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
