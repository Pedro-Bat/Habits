package com.pedro.habito.domain

enum class Achievement(val title: String, val desc: String, val emoji: String) {
    FIRST_STEP("Primeiro passo", "Fez seu primeiro check-in", "👣"),
    STREAK_3("Pegando ritmo", "Sequência de 3 dias", "🔥"),
    STREAK_7("Uma semana inteira", "Sequência de 7 dias", "📅"),
    STREAK_21("21 dias", "Sequência de 21 dias", "🌱"),
    STREAK_30("Um mês", "Sequência de 30 dias", "🌙"),
    STREAK_66("Automático", "66 dias: o tempo médio para virar hábito", "🧠"),
    STREAK_100("Centenário", "Sequência de 100 dias", "💯"),
    STREAK_365("Um ano", "Sequência de 365 dias", "🏆"),
    TOTAL_50("50 repetições", "50 check-ins no total", "⭐"),
    TOTAL_250("250 repetições", "250 check-ins no total", "🌟"),
    TOTAL_1000("Mil votos", "1000 check-ins no total", "🗳️"),
    MINI_SAVE("Melhor que zero", "Usou a versão de 2 minutos num dia difícil", "🩹"),
    COMEBACK("Nunca falhe duas vezes", "Voltou logo depois de uma falha", "🔁"),
    PERFECT_DAY("Dia perfeito", "Concluiu todos os hábitos do dia", "✨"),
    PERFECT_WEEK("Semana perfeita", "7 dias perfeitos seguidos", "🌈"),
    EARLY_BIRD("Madrugador", "Check-in antes das 7h", "🐦"),
    NIGHT_OWL("Coruja", "Check-in depois das 23h", "🦉"),
    CHEST_LEGEND("Sorte grande", "Abriu um baú lendário", "👑"),
    CHESTS_10("Caçador de tesouros", "Abriu 10 baús", "🗝️"),
    FREEZE_SAVED("Salvo pelo gelo", "Um congelamento salvou sua sequência", "🧊"),
    HABITS_3("Arquiteto", "Tem 3 hábitos ativos", "🏗️"),
    LEVEL_5("Nível 5", "Chegou ao nível 5", "🎖️"),
    LEVEL_10("Nível 10", "Chegou ao nível 10", "🏅"),
    REFLECT_10("Autoconhecimento", "Escreveu 10 notas de reflexão", "📝"),
    ;

    companion object {
        fun byId(id: String): Achievement? = entries.firstOrNull { it.name == id }
    }
}
