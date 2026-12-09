package com.viniciushc3.treino.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.viniciushc3.treino.data.HrPoint
import com.viniciushc3.treino.data.RoutePoint
import kotlin.math.cos

/** Desenha o percurso (sem mapa de fundo), mantendo a proporção real. */
@Composable
fun RouteMap(points: List<RoutePoint>, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.secondary) {
    if (points.size < 2) return
    val bg = MaterialTheme.colorScheme.surfaceContainerHigh
    val startColor = MaterialTheme.colorScheme.primary
    val endColor = MaterialTheme.colorScheme.error
    Canvas(
        modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
    ) {
        val latMid = points.map { it.lat }.average()
        val k = cos(Math.toRadians(latMid))
        val xs = points.map { it.lon * k }
        val ys = points.map { it.lat }
        val minX = xs.min(); val maxX = xs.max(); val minY = ys.min(); val maxY = ys.max()
        val pad = 16.dp.toPx()
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad
        val spanX = (maxX - minX).coerceAtLeast(1e-9)
        val spanY = (maxY - minY).coerceAtLeast(1e-9)
        val scale = minOf(w / spanX, h / spanY)
        val offX = pad + (w - spanX * scale) / 2
        val offY = pad + (h - spanY * scale) / 2
        fun p(i: Int) = Offset((offX + (xs[i] - minX) * scale).toFloat(), (offY + (maxY - ys[i]) * scale).toFloat())
        val path = Path().apply {
            moveTo(p(0).x, p(0).y)
            for (i in 1 until points.size) lineTo(p(i).x, p(i).y)
        }
        drawPath(path, color, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(startColor, 6.dp.toPx(), p(0))
        drawCircle(endColor, 6.dp.toPx(), p(points.lastIndex))
    }
}

/** Gráfico de frequência cardíaca ao longo da sessão. */
@Composable
fun HeartRateChart(points: List<HrPoint>, modifier: Modifier = Modifier, color: Color = Color(0xFFEF4444)) {
    if (points.size < 2) return
    val grid = MaterialTheme.colorScheme.outlineVariant
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val minBpm = (points.minOf { it.bpm } / 10) * 10
    val maxBpm = ((points.maxOf { it.bpm } + 9) / 10) * 10
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Text("$maxBpm bpm", style = MaterialTheme.typography.labelSmall, color = label, modifier = Modifier.weight(1f))
        }
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val t0 = points.first().t.toFloat()
            val t1 = points.last().t.toFloat().coerceAtLeast(t0 + 1)
            val span = (maxBpm - minBpm).coerceAtLeast(10).toFloat()
            for (i in 0..2) {
                val y = size.height * i / 2f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            fun o(pt: HrPoint) = Offset(
                (pt.t - t0) / (t1 - t0) * size.width,
                size.height - (pt.bpm - minBpm) / span * size.height,
            )
            val path = Path().apply {
                moveTo(o(points[0]).x, o(points[0]).y)
                points.drop(1).forEach { lineTo(o(it).x, o(it).y) }
            }
            drawPath(path, color, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
        }
        Text("$minBpm bpm", style = MaterialTheme.typography.labelSmall, color = label)
    }
}

/** Barras simples (ex.: km por semana). */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, valueLabel: (Double) -> String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.secondary) {
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(0.001)
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (v > 0) valueLabel(v) else "", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.BottomCenter) {
                    Canvas(Modifier.fillMaxWidth().height(100.dp)) {
                        drawRoundRect(track, size = size, cornerRadius = CornerRadius(6f, 6f))
                        val h = (v / max * size.height).toFloat()
                        drawRoundRect(color, topLeft = Offset(0f, size.height - h), size = Size(size.width, h), cornerRadius = CornerRadius(6f, 6f))
                    }
                }
                Text(labels.getOrElse(i) { "" }, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}
