package com.pedro.habito.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pedro.habito.data.Habit
import com.pedro.habito.data.toTimesString
import androidx.compose.ui.text.style.TextAlign
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.Messages

private val emojis = listOf(
    "✅", "📚", "💪", "🧘", "💧", "🏃", "🚶", "🎯", "📝", "🛏️", "🥗", "🍎", "🚭", "📵", "💤", "🎸",
    "🎨", "💻", "🧠", "🙏", "🌅", "🧹", "💰", "🗣️", "🦷", "☀️", "🌿", "❤️",
)
private val dayLabels = listOf("S", "T", "Q", "Q", "S", "S", "D")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditHabitScreen(vm: MainViewModel, habitId: Long, template: Template?, onDone: () -> Unit) {
    var loaded by remember { mutableStateOf<Habit?>(null) }
    var name by rememberSaveable { mutableStateOf(template?.name ?: "") }
    var emoji by rememberSaveable { mutableStateOf(template?.emoji ?: "✅") }
    var identity by rememberSaveable { mutableStateOf(template?.identity ?: "") }
    var cue by rememberSaveable { mutableStateOf(template?.cue ?: "") }
    var location by rememberSaveable { mutableStateOf(template?.location ?: "") }
    var mini by rememberSaveable { mutableStateOf(template?.mini ?: "") }
    var reward by rememberSaveable { mutableStateOf(template?.reward ?: "") }
    var days by rememberSaveable { mutableIntStateOf(0b1111111) }
    var reminder by rememberSaveable { mutableStateOf(true) }
    var hour by rememberSaveable { mutableIntStateOf(template?.hour ?: 8) }
    var minute by rememberSaveable { mutableIntStateOf(0) }
    var color by rememberSaveable { mutableLongStateOf(template?.color ?: HabitColors.first()) }
    var showTime by remember { mutableStateOf(false) }
    var target by rememberSaveable { mutableIntStateOf(template?.target ?: 1) }
    var timesStr by rememberSaveable { mutableStateOf(template?.times ?: "") }
    var everyStart by rememberSaveable { mutableIntStateOf(8) }
    var everyEnd by rememberSaveable { mutableIntStateOf(22) }
    var everyHours by rememberSaveable { mutableIntStateOf(2) }
    fun currentTimes(): List<Pair<Int, Int>> =
        Habit(name = "", createdDay = 0, reminderTimes = timesStr, reminderHour = hour, reminderMinute = minute).times()

    LaunchedEffect(habitId) {
        if (habitId > 0) {
            val h = vm.habits.value.firstOrNull { it.habit.id == habitId }?.habit ?: return@LaunchedEffect
            loaded = h
            name = h.name; emoji = h.emoji; identity = h.identity; cue = h.cue; location = h.location
            mini = h.miniVersion; reward = h.reward; days = h.daysMask; reminder = h.reminderEnabled
            hour = h.reminderHour; minute = h.reminderMinute; color = h.color
            target = h.targetPerDay; timesStr = h.times().toTimesString()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (habitId > 0) "Editar hábito" else "Novo hábito") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Section("1. O quê?", "Seja específico e comece pequeno.")
            OutlinedTextField(name, { name = it }, label = { Text("Hábito") }, placeholder = { Text("Ex.: Ler 10 páginas") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                emojis.forEach { e ->
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(if (e == emoji) Color(color).copy(alpha = 0.3f) else Color.Transparent)
                            .clickable { emoji = e },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 20.sp) }
                }
            }

            Section("2. Quem você quer ser?", "Hábitos baseados em identidade duram mais: cada repetição é um voto para quem você está se tornando (James Clear).")
            OutlinedTextField(identity, { identity = it }, label = { Text("Eu sou uma pessoa que…") },
                placeholder = { Text("lê todos os dias") }, modifier = Modifier.fillMaxWidth())

            Section("3. Quando e onde?", "Intenções de implementação dobram a chance de agir (Gollwitzer). Ancore num hábito que já existe.")
            OutlinedTextField(cue, { cue = it }, label = { Text("Gatilho") },
                placeholder = { Text("Depois de escovar os dentes") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(location, { location = it }, label = { Text("Onde") },
                placeholder = { Text("no quarto") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (name.isNotBlank()) {
                Banner("Seu plano", Messages.intention(Habit(name = name, cue = cue, location = location, createdDay = 0)) + ".", Color(color))
            }

            Section("4. Versão de 2 minutos", "Para dias ruins. Fazer o mínimo mantém a sequência e a identidade viva. Melhor que zero.")
            OutlinedTextField(mini, { mini = it }, label = { Text("Versão mínima") },
                placeholder = { Text("Ler 1 página") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Section("5. Recompensa", "Associe algo que você gosta (agrupamento de tentações, Milkman).")
            OutlinedTextField(reward, { reward = it }, label = { Text("Depois eu ganho…") },
                placeholder = { Text("um episódio da série") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Section("6. Frequência e lembrete", null)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dayLabels.forEachIndexed { i, l ->
                    val on = days and (1 shl i) != 0
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(if (on) Color(color) else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { val n = days xor (1 shl i); if (n != 0) days = n },
                        contentAlignment = Alignment.Center,
                    ) { Text(l, fontWeight = FontWeight.Bold, color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Vezes por dia", Modifier.weight(1f))
                Stepper(target, 1..30) { target = it }
            }
            if (target > 1) Text(
                "Cada toque soma +1 (ex.: copos de água). O dia só conta para a sequência quando bater $target.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(reminder, { reminder = it })
                Spacer(Modifier.width(12.dp))
                Text("Lembretes", fontWeight = FontWeight.SemiBold)
            }
            if (reminder) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    currentTimes().forEach { t ->
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(Color(color).copy(alpha = 0.18f))
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("%02d:%02d".format(t.first, t.second), fontWeight = FontWeight.Bold)
                            Text(" ✕", modifier = Modifier.clip(CircleShape).clickable {
                                val rest = currentTimes() - t
                                if (rest.isNotEmpty()) timesStr = rest.toTimesString()
                            }.padding(6.dp))
                        }
                    }
                    TextButton(onClick = { showTime = true }) { Text("+ Horário") }
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
                ) {
                    Text("Repetir automaticamente", fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("A cada", Modifier.width(64.dp)); Stepper(everyHours, 1..12) { everyHours = it }; Text(" h")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Das", Modifier.width(64.dp)); Stepper(everyStart, 0..23) { everyStart = it }; Text(" h")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Até", Modifier.width(64.dp)); Stepper(everyEnd, 0..23) { everyEnd = it }; Text(" h")
                    }
                    TextButton(onClick = {
                        val list = (everyStart..maxOf(everyStart, everyEnd) step everyHours).map { it to 0 }
                        timesStr = list.toTimesString()
                    }) { Text("Gerar horários") }
                }
            }

            Section("Cor", null)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitColors.forEach { c ->
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                            .border(if (c == color) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { color = c },
                    )
                }
            }

            Button(
                onClick = {
                    val base = loaded ?: Habit(name = "", createdDay = Days.today())
                    vm.save(
                        base.copy(
                            name = name.trim(), emoji = emoji, identity = identity.trim(), cue = cue.trim(),
                            location = location.trim(), miniVersion = mini.trim(), reward = reward.trim(),
                            daysMask = days, reminderEnabled = reminder,
                            reminderHour = currentTimes().first().first, reminderMinute = currentTimes().first().second,
                            reminderTimes = currentTimes().toTimesString(), targetPerDay = target,
                            color = color,
                        )
                    ) { onDone() }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text(if (habitId > 0) "Salvar" else "Começar agora 🚀", fontSize = 16.sp) }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showTime) {
        val state = rememberTimePickerState(initialHour = 12, initialMinute = 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    timesStr = (currentTimes() + (state.hour to state.minute)).distinct().sortedBy { it.first * 60 + it.second }.toTimesString()
                    showTime = false
                }) { Text("Adicionar") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancelar") } },
            text = { TimePicker(state) },
        )
    }
}

@Composable
fun Stepper(value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { if (value > range.first) onChange(value - 1) }) { Text("−", fontSize = 20.sp) }
        Text("$value", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        TextButton(onClick = { if (value < range.last) onChange(value + 1) }) { Text("+", fontSize = 20.sp) }
    }
}

@Composable
private fun Section(title: String, hint: String?) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
