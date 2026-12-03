package com.pedro.habito.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.pedro.habito.MainActivity
import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Checkin
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.map
import com.pedro.habito.data.Habit
import com.pedro.habito.data.Repository
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.HabitStats
import com.pedro.habito.domain.Levels
import com.pedro.habito.domain.isScheduled
import com.pedro.habito.domain.StatsCalculator
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.pedro.habito.notify.Notifier

object Widgets {
    suspend fun refresh(context: Context) {
        runCatching { TodayWidget().updateAll(context) }
        runCatching { StreakWidget().updateAll(context) }
        runCatching { WeekWidget().updateAll(context) }
    }
}

private val BG = ColorProvider(Color(0xFF161B22))
private val CARD = ColorProvider(Color(0xFF222A35))
private val TEXT = ColorProvider(Color(0xFFF0F3F6))
private val MUTED = ColorProvider(Color(0xFF8B96A5))
private val ACCENT = ColorProvider(Color(0xFFFF7A1A))
private val DONE = ColorProvider(Color(0xFF2EA043))

// ---------- Widget "Hoje": check-in com um toque ----------

class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = Repository.get(context)
        // Fluxos criados uma vez: o widget se redesenha sozinho quando os dados mudam
        val habitsFlow = repo.dao.observeActive()
        val checksFlow = repo.dao.observeCheckins()
        val xpFlow = repo.prefs.observeChanges().map { repo.prefs.xp }
        provideContent {
            val habits by habitsFlow.collectAsState(initial = null)
            val checks by checksFlow.collectAsState(initial = null)
            val xp by xpFlow.collectAsState(initial = repo.prefs.xp)
            val hs = habits
            val cs = checks
            if (hs == null || cs == null) Loading() else {
                val today = Days.today()
                val byHabit = cs.groupBy { it.habitId }
                val items = hs.filter { it.isScheduled(today) }.map { h ->
                    h to StatsCalculator.compute(h, byHabit[h.id].orEmpty().associateBy { it.day }, today)
                }
                TodayContent(items, xp)
            }
        }
    }
}

@Composable
private fun Loading() {
    Box(modifier = GlanceModifier.fillMaxSize().background(BG).cornerRadius(20.dp), contentAlignment = Alignment.Center) {
        Text("…", style = TextStyle(color = MUTED, fontSize = 18.sp))
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

val HabitKey = ActionParameters.Key<Long>("habitId")

class CheckAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[HabitKey] ?: return
        val r = Repository.get(context).checkIn(id, mini = false)
        if (r != null) Notifier.showReward(context, r)
    }
}

@Composable
private fun TodayContent(items: List<Pair<Habit, HabitStats>>, xp: Int) {
    val done = items.count { it.second.doneToday }
    Column(
        modifier = GlanceModifier.fillMaxSize().background(BG).cornerRadius(20.dp).padding(10.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Hoje", style = TextStyle(color = TEXT, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.width(8.dp))
            Text("$done/${items.size}", style = TextStyle(color = if (done == items.size && items.isNotEmpty()) DONE else ACCENT, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Text("Nv ${Levels.levelOf(xp)}", style = TextStyle(color = MUTED, fontSize = 12.sp))
        }
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = if (items.isEmpty()) 0f else done.toFloat() / items.size,
            modifier = GlanceModifier.fillMaxWidth().height(4.dp),
            color = if (done == items.size && items.isNotEmpty()) DONE else ACCENT,
            backgroundColor = CARD,
        )
        Spacer(GlanceModifier.height(6.dp))
        if (items.isEmpty()) {
            Text("Nenhum hábito hoje. Toque para criar.", style = TextStyle(color = MUTED, fontSize = 13.sp),
                modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()))
        } else {
            LazyColumn {
                items(items, itemId = { it.first.id }) { (h, s) ->
                    Column {
                        HabitRow(h, s)
                        Spacer(GlanceModifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitRow(h: Habit, s: HabitStats) {
    val isDone = s.doneToday
    val mod = GlanceModifier.fillMaxWidth().background(if (isDone) ColorProvider(Color(0xFF1C3326)) else CARD)
        .cornerRadius(12.dp).padding(horizontal = 10.dp, vertical = 7.dp)
    Row(
        modifier = if (isDone) mod else mod.clickable(actionRunCallback<CheckAction>(actionParametersOf(HabitKey to h.id))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(h.emoji, style = TextStyle(fontSize = 16.sp))
        Spacer(GlanceModifier.width(8.dp))
        Text(
            h.name, maxLines = 1,
            style = TextStyle(color = if (isDone) MUTED else TEXT, fontSize = 14.sp),
            modifier = GlanceModifier.defaultWeight(),
        )
        if (s.currentStreak > 0) {
            Text("🔥${s.currentStreak}", style = TextStyle(color = ACCENT, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.width(6.dp))
        }
        if (s.target > 1 && !isDone) {
            Text("${s.todayCount}/${s.target} ➕", style = TextStyle(color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Bold))
        } else {
            Text(
                when (s.todayType) { CheckType.FULL -> "✅"; CheckType.MINI -> "☑️"; else -> "⭕" },
                style = TextStyle(fontSize = 16.sp),
            )
        }
    }
}

// ---------- Widget "Sequência": chama, nível e mapa de calor ----------

class StreakWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = Repository.get(context)
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }.getOrDefault(-1)
        val habitsFlow = repo.dao.observeActive()
        val checksFlow = repo.dao.observeCheckins()
        val xpFlow = repo.prefs.observeChanges().map { repo.prefs.xp }
        val configFlow = WidgetConfig.observe(context, appWidgetId)
        provideContent {
            val habits by habitsFlow.collectAsState(initial = null)
            val checks by checksFlow.collectAsState(initial = null)
            val xp by xpFlow.collectAsState(initial = repo.prefs.xp)
            val habitId by configFlow.collectAsState(initial = WidgetConfig.habitFor(context, appWidgetId))
            val hs = habits
            val cs = checks
            if (hs == null || cs == null) Loading() else StreakBody(hs, cs, xp, habitId)
        }
    }
}

@Composable
private fun StreakBody(habits: List<Habit>, all: List<Checkin>, xp: Int, habitId: Long) {
    val today = Days.today()
    val weeks = 14
    // Começa na segunda-feira de (weeks-1) semanas atrás
    val startDay = today - Days.dow(today) - (weeks - 1) * 7
    val byHabit = all.groupBy { it.habitId }
    val single = habits.firstOrNull { it.id == habitId }
    if (single != null) {
        val raw = byHabit[single.id].orEmpty().associateBy { it.day }
        val stats = StatsCalculator.compute(single, raw, today)
        val cells = (0 until weeks * 7).map { i ->
            val d = startDay + i
            val c = raw[d]
            when {
                d > today -> -1f
                c == null -> 0f
                c.type == CheckType.FREEZE -> 2f
                c.type == CheckType.MINI -> 0.6f
                StatsCalculator.isComplete(c, single.targetPerDay) -> 1f
                else -> 0.3f
            }
        }
        SingleHabitContent(single, stats, cells, weeks)
        return
    }
    val stats = habits.map { h -> StatsCalculator.compute(h, byHabit[h.id].orEmpty().associateBy { it.day }, today) }
    val target = habits.associate { it.id to it.targetPerDay }
    val byDay = all.filter { it.type != CheckType.FREEZE && StatsCalculator.isComplete(it, target[it.habitId] ?: 1) }.groupBy { it.day }
    val ratios = (0 until weeks * 7).map { i ->
        val d = startDay + i
        if (d > today) -1f else {
            val sched = habits.count { it.isScheduled(d) && it.createdDay <= d }
            if (sched == 0) 0f else ((byDay[d]?.size ?: 0).toFloat() / sched).coerceAtMost(1f)
        }
    }
    StreakContent(
        stats.maxOfOrNull { it.currentStreak } ?: 0, stats.count { it.doneToday }, stats.count { it.scheduledToday },
        xp, ratios, weeks,
    )
}

class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}

private fun heat(r: Float): ColorProvider = ColorProvider(
    when {
        r < 0f -> Color(0x00000000)
        r == 0f -> Color(0xFF222A35)
        r < 0.34f -> Color(0xFF6B3A14)
        r < 0.67f -> Color(0xFFB4561A)
        r < 1f -> Color(0xFFE8701C)
        else -> Color(0xFFFF9A3C)
    }
)

@Composable
private fun StreakContent(best: Int, done: Int, sched: Int, xp: Int, ratios: List<Float>, weeks: Int) {
    val level = Levels.levelOf(xp)
    Column(
        modifier = GlanceModifier.fillMaxSize().background(BG).cornerRadius(20.dp).padding(10.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth()) {
            Text("🔥", style = TextStyle(fontSize = 26.sp))
            Spacer(GlanceModifier.width(4.dp))
            Column {
                Text("$best", style = TextStyle(color = ACCENT, fontSize = 22.sp, fontWeight = FontWeight.Bold))
                Text(if (best == 1) "dia seguido" else "dias seguidos", style = TextStyle(color = MUTED, fontSize = 11.sp))
            }
            Spacer(GlanceModifier.defaultWeight())
            Column(horizontalAlignment = Alignment.End) {
                Text("Nível $level", style = TextStyle(color = TEXT, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                Text("Hoje $done/$sched", style = TextStyle(color = if (sched in 1..done) DONE else MUTED, fontSize = 12.sp))
            }
        }
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = Levels.progress(xp),
            modifier = GlanceModifier.fillMaxWidth().height(4.dp),
            color = ACCENT, backgroundColor = CARD,
        )
        Spacer(GlanceModifier.height(6.dp))
        HeatGrid(weeks) { heat(ratios[it]) }
    }
}

/** Glance limita 10 filhos por Row/Column: dividimos as semanas em blocos de 7. */
@Composable
private fun HeatGrid(weeks: Int, colorAt: (Int) -> ColorProvider) {
    Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        for (chunk in (0 until weeks).chunked(7)) {
            Row {
                for (w in chunk) {
                    Column {
                        for (d in 0 until 7) {
                            Box(modifier = GlanceModifier.padding(1.dp)) {
                                Box(modifier = GlanceModifier.size(9.dp).background(colorAt(w * 7 + d)).cornerRadius(2.dp)) {}
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleHabitContent(h: Habit, s: HabitStats, cells: List<Float>, weeks: Int) {
    val color = Color(h.color)
    val colorP = ColorProvider(color)
    Column(
        modifier = GlanceModifier.fillMaxSize().background(BG).cornerRadius(20.dp).padding(10.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.fillMaxWidth()) {
            Text(h.emoji, style = TextStyle(fontSize = 24.sp))
            Spacer(GlanceModifier.width(6.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(h.name, maxLines = 1, style = TextStyle(color = TEXT, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                Text(
                    "🔥 ${s.currentStreak}  ·  🏆 ${s.bestStreak}" + if (h.freezes > 0) "  ·  🧊 ${h.freezes}" else "",
                    style = TextStyle(color = colorP, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                )
            }
            val pill = GlanceModifier.height(40.dp).cornerRadius(20.dp).padding(horizontal = 12.dp)
                .background(if (s.doneToday) ColorProvider(Color(0xFF2EA043)) else colorP)
            Box(
                modifier = if (s.doneToday) pill else pill.clickable(actionRunCallback<CheckAction>(actionParametersOf(HabitKey to h.id))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when {
                        s.doneToday -> "✓ Feito"
                        s.target > 1 -> "+1  ${s.todayCount}/${s.target}"
                        else -> "Marcar"
                    },
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                )
            }
        }
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = s.automaticity.toFloat(),
            modifier = GlanceModifier.fillMaxWidth().height(4.dp),
            color = colorP, backgroundColor = CARD,
        )
        Text("${s.automaticityDays}/66 dias rumo ao automático", style = TextStyle(color = MUTED, fontSize = 10.sp))
        Spacer(GlanceModifier.height(4.dp))
        HeatGrid(weeks) { i ->
            val v = cells[i]
            ColorProvider(
                when {
                    v < 0f -> Color(0x00000000)
                    v == 0f -> Color(0xFF222A35)
                    v > 1.5f -> Color(0xFF58A6FF)
                    v < 0.5f -> color.copy(alpha = 0.25f)
                    v < 1f -> color.copy(alpha = 0.5f)
                    else -> color
                }
            )
        }
    }
}

// ---------- Widget "Semana": cada hábito com os 7 dias da semana ----------

class WeekWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = Repository.get(context)
        val habitsFlow = repo.dao.observeActive()
        val checksFlow = repo.dao.observeCheckins()
        provideContent {
            val habits by habitsFlow.collectAsState(initial = null)
            val checks by checksFlow.collectAsState(initial = null)
            val hs = habits
            val cs = checks
            if (hs == null || cs == null) Loading() else WeekContent(hs, cs)
        }
    }
}

class WeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeekWidget()
}

private val DAY_LETTERS = listOf("S", "T", "Q", "Q", "S", "S", "D")

@Composable
private fun WeekContent(habits: List<Habit>, all: List<Checkin>) {
    val today = Days.today()
    val monday = today - Days.dow(today)
    val byHabit = all.groupBy { it.habitId }
    Column(modifier = GlanceModifier.fillMaxSize().background(BG).cornerRadius(20.dp).padding(10.dp)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Semana", modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = TEXT, fontSize = 15.sp, fontWeight = FontWeight.Bold))
            for (i in 0 until 7) {
                Box(modifier = GlanceModifier.width(22.dp), contentAlignment = Alignment.Center) {
                    Text(
                        DAY_LETTERS[i],
                        style = TextStyle(
                            color = if (monday + i == today) ACCENT else MUTED, fontSize = 11.sp,
                            fontWeight = if (monday + i == today) FontWeight.Bold else FontWeight.Normal,
                        ),
                    )
                }
            }
            Box(modifier = GlanceModifier.width(30.dp)) {}
        }
        Spacer(GlanceModifier.height(4.dp))
        if (habits.isEmpty()) {
            Text("Nenhum hábito ainda.", style = TextStyle(color = MUTED, fontSize = 13.sp))
        } else {
            LazyColumn {
                items(habits, itemId = { it.id }) { h ->
                    val raw = byHabit[h.id].orEmpty().associateBy { it.day }
                    Column {
                        WeekRow(h, raw, monday, today)
                        Spacer(GlanceModifier.height(3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekRow(h: Habit, raw: Map<Long, Checkin>, monday: Long, today: Long) {
    val color = Color(h.color)
    var doneWeek = 0
    var schedWeek = 0
    for (i in 0 until 7) {
        val d = monday + i
        if (h.isScheduled(d) && d >= h.createdDay) schedWeek++
        val c = raw[d]
        if (c != null && c.type != CheckType.FREEZE && StatsCalculator.isComplete(c, h.targetPerDay)) doneWeek++
    }
    Row(
        modifier = GlanceModifier.fillMaxWidth().background(CARD).cornerRadius(10.dp).padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${h.emoji} ${h.name}", maxLines = 1, modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = TEXT, fontSize = 13.sp),
        )
        for (i in 0 until 7) {
            val d = monday + i
            val c = raw[d]
            val complete = c != null && c.type != CheckType.FREEZE && StatsCalculator.isComplete(c, h.targetPerDay)
            val scheduled = h.isScheduled(d)
            val bg = when {
                c?.type == CheckType.FREEZE -> Color(0xFF58A6FF)
                c?.type == CheckType.MINI -> color.copy(alpha = 0.6f)
                complete -> color
                c != null -> color.copy(alpha = 0.3f)
                d > today || !scheduled -> Color(0x00000000)
                d == today -> Color(0xFF2C3542)
                else -> Color(0xFF3A2328) // dia programado que passou sem marcar
            }
            val label = when {
                complete || c?.type == CheckType.MINI -> "✓"
                c?.type == CheckType.FREEZE -> "❄"
                c != null -> "${c.count}"
                d == today -> if (h.targetPerDay > 1) "+" else "•"
                !scheduled -> "·"
                else -> ""
            }
            val cell = GlanceModifier.size(20.dp).cornerRadius(6.dp).background(ColorProvider(bg))
            val canTap = d == today && !complete
            Box(modifier = GlanceModifier.width(22.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = if (canTap) cell.clickable(actionRunCallback<CheckAction>(actionParametersOf(HabitKey to h.id))) else cell,
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = TextStyle(color = TEXT, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
        Box(modifier = GlanceModifier.width(30.dp), contentAlignment = Alignment.CenterEnd) {
            Text(
                "$doneWeek/$schedWeek",
                style = TextStyle(color = if (schedWeek in 1..doneWeek) DONE else MUTED, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}
