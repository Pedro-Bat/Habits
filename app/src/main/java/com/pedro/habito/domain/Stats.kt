package com.pedro.habito.domain

import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Checkin
import com.pedro.habito.data.Habit
import java.time.LocalDate
import kotlin.math.pow
import kotlin.math.sqrt

object Days {
    fun today(): Long = LocalDate.now().toEpochDay()
    /** 0 = segunda ... 6 = domingo */
    fun dow(day: Long): Int = LocalDate.ofEpochDay(day).dayOfWeek.value - 1
    fun date(day: Long): LocalDate = LocalDate.ofEpochDay(day)
}

fun Habit.isScheduled(day: Long): Boolean = (daysMask and (1 shl Days.dow(day))) != 0

fun Habit.daysPerWeek(): Int = Integer.bitCount(daysMask and 0b1111111).coerceAtLeast(1)

data class HabitStats(
    val currentStreak: Int,
    val bestStreak: Int,
    /** 0..1 força do hábito (média móvel exponencial, estilo Loop) */
    val strength: Double,
    val totalDone: Int,
    val todayType: Int?,
    val scheduledToday: Boolean,
    /** Falhou o último dia programado e ainda não fez hoje: "nunca falhe duas vezes" */
    val missedLast: Boolean,
    /** Falhou os dois últimos dias programados */
    val missedTwice: Boolean,
    /** Dias com repetição em direção aos ~66 dias de Lally et al. */
    val automaticityDays: Int,
    /** Taxa de conclusão nos últimos 30 dias programados */
    val rate30: Double,
) {
    val doneToday: Boolean get() = todayType != null
    val automaticity: Double get() = (automaticityDays / AUTOMATICITY_TARGET.toDouble()).coerceAtMost(1.0)

    companion object {
        const val AUTOMATICITY_TARGET = 66
        val EMPTY = HabitStats(0, 0, 0.0, 0, null, false, false, false, 0, 0.0)
    }
}

object StatsCalculator {

    fun compute(habit: Habit, checkins: Map<Long, Checkin>, today: Long = Days.today()): HabitStats {
        val start = minOf(habit.createdDay, checkins.keys.minOrNull() ?: habit.createdDay)
        val todayCheck = checkins[today]

        // Sequência atual (hoje pendente não quebra)
        var streak = 0
        var d = today
        while (d >= start && today - d < 4000) {
            if (habit.isScheduled(d)) {
                val c = checkins[d]
                if (c != null) {
                    if (c.type != CheckType.FREEZE) streak++
                } else if (d != today) break
            } else if (checkins[d]?.let { it.type != CheckType.FREEZE } == true) {
                streak++ // fez em dia não programado: bônus
            }
            d--
        }

        // Melhor sequência, força e taxa
        var best = 0
        var run = 0
        var strength = 0.0
        val multiplier = 0.5.pow(sqrt(habit.daysPerWeek() / 7.0) / 13.0)
        var total = 0
        d = start
        while (d <= today) {
            val c = checkins[d]
            val sched = habit.isScheduled(d)
            if (c != null && c.type != CheckType.FREEZE) total++
            if (sched) {
                if (c != null) {
                    if (c.type != CheckType.FREEZE) run++
                    best = maxOf(best, run)
                } else if (d != today) run = 0
                if (!(d == today && c == null)) {
                    val v = when (c?.type) {
                        CheckType.FULL -> 1.0
                        CheckType.MINI -> 0.75
                        CheckType.FREEZE -> 0.5
                        else -> 0.0
                    }
                    strength = strength * multiplier + v * (1 - multiplier)
                }
            } else if (c != null && c.type != CheckType.FREEZE) {
                run++
                best = maxOf(best, run)
                strength = strength * multiplier + 1.0 * (1 - multiplier)
            }
            d++
        }
        best = maxOf(best, streak)

        // Últimos dias programados antes de hoje
        val prevScheduled = mutableListOf<Long>()
        d = today - 1
        while (d >= start && prevScheduled.size < 2 && today - d < 30) {
            if (habit.isScheduled(d)) prevScheduled += d
            d--
        }
        val missedLast = todayCheck == null && prevScheduled.isNotEmpty() && checkins[prevScheduled[0]] == null
        val missedTwice = missedLast && prevScheduled.size >= 2 && checkins[prevScheduled[1]] == null

        // Taxa 30 dias
        var sched30 = 0
        var done30 = 0
        d = today
        while (d >= start && today - d < 30) {
            if (habit.isScheduled(d) && !(d == today && todayCheck == null)) {
                sched30++
                if (checkins[d] != null) done30++
            }
            d--
        }

        return HabitStats(
            currentStreak = streak,
            bestStreak = best,
            strength = strength,
            totalDone = total,
            todayType = todayCheck?.type,
            scheduledToday = habit.isScheduled(today),
            missedLast = missedLast,
            missedTwice = missedTwice,
            automaticityDays = total,
            rate30 = if (sched30 == 0) 0.0 else done30.toDouble() / sched30,
        )
    }
}
