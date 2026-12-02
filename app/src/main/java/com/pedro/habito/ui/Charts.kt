package com.pedro.habito.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Checkin
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.StatsCalculator
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ChartCard(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(14.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

/** Gráfico de barras simples, com rótulos e linha de meta opcional. */
@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    color: Color,
    max: Float? = null,
    target: Float? = null,
    highlightLast: Boolean = false,
    valueLabel: (Float) -> String = { if (it == it.toInt().toFloat()) it.toInt().toString() else "%.0f%%".format(it * 100) },
    height: Int = 140,
) {
    val top = (max ?: values.maxOrNull() ?: 1f).coerceAtLeast(target ?: 0f).coerceAtLeast(0.0001f)
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            values.forEach { v ->
                Text(
                    if (v > 0f) valueLabel(v) else "", Modifier.weight(1f), fontSize = 9.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                )
            }
        }
        Canvas(Modifier.fillMaxWidth().height(height.dp)) {
            val n = values.size.coerceAtLeast(1)
            val gap = 4.dp.toPx()
            val bw = (size.width - gap * (n - 1)) / n
            values.forEachIndexed { i, v ->
                val x = i * (bw + gap)
                drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), CornerRadius(6f))
                val h = size.height * (v / top).coerceIn(0f, 1f)
                val c = if (highlightLast && i == values.lastIndex) color else color.copy(alpha = if (highlightLast) 0.6f else 1f)
                if (h > 0f) drawRoundRect(c, Offset(x, size.height - h), Size(bw, h), CornerRadius(6f))
            }
            target?.let {
                val y = size.height * (1 - (it / top).coerceIn(0f, 1f))
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            labels.forEach { l ->
                Text(l, Modifier.weight(1f), fontSize = 10.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

/** Linha com área preenchida (0..1). */
@Composable
fun LineChart(values: List<Float>, color: Color, startLabel: String, endLabel: String) {
    val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Column {
        Canvas(Modifier.fillMaxWidth().height(130.dp)) {
            for (i in 0..4) {
                val y = size.height * i / 4f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), 1f)
            }
            if (values.size < 2) return@Canvas
            val step = size.width / (values.size - 1)
            val line = Path()
            val area = Path()
            values.forEachIndexed { i, v ->
                val x = i * step
                val y = size.height * (1 - v.coerceIn(0f, 1f))
                if (i == 0) { line.moveTo(x, y); area.moveTo(x, size.height); area.lineTo(x, y) } else { line.lineTo(x, y); area.lineTo(x, y) }
            }
            area.lineTo(size.width, size.height); area.close()
            drawPath(area, color.copy(alpha = 0.18f))
            drawPath(line, color, style = Stroke(width = 3.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(startLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(values.lastOrNull()?.times(100))?.toInt() ?: 0}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
            Text(endLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Barras horizontais com rótulo (ex.: taxa por hábito). */
@Composable
fun HBars(items: List<Triple<String, Float, Color>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, v, c) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.width(120.dp), maxLines = 1, fontSize = 13.sp)
                Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(c.copy(alpha = 0.15f))) {
                    Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(14.dp).clip(RoundedCornerShape(7.dp)).background(c))
                }
                Text("${(v * 100).toInt()}%", Modifier.width(44.dp), textAlign = TextAlign.End, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

val weekdayShort = listOf("S", "T", "Q", "Q", "S", "S", "D")

/** Calendário mensal navegável. */
@Composable
fun MonthCalendar(checkins: Map<Long, Checkin>, color: Color, target: Int) {
    var offset by remember { mutableIntStateOf(0) }
    val ym = YearMonth.now().plusMonths(offset.toLong())
    val today = Days.today()
    val first = ym.atDay(1)
    val lead = first.dayOfWeek.value - 1
    val days = ym.lengthOfMonth()
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    val monthName = ym.month.getDisplayName(TextStyle.FULL, Locale("pt", "BR")).replaceFirstChar { it.uppercase() }
    val done = (1..days).count { d ->
        checkins[ym.atDay(d).toEpochDay()]?.let { it.type != CheckType.FREEZE && StatsCalculator.isComplete(it, target) } == true
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { offset-- }) { Text("‹", fontSize = 22.sp) }
            Text("$monthName ${ym.year}", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            TextButton(onClick = { if (offset < 0) offset++ }, enabled = offset < 0) { Text("›", fontSize = 22.sp) }
        }
        Row(Modifier.fillMaxWidth()) {
            weekdayShort.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        val cells = lead + days
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c
                    val dayNum = idx - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..days) {
                            val ep = ym.atDay(dayNum).toEpochDay()
                            val ck = checkins[ep]
                            val bg = when {
                                ck == null -> empty
                                ck.type == CheckType.FREEZE -> Ice.copy(alpha = 0.6f)
                                ck.type == CheckType.MINI -> color.copy(alpha = 0.55f)
                                StatsCalculator.isComplete(ck, target) -> color
                                else -> color.copy(alpha = 0.25f)
                            }
                            Box(
                                Modifier.matchParentSizeCompat().clip(RoundedCornerShape(8.dp)).background(bg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$dayNum", fontSize = 12.sp,
                                    fontWeight = if (ep == today) FontWeight.Black else FontWeight.Normal,
                                    color = if (ck != null && ck.type != CheckType.FREEZE) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
        Text("$done dias concluídos neste mês", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun Modifier.matchParentSizeCompat(): Modifier = this.fillMaxWidth().aspectRatio(1f)
