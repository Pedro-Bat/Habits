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
)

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
    /** XP ganho neste check-in (para desfazer corretamente) */
    val xp: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "achievements")
data class AchievementRow(
    @PrimaryKey val id: String,
    val unlockedAt: Long = System.currentTimeMillis(),
)
