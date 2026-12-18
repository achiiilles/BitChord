package com.music.bitchord.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/**
 * O fio de uma folha, só na volta de cima: o arco dos dois cantos superiores e
 * a reta do topo entre eles. Os lados e a base ficam sem fio.
 *
 * Mesma espessura e mesma cor que o border que as folhas usavam; o raio vem do
 * próprio shape da folha (topStart), que é o mesmo do ModalBottomSheet. O traço
 * é recuado meio traço para dentro e centrado na borda, como o border fazia,
 * e desenhado depois do conteúdo, para ficar por cima do fundo da folha.
 */
internal fun Modifier.sheetTopEdge(
    width: Dp,
    color: Color,
    shape: RoundedCornerShape,
): Modifier = drawWithContent {
    drawContent()
    val stroke = width.toPx()
    if (stroke <= 0f) return@drawWithContent
    val inset = stroke / 2f
    val radius = (shape.topStart.toPx(size, this) - inset)
        .coerceAtLeast(0f)
        .coerceAtMost((size.width - stroke).coerceAtLeast(0f) / 2f)
    val left = inset
    val right = size.width - inset
    val top = inset
    val arcBottom = top + radius
    if (radius <= 0f) {
        drawLine(
            color = color,
            start = Offset(left, top),
            end = Offset(right, top),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        return@drawWithContent
    }
    val path = Path().apply {
        moveTo(left, arcBottom)
        arcTo(
            rect = Rect(left, top, left + 2f * radius, top + 2f * radius),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
        lineTo(right - radius, top)
        arcTo(
            rect = Rect(right - 2f * radius, top, right, top + 2f * radius),
            startAngleDegrees = 270f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}
