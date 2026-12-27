package com.nomi.app.core.designsystem.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Checkmark glyph: two strokes forming a "✓". [strokeWidthRatio] is relative to the
 * canvas size so the mark stays proportional at any [size].
 */
@Composable
fun CheckIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    color: Color = Color.White,
    strokeWidthRatio: Float = 0.085f
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.minDimension
        val stroke = Stroke(width = w * strokeWidthRatio, cap = StrokeCap.Round)
        val start = Offset(w * 0.30f, w * 0.52f)
        val mid = Offset(w * 0.45f, w * 0.66f)
        val end = Offset(w * 0.72f, w * 0.36f)
        drawLine(color, start, mid, stroke.width, cap = stroke.cap)
        drawLine(color, mid, end, stroke.width, cap = stroke.cap)
    }
}
