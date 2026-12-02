package com.pedro.habito.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pedro.habito.data.CheckResult
import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Checkin
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.Rarity
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(val angle: Float, val speed: Float, val color: Color, val size: Float, val spin: Float)

/** Confete: gratificação imediata no momento da ação. */
@Composable
fun Confetti(key: Any, intensity: Int = 80, modifier: Modifier = Modifier.fillMaxSize()) {
    val particles = remember(key) {
        val colors = listOf(Flame, FlameLight, Gold, Success, Ice, Color(0xFFD6409F))
        List(intensity) {
            Particle(
                angle = Random.nextFloat() * 360f,
                speed = 0.4f + Random.nextFloat() * 0.9f,
                color = colors.random(),
                size = 8f + Random.nextFloat() * 14f,
                spin = Random.nextFloat() * 720f - 360f,
            )
        }
    }
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.snapTo(0f); t.animateTo(1f, tween(1600, easing = LinearEasing)) }
    if (t.value >= 1f) return
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height * 0.4f)
        val p = t.value
        particles.forEach { pt ->
            val rad = Math.toRadians(pt.angle.toDouble())
            val dist = pt.speed * size.minDimension * 0.7f * p
            val x = c.x + (cos(rad) * dist).toFloat()
            val y = c.y + (sin(rad) * dist).toFloat() + 900f * p * p
            rotate(pt.spin * p, Offset(x, y)) {
                drawRect(pt.color.copy(alpha = 1f - p), Offset(x, y), Size(pt.size, pt.size * 0.5f))
            }
        }
    }
}

@Composable
fun RewardDialog(r: CheckResult, onDismiss: () -> Unit) {
    val pop = remember(r) { Animatable(0.6f) }
    LaunchedEffect(r) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Continuar") } },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(r.habit.emoji, fontSize = 52.sp, modifier = Modifier.scale(pop.value))
                Text(r.praise, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("+${r.xp} XP", color = Flame, fontWeight = FontWeight.Black, fontSize = 30.sp)
                Text("🔥 ${r.streak} ${if (r.streak == 1) "dia" else "dias"} seguidos", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                r.chest?.let {
                    val color = when (it.rarity) {
                        Rarity.COMMON -> MaterialTheme.colorScheme.onSurfaceVariant
                        Rarity.RARE -> Ice
                        Rarity.EPIC -> Color(0xFFB57BFF)
                        Rarity.LEGENDARY -> Gold
                    }
                    Text("${it.rarity.emoji} Baú ${it.rarity.label}!", color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("+${it.xp} XP bônus" + if (it.freeze) " e um congelamento 🧊" else "", textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                }
                if (r.earnedFreeze && r.chest?.freeze != true) Text("🧊 Ganhou um congelamento de sequência!", color = Ice)
                r.milestone?.let {
                    Text("🏁 " + com.pedro.habito.domain.Messages.milestoneText(it), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                }
                r.levelUp?.let {
                    Text("⬆️ Subiu para o nível $it!", color = Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                r.newAchievements.forEach {
                    Text("${it.emoji} Conquista: ${it.title}", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                Text(r.identity, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

/** Mapa de calor estilo GitHub para um hábito. */
@Composable
fun Heatmap(checkins: Map<Long, Checkin>, color: Color, weeks: Int = 17, modifier: Modifier = Modifier, target: Int = 1) {
    val today = Days.today()
    val start = today - Days.dow(today) - (weeks - 1) * 7
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        val gap = 3.dp.toPx()
        val cell = minOf((size.width - gap * (weeks - 1)) / weeks, (size.height - gap * 6) / 7)
        for (w in 0 until weeks) for (d in 0 until 7) {
            val day = start + w * 7 + d
            if (day > today) continue
            val c = checkins[day]
            val col = when (c?.type) {
                CheckType.FULL -> if ((c?.count ?: 1) >= target) color else color.copy(alpha = 0.25f)
                CheckType.MINI -> color.copy(alpha = 0.55f)
                CheckType.FREEZE -> Ice.copy(alpha = 0.7f)
                else -> empty
            }
            drawRoundRect(col, Offset(w * (cell + gap), d * (cell + gap)), Size(cell, cell), CornerRadius(cell * 0.25f))
        }
    }
}

@Composable
fun StatBox(value: String, label: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontWeight = FontWeight.Black, fontSize = 22.sp, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun ProgressLine(label: String, progress: Float, color: Color, trailing: String) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

@Composable
fun Dot(color: Color, size: Int = 10) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(50)).background(color))
}
