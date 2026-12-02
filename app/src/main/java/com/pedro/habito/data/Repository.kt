package com.pedro.habito.data

import android.content.Context
import com.pedro.habito.domain.Achievement
import com.pedro.habito.domain.Chest
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.HabitStats
import com.pedro.habito.domain.Levels
import com.pedro.habito.domain.Messages
import com.pedro.habito.domain.Rarity
import com.pedro.habito.domain.Rewards
import com.pedro.habito.domain.StatsCalculator
import com.pedro.habito.domain.isScheduled
import com.pedro.habito.notify.Scheduler
import com.pedro.habito.widget.Widgets
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime

data class CheckResult(
    val habit: Habit,
    val xp: Int,
    val chest: Chest?,
    val streak: Int,
    val milestone: Int?,
    val earnedFreeze: Boolean,
    val comeback: Boolean,
    val newAchievements: List<Achievement>,
    val levelUp: Int?,
    val praise: String,
    val identity: String,
    /** true = +1 numa meta diária ainda não completa (sem celebração grande) */
    val partial: Boolean = false,
    val count: Int = 1,
    val target: Int = 1,
)

class Repository private constructor(private val context: Context) {
    val db = AppDatabase.get(context)
    val dao = db.dao()
    val prefs = Prefs(context)
    private val mutex = Mutex()

    suspend fun statsFor(habit: Habit, today: Long = Days.today()): HabitStats =
        StatsCalculator.compute(habit, dao.checkinsFor(habit.id).associateBy { it.day }, today)

    suspend fun saveHabit(h: Habit): Long {
        val id = if (h.id == 0L) dao.insert(h.copy(sortOrder = dao.all().size)) else { dao.update(h); h.id }
        if (dao.active().size >= 3) unlock(Achievement.HABITS_3)
        Scheduler.scheduleAll(context)
        Widgets.refresh(context)
        return id
    }

    suspend fun deleteHabit(h: Habit) {
        dao.deleteCheckinsFor(h.id)
        dao.delete(h)
        Scheduler.cancelHabit(context, h.id)
        Widgets.refresh(context)
    }

    suspend fun archive(h: Habit, archived: Boolean) {
        dao.update(h.copy(archived = archived))
        Scheduler.scheduleAll(context)
        Widgets.refresh(context)
    }

    suspend fun undo(habitId: Long, day: Long = Days.today()) = mutex.withLock {
        val c = dao.checkin(habitId, day) ?: return@withLock
        val target = dao.get(habitId)?.targetPerDay ?: 1
        if (c.type == CheckType.FULL && c.count > 1) {
            // Meta diária: desfaz só uma unidade
            val remove = when {
                c.count > target -> 1
                c.count == target -> (c.xp - 2 * (target - 1)).coerceAtLeast(0)
                else -> 2
            }
            dao.upsertCheckin(c.copy(count = c.count - 1, xp = (c.xp - remove).coerceAtLeast(0)))
            prefs.xp = (prefs.xp - remove).coerceAtLeast(0)
        } else {
            dao.deleteCheckin(habitId, day)
            prefs.xp = (prefs.xp - c.xp).coerceAtLeast(0)
        }
        Widgets.refresh(context)
    }

    suspend fun updateNote(habitId: Long, day: Long, mood: Int, note: String) {
        val c = dao.checkin(habitId, day) ?: return
        dao.upsertCheckin(c.copy(mood = mood, note = note))
        val notes = dao.checkins().count { it.note.isNotBlank() }
        if (notes >= 10) unlock(Achievement.REFLECT_10)
    }

    /**
     * Registra o check-in e calcula todas as recompensas. Retorna null se já feito.
     * Aceita hoje ou, no máximo, o dia anterior (para quem esqueceu de marcar).
     */
    suspend fun checkIn(habitId: Long, mini: Boolean, day: Long = Days.today()): CheckResult? = mutex.withLock {
        val today = Days.today()
        if (day > today || day < today - 1) return@withLock null
        val late = day < today
        var habit = dao.get(habitId) ?: return@withLock null
        val existing = dao.checkin(habitId, day)
        val target = habit.targetPerDay.coerceAtLeast(1)
        var prevCount = 0
        var prevXp = 0
        var keep: Checkin? = null
        if (existing != null) {
            when {
                existing.type == CheckType.FREEZE -> {
                    // Troca o congelamento aplicado automaticamente pelo check-in real e devolve o gelo
                    dao.deleteCheckin(habitId, day)
                    habit = habit.copy(freezes = minOf(habit.freezes + 1, Rewards.MAX_FREEZES))
                    dao.update(habit)
                }
                existing.type == CheckType.FULL && target > 1 && !mini -> {
                    if (existing.count >= target) {
                        // Além da meta: registra, com um XP simbólico
                        val n = existing.count + 1
                        dao.upsertCheckin(existing.copy(count = n, xp = existing.xp + 1, timestamp = System.currentTimeMillis()))
                        prefs.xp = prefs.xp + 1
                        Widgets.refresh(context)
                        return@withLock partialResult(habit, n, target, 1, "Além da meta! $n/$target")
                    }
                    prevCount = existing.count; prevXp = existing.xp; keep = existing
                }
                else -> return@withLock null
            }
        }
        val newCount = if (mini) 1 else if (late) maxOf(target, prevCount + 1) else prevCount + 1
        if (!mini && newCount < target) {
            val gain = 2
            dao.upsertCheckin(
                (keep ?: Checkin(habitId, day, CheckType.FULL)).copy(count = newCount, xp = prevXp + gain, timestamp = System.currentTimeMillis())
            )
            prefs.xp = prefs.xp + gain
            Widgets.refresh(context)
            return@withLock partialResult(habit, newCount, target, gain, "${habit.emoji} $newCount/$target · faltam ${target - newCount}")
        }
        if (day < habit.createdDay) {
            habit = habit.copy(createdDay = day)
            dao.update(habit)
        }
        val before = statsFor(habit, today)
        val comeback = !late && before.missedLast
        val levelBefore = Levels.levelOf(prefs.xp)

        val base = (keep ?: Checkin(habitId, day)).copy(
            type = if (mini) CheckType.MINI else CheckType.FULL, count = newCount, timestamp = System.currentTimeMillis(),
        )
        dao.upsertCheckin(base)
        val after = statsFor(habit, today)
        val streak = after.currentStreak

        var xp = Rewards.baseXp(mini, streak, comeback)
        val chest = Rewards.rollChest()
        var h = habit
        var earnedFreeze = false
        if (chest != null) {
            xp += chest.xp
            prefs.chestsOpened = prefs.chestsOpened + 1
            if (chest.freeze && h.freezes < Rewards.MAX_FREEZES) {
                h = h.copy(freezes = h.freezes + 1); earnedFreeze = true
            }
        }
        if (Rewards.earnsFreeze(streak) && streak > before.currentStreak && h.freezes < Rewards.MAX_FREEZES) {
            h = h.copy(freezes = h.freezes + 1); earnedFreeze = true
        }
        if (h != habit) dao.update(h)
        dao.upsertCheckin(base.copy(xp = prevXp + xp))
        prefs.xp = prefs.xp + xp
        val levelAfter = Levels.levelOf(prefs.xp)

        val milestone = Rewards.milestones.firstOrNull { it == streak }?.takeIf { streak > before.currentStreak }

        // Conquistas
        val unlocked = mutableListOf<Achievement>()
        suspend fun u(a: Achievement, cond: Boolean) { if (cond && unlock(a)) unlocked += a }
        val all = dao.checkins()
        val total = all.count { it.type != CheckType.FREEZE }
        u(Achievement.FIRST_STEP, true)
        u(Achievement.STREAK_3, streak >= 3)
        u(Achievement.STREAK_7, streak >= 7)
        u(Achievement.STREAK_21, streak >= 21)
        u(Achievement.STREAK_30, streak >= 30)
        u(Achievement.STREAK_66, streak >= 66)
        u(Achievement.STREAK_100, streak >= 100)
        u(Achievement.STREAK_365, streak >= 365)
        u(Achievement.TOTAL_50, total >= 50)
        u(Achievement.TOTAL_250, total >= 250)
        u(Achievement.TOTAL_1000, total >= 1000)
        u(Achievement.MINI_SAVE, mini)
        u(Achievement.COMEBACK, comeback)
        val hour = LocalTime.now().hour
        u(Achievement.EARLY_BIRD, !late && hour < 7)
        u(Achievement.NIGHT_OWL, !late && hour >= 23)
        u(Achievement.CHEST_LEGEND, chest?.rarity == Rarity.LEGENDARY)
        u(Achievement.CHESTS_10, prefs.chestsOpened >= 10)
        u(Achievement.LEVEL_5, levelAfter >= 5)
        u(Achievement.LEVEL_10, levelAfter >= 10)
        val perfectToday = isPerfectDay(day, all)
        u(Achievement.PERFECT_DAY, perfectToday)
        u(Achievement.PERFECT_WEEK, perfectToday && (1..6).all { isPerfectDay(day - it, all) })

        Widgets.refresh(context)
        CheckResult(
            habit = h, xp = xp, chest = chest, streak = streak, milestone = milestone,
            earnedFreeze = earnedFreeze, comeback = comeback, newAchievements = unlocked,
            levelUp = if (levelAfter > levelBefore) levelAfter else null,
            praise = if (late) "Ontem marcado! Sequência recuperada." else if (comeback) "Voltou! Nunca falhe duas vezes. +${Rewards.COMEBACK_BONUS} XP de retorno" else Messages.praise(mini),
            identity = Messages.identityVote(h),
            count = newCount, target = target,
        )
    }

    private suspend fun partialResult(h: Habit, count: Int, target: Int, xp: Int, praise: String) = CheckResult(
        habit = h, xp = xp, chest = null, streak = statsFor(h).currentStreak, milestone = null, earnedFreeze = false,
        comeback = false, newAchievements = emptyList(), levelUp = null, praise = praise, identity = "",
        partial = true, count = count, target = target,
    )

    private suspend fun isPerfectDay(day: Long, all: List<Checkin>): Boolean {
        val habits = dao.active().filter { it.isScheduled(day) && it.createdDay <= day }
        if (habits.isEmpty()) return false
        val byId = all.filter { it.day == day && it.type != CheckType.FREEZE }.associateBy { it.habitId }
        return habits.all { h -> byId[h.id]?.let { StatsCalculator.isComplete(it, h.targetPerDay) } == true }
    }

    private suspend fun unlock(a: Achievement): Boolean = dao.unlock(AchievementRow(a.name)) != -1L

    /**
     * Aplica congelamentos automaticamente nos dias perdidos (como o Streak Freeze do Duolingo),
     * somente quando havia uma sequência a proteger.
     */
    suspend fun applyFreezes(today: Long = Days.today()): List<Habit> = mutex.withLock {
        val saved = mutableListOf<Habit>()
        val from = maxOf(prefs.lastFreezeCheckDay + 1, today - 7)
        for (habit in dao.active()) {
            var h = habit
            var d = maxOf(from, h.createdDay + 1)
            while (d < today) {
                if (h.freezes > 0 && h.isScheduled(d) && dao.checkin(h.id, d) == null) {
                    val prev = statsFor(h, d - 1)
                    if (prev.currentStreak > 0) {
                        dao.upsertCheckin(Checkin(h.id, d, CheckType.FREEZE))
                        h = h.copy(freezes = h.freezes - 1)
                        dao.update(h)
                        if (saved.none { it.id == h.id }) saved += h
                    }
                }
                d++
            }
        }
        prefs.lastFreezeCheckDay = today - 1
        if (saved.isNotEmpty()) {
            unlock(Achievement.FREEZE_SAVED)
            Widgets.refresh(context)
        }
        saved
    }

    companion object {
        @Volatile private var inst: Repository? = null
        fun get(context: Context): Repository = inst ?: synchronized(this) {
            inst ?: Repository(context.applicationContext).also { inst = it }
        }
    }
}
