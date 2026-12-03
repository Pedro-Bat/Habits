package com.pedro.habito.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pedro.habito.data.CheckType
import com.pedro.habito.share.ShareCards
import com.pedro.habito.widget.WidgetPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.HabitStats
import com.pedro.habito.domain.Messages
import com.pedro.habito.domain.StatsCalculator
import com.pedro.habito.domain.isScheduled
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(vm: MainViewModel, ui: HabitUi?, onBack: () -> Unit, onEdit: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ui?.habit?.name ?: "") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    IconButton(onClick = {
                        ui?.let {
                            val bmp = ShareCards.habitCard(it.habit, it.stats, it.checkins)
                            ShareCards.share(context, bmp, "${it.habit.emoji} ${it.stats.currentStreak} dias seguidos de ${it.habit.name} 🔥")
                        }
                    }) { Icon(Icons.Filled.Share, "Compartilhar") }
                    IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Editar") }
                    IconButton(onClick = { ui?.let { vm.archive(it.habit) }; onBack() }) { Icon(Icons.Filled.Archive, "Arquivar") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Excluir") }
                },
            )
        },
    ) { pad ->
        if (ui == null) return@Scaffold
        val h = ui.habit
        val s = ui.stats
        val color = Color(h.color)
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(h.emoji, fontSize = 48.sp)
                Spacer(Modifier.width(12.dp))
                Column {
                    if (h.identity.isNotBlank()) Text("Eu sou uma pessoa que ${h.identity}", fontWeight = FontWeight.Bold)
                    Text(Messages.intention(h) + ".", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (h.miniVersion.isNotBlank()) Text("Mínimo: ${h.miniVersion}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (h.reward.isNotBlank()) Text("Recompensa: ${h.reward}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Marcar hoje direto pela tela de detalhes
            if (!s.doneToday) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.checkIn(h.id, false) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = color),
                    ) { Text(if (s.target > 1) "➕ +1 hoje (${s.todayCount}/${s.target})" else "✅ Marcar hoje", fontSize = 16.sp) }
                    if (h.miniVersion.isNotBlank()) OutlinedButton(
                        onClick = { vm.checkIn(h.id, true) }, modifier = Modifier.height(52.dp),
                    ) { Text("⏱️ 2 min") }
                }
                if (s.target > 1 && s.todayCount > 0) TextButton(onClick = { vm.undo(h.id) }) { Text("➖ Desfazer 1") }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("✅ Feito hoje" + if (s.target > 1) " (${s.todayCount}/${s.target})" else "", Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, color = color)
                    if (s.target > 1) TextButton(onClick = { vm.checkIn(h.id, false) }) { Text("➕ Mais um") }
                    TextButton(onClick = { vm.undo(h.id) }) { Text("Desfazer") }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("🔥 ${s.currentStreak}", "sequência", Modifier.weight(1f), Flame)
                StatBox("🏆 ${s.bestStreak}", "recorde", Modifier.weight(1f))
                StatBox("🧊 ${h.freezes}", "congelamentos", Modifier.weight(1f), Ice)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("${s.totalDone}", "repetições", Modifier.weight(1f))
                StatBox("${(s.rate30 * 100).toInt()}%", "últimos 30 dias", Modifier.weight(1f))
                StatBox("${(s.strength * 100).toInt()}%", "força", Modifier.weight(1f), color)
            }

            ProgressLine(
                "🧠 Rumo ao automático", s.automaticity.toFloat(), color,
                "${s.automaticityDays}/${HabitStats.AUTOMATICITY_TARGET} dias",
            )
            Text(
                "Em média um comportamento leva 66 dias para ficar automático (Lally et al., 2010), variando de 18 a 254. " +
                    "Perder um dia isolado não atrapalha esse processo, então não desanime com uma falha.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ProgressLine(
                "💪 Força do hábito", s.strength.toFloat(), color, "${(s.strength * 100).toInt()}%",
            )
            Text(
                "A força sobe com cada repetição e cai devagar quando você falha, em vez de zerar como a sequência.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { WidgetPin.request(context, today = false, habitId = h.id) }) { Text("📌 Widget deste hábito") }
                OutlinedButton(onClick = {
                    ShareCards.share(context, ShareCards.habitCard(h, s, ui.checkins), "${h.emoji} ${s.currentStreak} dias seguidos de ${h.name} 🔥")
                }) { Text("📤 Compartilhar") }
            }

            Text("Histórico", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Heatmap(ui.checkins, color, target = h.targetPerDay)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Dot(color); Text(" feito  ", style = MaterialTheme.typography.labelSmall)
                Dot(color.copy(alpha = 0.55f)); Text(" mínimo  ", style = MaterialTheme.typography.labelSmall)
                Dot(Ice.copy(alpha = 0.7f)); Text(" congelado", style = MaterialTheme.typography.labelSmall)
            }

            HabitCharts(ui)

            val yesterday = Days.today() - 1
            val yc = ui.checkins[yesterday]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Ontem: " + when {
                        yc == null -> "não marcado"
                        yc.type == CheckType.MINI -> "versão mínima ☑️"
                        yc.type == CheckType.FREEZE -> "congelado 🧊"
                        StatsCalculator.isComplete(yc, h.targetPerDay) -> "feito ✅"
                        else -> "${yc.count}/${h.targetPerDay}"
                    },
                    modifier = Modifier.weight(1f),
                )
                if (yc == null || yc.type == CheckType.FREEZE || !StatsCalculator.isComplete(yc, h.targetPerDay)) {
                    OutlinedButton(onClick = { vm.checkIn(h.id, false, yesterday) }) { Text("Fiz ontem") }
                    if (h.miniVersion.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        OutlinedButton(onClick = { vm.checkIn(h.id, true, yesterday) }) { Text("Mínimo") }
                    }
                } else {
                    TextButton(onClick = { vm.undo(h.id, yesterday) }) { Text("Desfazer") }
                }
            }
            Text("Esqueceu de marcar? Dá para registrar só até o dia anterior.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            val todayCheck = ui.checkins[Days.today()]
            if (todayCheck != null && todayCheck.type != CheckType.FREEZE) {
                var note by remember(todayCheck.note) { mutableStateOf(todayCheck.note) }
                Text("Reflexão de hoje", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                MoodRow { vm.saveNote(h.id, it, note) }
                OutlinedTextField(
                    note, { note = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("O que ajudou? O que atrapalhou?") },
                )
                OutlinedButton(onClick = { vm.saveNote(h.id, todayCheck.mood, note) }) { Text("Salvar nota") }
            }

            val notes = ui.checkins.values.filter { it.note.isNotBlank() || it.mood > 0 }.sortedByDescending { it.day }.take(30)
            if (notes.isNotEmpty()) {
                Text("Notas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val fmt = DateTimeFormatter.ofPattern("d MMM", Locale("pt", "BR"))
                notes.forEach { c ->
                    Text("${Days.date(c.day).format(fmt)}  ${moodEmoji(c.mood)}  ${c.note}")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete && ui != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir ${ui.habit.name}?") },
            text = { Text("Todo o histórico será apagado. Se quiser só pausar, use arquivar.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(ui.habit); onBack() }) { Text("Excluir") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}


@Composable
private fun HabitCharts(ui: HabitUi) {
    val h = ui.habit
    val color = Color(h.color)
    val today = Days.today()
    val target = h.targetPerDay
    val raw = ui.checkins
    fun complete(d: Long) = raw[d]?.let { it.type != CheckType.FREEZE && StatsCalculator.isComplete(it, target) } == true

    Text("Gráficos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

    ChartCard("Calendário") { MonthCalendar(raw, color, target) }

    if (target > 1) {
        val days = (13 downTo 0).map { today - it }
        ChartCard("Quantidade por dia", "Linha tracejada = meta de $target") {
            BarChart(
                days.map { d -> raw[d]?.let { if (it.type == CheckType.FULL) it.count.toFloat() else if (it.type == CheckType.MINI) target.toFloat() else 0f } ?: 0f },
                days.map { weekdayShort[Days.dow(it)] }, color, target = target.toFloat(), highlightLast = true,
                valueLabel = { it.toInt().toString() },
            )
        }
    }

    val weekStart = today - Days.dow(today)
    val weeks = (11 downTo 0).map { weekStart - it * 7 }
    ChartCard("Dias concluídos por semana", "Últimas 12 semanas") {
        BarChart(
            weeks.map { ws -> (0..6).count { complete(ws + it) }.toFloat() },
            weeks.map { Days.date(it).dayOfMonth.toString() }, color, max = 7f, highlightLast = true,
            valueLabel = { it.toInt().toString() },
        )
    }

    val start = minOf(h.createdDay, raw.keys.minOrNull() ?: h.createdDay)
    val rates = (0..6).map { dow ->
        var sched = 0; var done = 0
        var d = start
        while (d < today) {
            if (Days.dow(d) == dow && h.isScheduled(d)) { sched++; if (complete(d)) done++ }
            d++
        }
        if (sched == 0) 0f else done.toFloat() / sched
    }
    val weakest = rates.withIndex().filter { (h.daysMask and (1 shl it.index)) != 0 }.minByOrNull { it.value }
    ChartCard(
        "Taxa por dia da semana",
        weakest?.takeIf { it.value < 0.8f }?.let { "Seu dia mais difícil: ${listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")[it.index]}. Planeje a versão mínima para ele." },
    ) {
        BarChart(rates, weekdayShort, color, max = 1f, valueLabel = { "${(it * 100).toInt()}%" })
    }

    ChartCard("Força do hábito", "Últimos 90 dias") {
        LineChart(StatsCalculator.strengthSeries(h, raw, today, 90), color, "90 dias atrás", "hoje")
    }

    val hours = IntArray(8)
    raw.values.filter { it.type != CheckType.FREEZE }.forEach {
        val hr = java.time.Instant.ofEpochMilli(it.timestamp).atZone(java.time.ZoneId.systemDefault()).hour
        hours[hr / 3]++
    }
    if (hours.sum() > 0) {
        val best = hours.withIndex().maxByOrNull { it.value }!!.index * 3
        ChartCard("Horário em que você faz", "Você costuma fazer entre ${best}h e ${best + 3}h. Ancore o lembrete aí.") {
            BarChart(hours.map { it.toFloat() }, (0 until 8).map { "${it * 3}h" }, color, valueLabel = { it.toInt().toString() })
        }
    }
}
