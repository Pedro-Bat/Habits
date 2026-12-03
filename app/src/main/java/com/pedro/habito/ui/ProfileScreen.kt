package com.pedro.habito.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Checkin
import com.pedro.habito.domain.Achievement
import com.pedro.habito.domain.Levels
import com.pedro.habito.notify.Scheduler
import com.pedro.habito.widget.WidgetPin
import com.pedro.habito.share.ShareCards
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    vm: MainViewModel,
    profile: Profile,
    habits: List<HabitUi>,
    checkins: List<Checkin>,
    achievements: Map<Achievement, Long>,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val level = Levels.levelOf(profile.xp)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Flame.copy(alpha = 0.15f)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Nível $level", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Flame)
            Text(Levels.title(level), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            ProgressLine("XP total: ${profile.xp}", Levels.progress(profile.xp), Flame, "próximo: ${Levels.xpFor(level + 1)}")
        }

        OutlinedButton(
            onClick = {
                val bmp = ShareCards.overallCard(profile.xp, habits.map { it.habit to it.stats }, checkins)
                val cur = habits.maxOfOrNull { it.stats.currentStreak } ?: 0
                ShareCards.share(context, bmp, "Nível $level no meu tracker de hábitos, 🔥 $cur dias seguidos!")
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("📤 Compartilhar meu progresso") }

        val real = checkins.filter { it.type != CheckType.FREEZE }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("${real.size}", "check-ins", Modifier.weight(1f))
            StatBox("${habits.maxOfOrNull { it.stats.bestStreak } ?: 0}", "maior sequência", Modifier.weight(1f), Flame)
            StatBox("${profile.chests}", "baús abertos", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("${achievements.size}/${Achievement.entries.size}", "conquistas", Modifier.weight(1f))
            StatBox("${real.count { it.type == CheckType.MINI }}", "dias salvos pelo mínimo", Modifier.weight(1f))
            StatBox("${checkins.count { it.type == CheckType.FREEZE }}", "congelamentos usados", Modifier.weight(1f), Ice)
        }

        OverallCharts(habits, checkins)

        Text("💭 Seu porquê", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Escreva por que esses hábitos importam. Aparece no topo da tela inicial para lembrar você nos dias difíceis.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        var why by remember(profile.why) { mutableStateOf(profile.why) }
        OutlinedTextField(why, { why = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Quero ter energia para…") })
        OutlinedButton(onClick = { vm.setWhy(why.trim()) }) { Text("Salvar") }

        Text("Conquistas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Achievement.entries.forEach { a ->
                val unlocked = a in achievements
                Column(
                    Modifier.width(100.dp).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp)
                        .alpha(if (unlocked) 1f else 0.35f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(if (unlocked) a.emoji else "🔒", fontSize = 28.sp)
                    Text(a.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(a.desc, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Text("Widgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { WidgetPin.request(context, today = true) }) { Text("➕ Widget Hoje") }
            OutlinedButton(onClick = { WidgetPin.requestWeek(context) }) { Text("➕ Widget Semana") }
        }
        OutlinedButton(onClick = { WidgetPin.request(context, today = false) }) { Text("➕ Widget sequência geral") }
        Text("Para um widget de um hábito só, abra o hábito e toque em \"Widget deste hábito\". Segurando o widget na tela inicial também dá para trocar o hábito.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text("Notificações", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        var morning by remember { mutableStateOf(vm.repo.prefs.morningEnabled) }
        var evening by remember { mutableStateOf(vm.repo.prefs.eveningEnabled) }
        ToggleRow("Resumo da manhã (${vm.repo.prefs.morningHour}h): novo começo e nunca falhe duas vezes", morning) {
            morning = it; vm.repo.prefs.morningEnabled = it; Scheduler.scheduleDaily(context)
        }
        ToggleRow("Alerta de sequência em risco (${vm.repo.prefs.eveningHour}h)", evening) {
            evening = it; vm.repo.prefs.eveningEnabled = it; Scheduler.scheduleDaily(context)
        }

        Text("Por que funciona", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Science.tips.forEach { (t, b) ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp)) {
                Text(t, fontWeight = FontWeight.Bold)
                Text(b, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(80.dp))
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onChange)
    }
}

object Science {
    val tips = listOf(
        "🧠 66 dias, não 21" to "Lally et al. (2010) mostraram que leva em média 66 dias para um hábito ficar automático. Falhar um dia isolado não atrapalha.",
        "🔁 Nunca falhe duas vezes" to "Um deslize é normal. O perigo é o segundo, que começa um novo padrão. Por isso o app avisa quando você falhou ontem.",
        "🎯 Quando-então" to "Intenções de implementação (Gollwitzer & Sheeran) aumentam bastante a chance de agir: \"Depois de X, eu vou Y em Z\".",
        "🪪 Identidade" to "Cada check-in é um voto para quem você quer ser. Foque em virar o tipo de pessoa, não só em bater a meta.",
        "⏱️ Regra dos 2 minutos" to "Fogg: comportamento = motivação × habilidade × gatilho. Facilitar ao máximo garante a ação mesmo com pouca motivação.",
        "🧊 Aversão à perda" to "Perder dói ~2x mais que ganhar (Kahneman & Tversky). A sequência usa isso a seu favor; os congelamentos evitam que uma falha te faça desistir.",
        "🎁 Recompensa variável" to "Recompensas imprevisíveis liberam mais dopamina que as previsíveis. Por isso os baús aparecem às vezes e com tamanhos diferentes.",
        "🌅 Efeito novo começo" to "Segundas, início de mês e de ano aumentam a motivação para recomeçar (Dai, Milkman & Riis, 2014).",
        "🍫 Agrupamento de tentações" to "Junte algo que você precisa fazer com algo que gosta (Milkman, 2014).",
    )
}


@Composable
private fun OverallCharts(habits: List<HabitUi>, checkins: List<Checkin>) {
    if (habits.isEmpty()) return
    val today = com.pedro.habito.domain.Days.today()
    val targets = habits.associate { it.habit.id to it.habit.targetPerDay }
    val done = checkins.filter { it.type != CheckType.FREEZE && com.pedro.habito.domain.StatsCalculator.isComplete(it, targets[it.habitId] ?: 1) }
    val byDay = done.groupBy { it.day }

    Text("Gráficos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

    val days = (29 downTo 0).map { today - it }
    ChartCard("Hábitos concluídos por dia", "Últimos 30 dias") {
        BarChart(
            days.map { (byDay[it]?.size ?: 0).toFloat() },
            days.mapIndexed { i, d -> if (i % 5 == 4 || i == 29) com.pedro.habito.domain.Days.date(d).dayOfMonth.toString() else "" },
            Flame, highlightLast = true, valueLabel = { "" }, height = 120,
        )
    }

    ChartCard("Taxa de conclusão por hábito", "Últimos 30 dias") {
        HBars(habits.sortedByDescending { it.stats.rate30 }.map {
            Triple("${it.habit.emoji} ${it.habit.name}", it.stats.rate30.toFloat(), androidx.compose.ui.graphics.Color(it.habit.color))
        })
    }

    val rates = (0..6).map { dow ->
        var sched = 0; var ok = 0
        for (back in 1..84) {
            val d = today - back
            if (com.pedro.habito.domain.Days.dow(d) != dow) continue
            habits.forEach { hu ->
                val h = hu.habit
                if (d >= h.createdDay && (h.daysMask and (1 shl dow)) != 0) {
                    sched++
                    if (byDay[d]?.any { it.habitId == h.id } == true) ok++
                }
            }
        }
        if (sched == 0) 0f else ok.toFloat() / sched
    }
    ChartCard("Seus dias da semana", "Taxa de conclusão nas últimas 12 semanas") {
        BarChart(rates, weekdayShort, Success, max = 1f, valueLabel = { "${(it * 100).toInt()}%" })
    }

    val moods = checkins.filter { it.mood in 1..5 }
    if (moods.isNotEmpty()) {
        ChartCard("Como você se sentiu", "${moods.size} registros de humor") {
            BarChart(
                (1..5).map { m -> moods.count { it.mood == m }.toFloat() },
                listOf("😫", "😕", "😐", "🙂", "🤩"), Ice, valueLabel = { it.toInt().toString() }, height = 100,
            )
        }
    }
}
