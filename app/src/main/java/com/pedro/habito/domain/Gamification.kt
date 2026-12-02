package com.pedro.habito.domain

import kotlin.math.floor
import kotlin.math.sqrt
import kotlin.random.Random

object Levels {
    /** XP acumulado necessário para atingir o nível L (L1 = 0, L2 = 50, L3 = 150, L4 = 300...) */
    fun xpFor(level: Int): Int = 25 * level * (level - 1)

    fun levelOf(xp: Int): Int = floor((1 + sqrt(1 + 4.0 * xp / 25.0)) / 2).toInt().coerceAtLeast(1)

    fun progress(xp: Int): Float {
        val l = levelOf(xp)
        val a = xpFor(l)
        val b = xpFor(l + 1)
        return ((xp - a).toFloat() / (b - a)).coerceIn(0f, 1f)
    }

    private val titles = listOf(
        "Iniciante", "Aprendiz", "Constante", "Persistente", "Disciplinado",
        "Focado", "Imparável", "Mestre dos Hábitos", "Lenda", "Ícone", "Transcendente",
    )

    fun title(level: Int): String = titles[((level - 1) / 3).coerceIn(0, titles.lastIndex)]
}

enum class Rarity(val label: String, val emoji: String) {
    COMMON("Comum", "📦"),
    RARE("Raro", "🎁"),
    EPIC("Épico", "💎"),
    LEGENDARY("Lendário", "👑"),
}

/** Recompensa variável (Skinner / Nir Eyal): nem todo check-in dá baú, e o tamanho varia. */
data class Chest(val rarity: Rarity, val xp: Int, val freeze: Boolean)

object Rewards {
    const val BASE_FULL = 10
    const val BASE_MINI = 6
    const val COMEBACK_BONUS = 8
    const val MAX_FREEZES = 3

    fun baseXp(isMini: Boolean, streak: Int, comeback: Boolean): Int {
        val base = if (isMini) BASE_MINI else BASE_FULL
        val streakBonus = minOf(streak, 30) / 3
        return base + streakBonus + if (comeback) COMEBACK_BONUS else 0
    }

    fun rollChest(rnd: Random = Random.Default): Chest? {
        val r = rnd.nextDouble()
        return when {
            r < 0.02 -> Chest(Rarity.LEGENDARY, 100, freeze = true)
            r < 0.07 -> Chest(Rarity.EPIC, rnd.nextInt(40, 70), freeze = false)
            r < 0.17 -> Chest(Rarity.RARE, rnd.nextInt(20, 35), freeze = false)
            r < 0.32 -> Chest(Rarity.COMMON, rnd.nextInt(5, 15), freeze = false)
            else -> null
        }
    }

    /** Marcos de sequência que concedem um congelamento (ganho, não comprado). */
    fun earnsFreeze(streak: Int): Boolean = streak > 0 && streak % 7 == 0

    val milestones = listOf(3, 7, 14, 21, 30, 50, 66, 100, 150, 200, 365, 500, 1000)
}
