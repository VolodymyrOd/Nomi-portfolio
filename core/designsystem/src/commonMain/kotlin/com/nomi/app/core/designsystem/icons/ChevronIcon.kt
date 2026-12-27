package com.nomi.app.core.designsystem.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors

enum class ChevronDirection { Left, Up, Right, Down }

/**
 * Single V-shaped chevron, drawn once pointing right and rotated per [direction] —
 * the shared shape behind [ChevronLeft], [ChevronRight] and [ChevronDownIcon].
 */
@Composable
fun ChevronIcon(
    direction: ChevronDirection,
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = NomiColors.TextSecondary
) {
    Canvas(modifier = modifier.size(size)) {
        val degrees = when (direction) {
            ChevronDirection.Right -> 0f
            ChevronDirection.Down -> 90f
            ChevronDirection.Left -> 180f
            ChevronDirection.Up -> 270f
        }
        rotate(degrees) {
            val w = this.size.width
            val h = this.size.height
            val stroke = strokeWidth.toPx()
            drawLine(
                color = color,
                start = Offset(w * 0.2f, h * 0.15f),
                end = Offset(w * 0.8f, h * 0.5f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(w * 0.8f, h * 0.5f),
                end = Offset(w * 0.2f, h * 0.85f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/** Chevron pointing left, used as the back-button glyph. */
@Composable
fun ChevronLeft(
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    strokeWidth: Dp = 2.5.dp,
    color: Color = NomiColors.TextPrimary
) = ChevronIcon(ChevronDirection.Left, modifier, size, strokeWidth, color)

/** Chevron pointing right, used as the disclosure glyph on list rows. */
@Composable
fun ChevronRight(
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = NomiColors.TextTertiary
) = ChevronIcon(ChevronDirection.Right, modifier, size, strokeWidth, color)

/** Chevron pointing down, used as the dropdown affordance. */
@Composable
fun ChevronDownIcon(
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = NomiColors.TextSecondary
) = ChevronIcon(ChevronDirection.Down, modifier, size, strokeWidth, color)
