package com.pedro.habito.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "✅",
    /** Identidade: "Eu sou uma pessoa que ..." */
    val identity: String = "",
    /** Gatilho / empilhamento: "Depois de ..." */
    val cue: String = "",
    /** Local da intenção de implementação */
    val location: String = "",
    /** Versão de 2 minutos para dias difíceis */
    val miniVersion: String = "",
    /** Recompensa imediata (agrupamento de tentações) */
    val reward: String = "",
    /** Bitmask: bit 0 = segunda ... bit 6 = domingo */
    val daysMask: Int = 0b1111111,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val color: Long = 0xFFFF7A1A,
    val createdDay: Long,
    val freezes: Int = 1,
    val archived: Boolean = false,
    val sortOrder: Int = 0,
    /** Quantas vezes por dia para contar como feito (ex.: 8 copos de água) */
    val targetPerDay: Int = 1,
    /** Horários de lembrete "HH:MM,HH:MM". Vazio = usa reminderHour/reminderMinute */
    val reminderTimes: String = "",
) {
    fun times(): List<Pair<Int, Int>> {
        val parsed = reminderTimes.split(",").mapNotNull { t ->
            val p = t.trim().split(":")
            if (p.size == 2) p[0].toIntOrNull()?.let { h -> p[1].toIntOrNull()?.let { m -> h to m } } else null
        }.filter { it.first in 0..23 && it.second in 0..59 }.distinct().sortedBy { it.first * 60 + it.second }
        return parsed.ifEmpty { listOf(reminderHour to reminderMinute) }
    }
}

fun List<Pair<Int, Int>>.toTimesString() = joinToString(",") { "%02d:%02d".format(it.first, it.second) }

object CheckType {
    const val FULL = 0
    const val MINI = 1
    const val FREEZE = 2
}

@Entity(tableName = "checkins", primaryKeys = ["habitId", "day"])
data class Checkin(
    val habitId: Long,
    val day: Long,
    val type: Int = CheckType.FULL,
    /** 1..5, 0 = não informado */
    val mood: Int = 0,
    val note: String = "",
    /** Quantas vezes foi feito no dia (hábitos com meta diária) */
    val count: Int = 1,
    /** XP ganho neste check-in (para desfazer corretamente) */
    val xp: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "achievements")
data class AchievementRow(
    @PrimaryKey val id: String,
    val unlockedAt: Long = System.currentTimeMillis(),
)
