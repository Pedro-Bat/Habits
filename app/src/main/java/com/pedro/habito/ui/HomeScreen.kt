package com.pedro.habito.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Habit
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.Levels
import com.pedro.habito.domain.Messages
import com.pedro.habito.domain.isScheduled
import com.pedro.habito.domain.StatsCalculator
import com.pedro.habito.widget.WidgetPin
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    vm: MainViewModel,
    habits: List<HabitUi>,
    profile: Profile,
    frozen: List<Habit>,
    onOpen: (Long) -> Unit,
    onAdd: (Template?) -> Unit,
    contentPadding: PaddingValues,
    widgetHintHidden: Boolean = true,
) {
    val context = LocalContext.current
    val today = Days.today()
    val todayList = habits.filter { it.stats.scheduledToday }
    val other = habits.filter { !it.stats.scheduledToday }
    val done = todayList.count { it.stats.doneToday }
    val missed = todayList.filter { it.stats.missedLast }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Header(profile, done, todayList.size) }

        if (!widgetHintHidden && habits.isNotEmpty()) item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Flame.copy(alpha = 0.12f)).padding(14.dp),
            ) {
                Text("📌 Coloque os widgets na tela inicial", fontWeight = FontWeight.Bold, color = Flame)
                Text("Ver os hábitos toda vez que desbloqueia o celular é um gatilho constante, e marcar com um toque tira o atrito.",
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { WidgetPin.request(context, today = true) }) { Text("Hoje") }
                    OutlinedButton(onClick = { WidgetPin.request(context, today = false) }) { Text("Sequência") }
                    TextButton(onClick = { vm.hideWidgetHint() }) { Text("Depois") }
                }
            }
        }

        if (profile.why.isNotBlank()) item {
            Banner("💭 Seu porquê", profile.why, MaterialTheme.colorScheme.secondary)
        }
        Messages.freshStart()?.let { msg -> item { Banner("Novo começo", msg, Success) } }
        if (frozen.isNotEmpty()) item {
            Banner("🧊 Sequência protegida", "Um congelamento salvou: " + frozen.joinToString { it.emoji + " " + it.name } +
                ". Hoje não deixe passar!", Ice)
        }
        if (missed.isNotEmpty()) item {
            Banner("Nunca falhe duas vezes", Messages.neverMissTwice() + "\n" +
                missed.joinToString("  ") { it.habit.emoji + " " + it.habit.name }, Color(0xFFE5484D))
        }

        if (habits.isEmpty()) item { EmptyState(onAdd) }

        if (todayList.isNotEmpty()) item {
            Text("Hoje", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(todayList, key = { it.habit.id }) { ui ->
            HabitCard(ui, vm, onOpen)
        }
        if (todayList.isNotEmpty() && done == todayList.size) item {
            Banner("✨ Dia perfeito!", "Todos os hábitos de hoje concluídos. Você é exatamente quem disse que seria.", Success)
        }
        if (other.isNotEmpty()) {
            item {
                Text("Não programados hoje (vale bônus)", style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(other, key = { it.habit.id }) { ui -> HabitCard(ui, vm, onOpen) }
        }
    }
}

@Composable
private fun Header(profile: Profile, done: Int, total: Int) {
    val level = Levels.levelOf(profile.xp)
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("pt", "BR")))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(date.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${Messages.greeting(LocalTime.now().hour)}, Pedro", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            ProgressLine(
                "Nível $level · ${Levels.title(level)}", Levels.progress(profile.xp), Flame,
                "${profile.xp - Levels.xpFor(level)}/${Levels.xpFor(level + 1) - Levels.xpFor(level)} XP",
            )
        }
        Spacer(Modifier.width(16.dp))
        val prog by animateFloatAsState(if (total == 0) 0f else done.toFloat() / total, label = "ring")
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { prog }, modifier = Modifier.size(72.dp), strokeWidth = 8.dp,
                color = if (total > 0 && done == total) Success else Flame,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text("$done/$total", fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
    }
}

@Composable
fun Banner(title: String, body: String, color: Color) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(14.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold, color = color)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitCard(ui: HabitUi, vm: MainViewModel, onOpen: (Long) -> Unit) {
    val h = ui.habit
    val s = ui.stats
    val color = Color(h.color)
    val haptic = LocalHapticFeedback.current
    var menu by remember { mutableStateOf(false) }
    val yesterday = Days.today() - 1
    val yc = ui.checkins[yesterday]
    // Só é possível marcar atrasado o dia anterior (substitui um congelamento automático, se houver)
    val yComplete = yc != null && yc.type != CheckType.FREEZE && StatsCalculator.isComplete(yc, h.targetPerDay)
    val canMarkYesterday = !yComplete
    val yesterdayCheck = yc?.takeIf { yComplete }
    val showLateButton = canMarkYesterday && h.isScheduled(yesterday) && yesterday >= h.createdDay
    val bg by animateColorAsState(
        if (s.doneToday) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface, label = "bg",
    )
    val scale by animateFloatAsState(if (s.doneToday) 1.08f else 1f, label = "scale")

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpen(h.id) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(h.emoji, fontSize = 30.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(h.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = when {
                        s.todayType == CheckType.MINI -> "Versão mínima feita. Conta!"
                        s.target > 1 && !s.doneToday -> "${s.todayCount}/${s.target} hoje · faltam ${s.target - s.todayCount}"
                        s.doneToday -> Messages.identityVote(h)
                        h.cue.isNotBlank() -> Messages.intention(h)
                        h.miniVersion.isNotBlank() -> "Mínimo: ${h.miniVersion}"
                        else -> "Força ${(s.strength * 100).toInt()}%"
                    }
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔥 ${s.currentStreak}", fontWeight = FontWeight.Bold, color = if (s.currentStreak > 0) Flame else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Spacer(Modifier.width(10.dp))
                        if (h.freezes > 0) Text("🧊 ${h.freezes}", fontSize = 13.sp, color = Ice)
                        Spacer(Modifier.width(10.dp))
                        Text("💪 ${(s.strength * 100).toInt()}%", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text("🧠 ${s.automaticityDays}/66", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Box {
                    if (s.target > 1 && !s.doneToday) {
                        CircularProgressIndicator(
                            progress = { s.todayCount.toFloat() / s.target }, modifier = Modifier.size(54.dp),
                            strokeWidth = 5.dp, color = color, trackColor = color.copy(alpha = 0.2f),
                        )
                    }
                    Box(
                        Modifier.size(54.dp).scale(scale).clip(CircleShape)
                            .background(if (s.doneToday) color else Color.Transparent)
                            .border(if (s.target > 1 && !s.doneToday) 0.dp else 3.dp, color, CircleShape)
                            .semantics { contentDescription = if (s.doneToday) "Feito: ${h.name}" else "Marcar ${h.name}" }
                            .combinedClickable(
                                onClick = {
                                    if (!s.doneToday) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        vm.checkIn(h.id, mini = false)
                                    } else menu = true
                                },
                                onLongClick = { menu = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (s.doneToday) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        else if (s.target > 1) Text("+1", fontSize = 18.sp, color = color, fontWeight = FontWeight.Black)
                        else Icon(Icons.Filled.Check, null, tint = color.copy(alpha = 0.55f), modifier = Modifier.size(30.dp))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (s.target > 1 && s.todayCount > 0) {
                            DropdownMenuItem(text = { Text("➕ Mais um (${s.todayCount}/${s.target})") }, onClick = { menu = false; vm.checkIn(h.id, false) })
                            DropdownMenuItem(text = { Text("➖ Desfazer 1") }, onClick = { menu = false; vm.undo(h.id) })
                        }
                        if (!s.doneToday) {
                            if (s.target <= 1) DropdownMenuItem(text = { Text("✅ Feito") }, onClick = { menu = false; vm.checkIn(h.id, false) })
                            DropdownMenuItem(
                                text = { Text("⏱️ Versão 2 min" + if (h.miniVersion.isNotBlank()) ": ${h.miniVersion}" else "") },
                                onClick = { menu = false; haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.checkIn(h.id, true) },
                            )
                        } else if (s.target <= 1) {
                            DropdownMenuItem(text = { Text("↩️ Desfazer check-in") }, onClick = { menu = false; vm.undo(h.id) })
                        }
                        if (canMarkYesterday) {
                            DropdownMenuItem(text = { Text("🕐 Marcar ontem (esqueci)") }, onClick = { menu = false; vm.checkIn(h.id, false, yesterday) })
                            if (h.miniVersion.isNotBlank()) DropdownMenuItem(
                                text = { Text("🕐 Ontem fiz a versão 2 min") },
                                onClick = { menu = false; vm.checkIn(h.id, true, yesterday) },
                            )
                        } else if (yesterdayCheck != null) {
                            DropdownMenuItem(text = { Text("↩️ Desfazer ontem") }, onClick = { menu = false; vm.undo(h.id, yesterday) })
                        }
                        DropdownMenuItem(text = { Text("📊 Detalhes") }, onClick = { menu = false; onOpen(h.id) })
                    }
                }
            }
            if (showLateButton) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            yc?.type == CheckType.FREEZE -> "🧊 Ontem foi congelado."
                            yc != null -> "Ontem ficou em ${yc.count}/${h.targetPerDay}."
                            else -> "Ontem ficou sem marcar."
                        },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.checkIn(h.id, false, yesterday)
                    }) { Text("Fiz ontem ✓") }
                }
            }
            if (s.doneToday && s.todayType != CheckType.FREEZE && (ui.checkins[Days.today()]?.mood ?: 0) == 0) {
                Spacer(Modifier.height(10.dp))
                MoodRow { mood -> vm.saveNote(h.id, mood, "") }
            }
        }
    }
}

private val moods = listOf("😫", "😕", "😐", "🙂", "🤩")

@Composable
fun MoodRow(onPick: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Como foi?", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        moods.forEachIndexed { i, m ->
            Text(m, fontSize = 22.sp, modifier = Modifier.clip(CircleShape).clickable { onPick(i + 1) }.padding(4.dp))
        }
    }
}

fun moodEmoji(m: Int): String = moods.getOrNull(m - 1) ?: ""

@Composable
private fun EmptyState(onAdd: (Template?) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🌱", fontSize = 56.sp)
        Text("Comece ridiculamente pequeno", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Hábitos que duram começam tão fáceis que é impossível dizer não (BJ Fogg). Escolha um modelo ou crie o seu.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Templates.all.forEach { t ->
            OutlinedButton(onClick = { onAdd(t) }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text("${t.emoji} ${t.name}")
            }
        }
        OutlinedButton(onClick = { onAdd(null) }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
            Text("➕ Criar do zero")
        }
    }
}
