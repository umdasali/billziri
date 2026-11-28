package com.billziri.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.billziri.ui.theme.BrandBlue
import com.billziri.ui.theme.BrandCyan
import com.billziri.ui.theme.billZiri
import com.billziri.util.formatCompactPaise
import com.billziri.util.niceMaxPaise

data class ChartColors(
    val line: Color,
    val areaTop: Color,
    val grid: Color,
    val label: Color,
    val nodeFill: Color,
    val nodeRing: Color,
) {
    companion object {
        /** For a white card. */
        @Composable
        fun onSurface() = ChartColors(
            line = BrandCyan, areaTop = BrandCyan.copy(alpha = 0.22f), grid = MaterialTheme.billZiri.subtle,
            label = MaterialTheme.billZiri.textMuted, nodeFill = MaterialTheme.colorScheme.surface, nodeRing = BrandBlue,
        )

        /** For the gradient hero card. */
        fun onGradient() = ChartColors(
            line = Color.White, areaTop = Color.White.copy(alpha = 0.34f), grid = Color.White.copy(alpha = 0.22f),
            label = Color.White.copy(alpha = 0.75f), nodeFill = Color.White, nodeRing = Color(0xFF4E4CE6),
        )
    }
}

private fun lerp(a: List<Float>, b: List<Float>, t: Float): List<Float> = a.indices.map { a[it] + (b[it] - a[it]) * t }

/**
 * Smooth line chart with area fill. Whenever the data changes the line morphs from the old shape
 * to the new one (and grows up from the baseline the first time), and the y axis scale glides to
 * its new round maximum. Axis labels are drawn on the canvas so they line up with gridlines and points.
 */
@Composable
fun IncomeChart(
    labels: List<String>,
    valuesPaise: List<Long>,
    modifier: Modifier = Modifier,
    colors: ChartColors = ChartColors.onSurface(),
    height: Dp = 150.dp,
) {
    require(labels.size == valuesPaise.size) { "one label per value" }
    val target = valuesPaise.map { it.toFloat() }
    val progress = remember { Animatable(1f) }
    var from by remember { mutableStateOf(List(target.size) { 0f }) }
    var to by remember { mutableStateOf(List(target.size) { 0f }) }
    LaunchedEffect(valuesPaise) {
        from = lerp(from, to, progress.value) // continue from wherever the last morph had got to
        to = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val t = progress.value
    val shown = lerp(from, to, t)
    val fromMax = niceMaxPaise(from.maxOrNull()?.toLong() ?: 0L).toFloat()
    val toMax = niceMaxPaise(to.maxOrNull()?.toLong() ?: 0L).toFloat()
    val maxPaise = fromMax + (toMax - fromMax) * t

    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.label)

    Canvas(modifier.fillMaxWidth().height(height)) {
        val gutter = 44.dp.toPx()
        val top = 8.dp.toPx()
        val labelRow = 24.dp.toPx()
        val chartH = size.height - top - labelRow
        val plotLeft = gutter + 12.dp.toPx()
        val plotW = size.width - plotLeft - 12.dp.toPx()

        fun yOf(v: Float) = top + (1f - v / maxPaise).coerceIn(0f, 1f) * chartH
        fun xOf(i: Int) = plotLeft + plotW * i / (shown.size - 1).coerceAtLeast(1)

        listOf(maxPaise, maxPaise / 2, 0f).forEach { v ->
            val y = yOf(v)
            drawLine(colors.grid, Offset(gutter, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
            val m = measurer.measure(formatCompactPaise(v.toLong()), labelStyle)
            drawText(m, topLeft = Offset(0f, y - m.size.height / 2f))
        }

        val points = shown.indices.map { Offset(xOf(it), yOf(shown[it])) }
        val line = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                val a = points[i - 1]; val b = points[i]; val mx = (a.x + b.x) / 2
                cubicTo(mx, a.y, mx, b.y, b.x, b.y)
            }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(points.last().x, yOf(0f)); lineTo(points.first().x, yOf(0f)); close()
        }
        drawPath(area, Brush.verticalGradient(listOf(colors.areaTop, colors.areaTop.copy(alpha = 0f)), startY = top, endY = yOf(0f)))
        drawPath(line, colors.line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEach {
            drawCircle(colors.nodeFill, 5.dp.toPx(), it)
            drawCircle(colors.nodeRing, 5.dp.toPx(), it, style = Stroke(2.dp.toPx()))
        }

        labels.forEachIndexed { i, text ->
            val m = measurer.measure(text, labelStyle)
            val x = (points[i].x - m.size.width / 2f).coerceIn(0f, size.width - m.size.width)
            drawText(m, topLeft = Offset(x, size.height - labelRow + 8.dp.toPx()))
        }
    }
}
