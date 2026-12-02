package com.pedro.habito.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.pedro.habito.data.AppDatabase
import com.pedro.habito.data.Habit
import com.pedro.habito.data.Prefs
import com.pedro.habito.domain.isScheduled
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Scheduler {
    private const val REQ_MORNING = 1
    private const val REQ_EVENING = 2

    private fun pi(context: Context, req: Int, action: String, habitId: Long = -1): PendingIntent =
        PendingIntent.getBroadcast(
            context, req,
            Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(ReminderReceiver.EXTRA_HABIT, habitId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun habitReq(id: Long) = (id * 10 + 1).toInt()

    private fun set(context: Context, at: LocalDateTime, p: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, p)
    }

    /** Próximo horário (a partir de agora) para um hábito, respeitando os dias da semana. */
    fun nextFor(h: Habit, now: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        val times = h.times()
        for (i in 0..7) {
            val date = now.toLocalDate().plusDays(i.toLong())
            if (!h.isScheduled(date.toEpochDay())) continue
            for ((hh, mm) in times) {
                val dt = LocalDateTime.of(date, LocalTime.of(hh, mm))
                if (dt.isAfter(now)) return dt
            }
        }
        return null
    }

    private fun nextDaily(hour: Int, now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        val today = LocalDateTime.of(LocalDate.now(), LocalTime.of(hour, 0))
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    fun scheduleHabit(context: Context, h: Habit) {
        val p = pi(context, habitReq(h.id), ReminderReceiver.ACTION_HABIT, h.id)
        if (!h.reminderEnabled || h.archived) {
            context.getSystemService(AlarmManager::class.java).cancel(p)
            return
        }
        nextFor(h)?.let { set(context, it, p) }
    }

    fun cancelHabit(context: Context, id: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(pi(context, habitReq(id), ReminderReceiver.ACTION_HABIT, id))
    }

    fun scheduleDaily(context: Context) {
        val prefs = Prefs(context)
        val am = context.getSystemService(AlarmManager::class.java)
        val m = pi(context, REQ_MORNING, ReminderReceiver.ACTION_MORNING)
        val e = pi(context, REQ_EVENING, ReminderReceiver.ACTION_EVENING)
        if (prefs.morningEnabled) set(context, nextDaily(prefs.morningHour), m) else am.cancel(m)
        if (prefs.eveningEnabled) set(context, nextDaily(prefs.eveningHour), e) else am.cancel(e)
    }

    suspend fun scheduleAll(context: Context) {
        AppDatabase.get(context).dao().all().forEach { scheduleHabit(context, it) }
        scheduleDaily(context)
    }
}
