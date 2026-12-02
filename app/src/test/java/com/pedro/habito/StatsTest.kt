package com.pedro.habito

import com.pedro.habito.data.CheckType
import com.pedro.habito.data.Checkin
import com.pedro.habito.data.Habit
import com.pedro.habito.domain.Levels
import com.pedro.habito.domain.StatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    // Uma segunda-feira
    private val monday = LocalDate.of(2026, 11, 30).toEpochDay()
    private val habit = Habit(id = 1, name = "Ler", createdDay = monday - 30)

    private fun checks(vararg days: Long, type: Int = CheckType.FULL) =
        days.associateWith { Checkin(1, it, type) }

    @Test fun streakCountsConsecutiveDaysAndTodayPendingDoesNotBreak() {
        val s = StatsCalculator.compute(habit, checks(monday - 1, monday - 2, monday - 3), monday)
        assertEquals(3, s.currentStreak)
        assertFalse(s.doneToday)
        assertFalse(s.missedLast)
    }

    @Test fun missingYesterdayBreaksStreakAndFlagsNeverMissTwice() {
        val s = StatsCalculator.compute(habit, checks(monday - 2, monday - 3), monday)
        assertEquals(0, s.currentStreak)
        assertTrue(s.missedLast)
        assertFalse(s.missedTwice)
        assertEquals(2, s.bestStreak)
    }

    @Test fun freezeKeepsStreakAlive() {
        val c = checks(monday - 3, monday - 1) + mapOf((monday - 2) to Checkin(1, monday - 2, CheckType.FREEZE))
        val s = StatsCalculator.compute(habit, c, monday)
        assertEquals(2, s.currentStreak)
    }

    @Test fun unscheduledDaysAreSkipped() {
        // Só segunda, quarta e sexta
        val h = habit.copy(daysMask = 0b0010101)
        val s = StatsCalculator.compute(h, checks(monday - 3 /* sexta */, monday - 5 /* quarta */), monday)
        assertEquals(2, s.currentStreak)
    }

    @Test fun strengthDecaysSlowly() {
        val all = (1L..20L).map { monday - it }.toLongArray()
        val strong = StatsCalculator.compute(habit, checks(*all), monday).strength
        val afterMiss = StatsCalculator.compute(habit, checks(*all.drop(1).toLongArray()), monday).strength
        assertTrue(afterMiss > strong * 0.85)
        assertTrue(afterMiss < strong)
    }

    @Test fun levels() {
        assertEquals(1, Levels.levelOf(0))
        assertEquals(2, Levels.levelOf(50))
        assertEquals(3, Levels.levelOf(150))
        assertEquals(2, Levels.levelOf(149))
    }
}
