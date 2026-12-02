package com.pedro.habito.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pedro.habito.data.Repository
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.Messages
import com.pedro.habito.domain.isScheduled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        try { block() } finally { pending.finish() }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_HABIT = "com.pedro.habito.HABIT"
        const val ACTION_MORNING = "com.pedro.habito.MORNING"
        const val ACTION_EVENING = "com.pedro.habito.EVENING"
        const val EXTRA_HABIT = "habit"
    }

    override fun onReceive(context: Context, intent: Intent) = runAsync {
        val repo = Repository.get(context)
        val today = Days.today()
        when (intent.action) {
            ACTION_HABIT -> {
                val h = repo.dao.get(intent.getLongExtra(EXTRA_HABIT, -1)) ?: return@runAsync
                val s = repo.statsFor(h)
                if (h.isScheduled(today) && !s.doneToday && !h.archived) {
                    if (s.target > 1) {
                        Notifier.showReminder(
                            context, h, "${h.emoji} ${h.name}: ${s.todayCount}/${s.target}",
                            Messages.countBody(h, s.todayCount, s.target, s.currentStreak),
                        )
                    } else {
                        val body = if (s.missedLast) Messages.neverMissTwice() else Messages.reminderBody(h, s.currentStreak)
                        Notifier.showReminder(context, h, Messages.reminderTitle(h), body, offerYesterday = s.missedLast)
                    }
                }
                Scheduler.scheduleHabit(context, h)
            }
            ACTION_MORNING -> {
                val saved = repo.applyFreezes()
                if (saved.isNotEmpty()) {
                    Notifier.showMessage(
                        context, 3, "🧊 Congelamento usado",
                        "Sua sequência foi protegida em: " + saved.joinToString { it.emoji + " " + it.name } +
                            ". Hoje conta em dobro: nunca falhe duas vezes.",
                    )
                }
                val habits = repo.dao.active().filter { it.isScheduled(today) }
                val missed = habits.filter { repo.statsFor(it).missedLast }
                val fresh = Messages.freshStart()
                when {
                    missed.isNotEmpty() -> Notifier.showMessage(
                        context, 4, "Nunca falhe duas vezes",
                        Messages.neverMissTwice() + "\n" + missed.joinToString("\n") { "${it.emoji} ${it.name}" + if (it.miniVersion.isNotBlank()) " (mínimo: ${it.miniVersion})" else "" },
                    )
                    fresh != null && habits.isNotEmpty() -> Notifier.showMessage(
                        context, 4, "Novo começo", "$fresh\nHoje: " + habits.joinToString(" ") { it.emoji },
                    )
                }
                Scheduler.scheduleDaily(context)
            }
            ACTION_EVENING -> {
                val pending = repo.dao.active().filter { it.isScheduled(today) }
                    .map { it to repo.statsFor(it) }.filter { !it.second.doneToday }
                if (pending.isNotEmpty()) {
                    val atRisk = pending.maxByOrNull { it.second.currentStreak }!!
                    val streak = atRisk.second.currentStreak
                    val title = if (streak > 0) Messages.atRiskTitle(streak) else "Ainda dá tempo hoje"
                    val body = pending.joinToString("\n") { (h, s) ->
                        "${h.emoji} ${h.name}" + (if (s.target > 1) " (${s.todayCount}/${s.target})" else "") + (if (s.currentStreak > 0) " · 🔥${s.currentStreak}" else "") +
                            (if (h.miniVersion.isNotBlank()) " · mínimo: ${h.miniVersion}" else "")
                    }
                    if (pending.size == 1) Notifier.showReminder(context, atRisk.first, title, body, Notifier.CH_STREAK)
                    else Notifier.showMessage(context, 5, title, body)
                }
                Scheduler.scheduleDaily(context)
            }
        }
    }
}

class ActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DONE = "com.pedro.habito.DONE"
        const val ACTION_MINI = "com.pedro.habito.MINI"
        const val ACTION_YESTERDAY = "com.pedro.habito.YESTERDAY"
        const val EXTRA_HABIT = "habit"
    }

    override fun onReceive(context: Context, intent: Intent) = runAsync {
        val id = intent.getLongExtra(EXTRA_HABIT, -1)
        val day = if (intent.action == ACTION_YESTERDAY) Days.today() - 1 else Days.today()
        val r = Repository.get(context).checkIn(id, mini = intent.action == ACTION_MINI, day = day)
        Notifier.cancel(context, 5)
        if (r != null) Notifier.showReward(context, r) else Notifier.cancel(context, Notifier.habitNotificationId(id))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = runAsync {
        Scheduler.scheduleAll(context)
    }
}
