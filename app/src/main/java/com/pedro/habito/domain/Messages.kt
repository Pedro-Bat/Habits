package com.pedro.habito.domain

import com.pedro.habito.data.Habit
import java.time.DayOfWeek
import java.time.LocalDate

object Messages {
    private val praise = listOf(
        "Mandou bem!", "Mais um tijolo na construção.", "Isso aí! Constância vence intensidade.",
        "Você apareceu. É isso que conta.", "Feito é melhor que perfeito.", "Seu eu do futuro agradece.",
        "Pequenas vitórias, grandes resultados.", "Juros compostos de 1% ao dia.",
        "A corrente ficou mais forte.", "Show! Continue assim.", "Disciplina é liberdade.",
    )

    private val miniPraise = listOf(
        "Versão mínima conta! Você manteve a identidade viva.",
        "Dia difícil, mas você não zerou. Isso é o que separa quem consegue.",
        "2 minutos hoje, hábito para a vida.",
    )

    fun praise(isMini: Boolean): String = if (isMini) miniPraise.random() else praise.random()

    fun identityVote(h: Habit): String =
        if (h.identity.isNotBlank()) "+1 voto para: Eu sou uma pessoa que ${h.identity.trim()}"
        else "+1 voto para quem você quer ser"

    fun intention(h: Habit): String {
        val parts = mutableListOf<String>()
        if (h.cue.isNotBlank()) parts += h.cue.trim().replaceFirstChar { it.uppercase() }
        parts += "eu vou ${h.name.trim().replaceFirstChar { it.lowercase() }}"
        if (h.location.isNotBlank()) parts += "em ${h.location.trim()}"
        return parts.joinToString(", ")
    }

    private val reminderTitles = listOf(
        "Hora de %s %s", "%s Seu momento: %s", "%s Bora: %s", "%s Só começar: %s",
    )

    fun reminderTitle(h: Habit): String = reminderTitles.random().format(h.emoji, h.name)

    fun reminderBody(h: Habit, streak: Int): String {
        val options = mutableListOf<String>()
        if (h.cue.isNotBlank()) options += intention(h) + "."
        if (streak > 0) options += "Sequência de $streak ${if (streak == 1) "dia" else "dias"}. Não deixe esfriar 🔥"
        if (h.miniVersion.isNotBlank()) options += "Sem tempo? Faça só: ${h.miniVersion}"
        if (h.identity.isNotBlank()) options += "Você é uma pessoa que ${h.identity}."
        if (h.reward.isNotBlank()) options += "Depois você ganha: ${h.reward} 🎁"
        if (options.isEmpty()) options += "Comece pequeno. Só os primeiros 2 minutos."
        return options.random()
    }

    fun countBody(h: Habit, count: Int, target: Int, streak: Int): String {
        val left = target - count
        val opts = mutableListOf(
            "Mais um? Faltam $left para a meta de hoje.",
            "$count de $target. Um toque em +1 e pronto.",
            if (count == 0) "Ainda nenhum hoje. Começa agora com o primeiro." else "Você já fez $count. Bora manter o ritmo!",
        )
        if (streak > 0) opts += "Faltam $left para manter a sequência de $streak dias 🔥"
        return opts.random()
    }

    fun atRiskTitle(streak: Int): String = listOf(
        "🔥 Sua sequência de $streak dias está em risco!",
        "⚠️ $streak dias podem virar zero hoje",
        "🧊 Faltam poucas horas para salvar $streak dias",
    ).random()

    fun neverMissTwice(): String = listOf(
        "Ontem escapou. Hoje é o dia que importa: nunca falhe duas vezes.",
        "Uma falha é acidente. Duas viram padrão. Bora hoje?",
        "Errar um dia não estraga nada (Lally et al.). Só não deixa virar dois.",
    ).random()

    /** Efeito "novo começo" (Dai, Milkman & Riis): marcos temporais aumentam motivação. */
    fun freshStart(date: LocalDate = LocalDate.now()): String? = when {
        date.dayOfYear == 1 -> "🎆 Ano novo, página em branco. Que hábitos definem quem você vai ser este ano?"
        date.dayOfMonth == 1 -> "🌅 Mês novo começando! Ótimo momento para recomeçar com tudo."
        date.dayOfWeek == DayOfWeek.MONDAY -> "🌱 Segunda-feira: semana nova, contagem nova. Começa forte?"
        else -> null
    }

    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }

    fun milestoneText(days: Int): String = when (days) {
        3 -> "3 dias! O começo é a parte mais difícil e você passou."
        7 -> "Uma semana inteira! Ganhou um congelamento 🧊"
        21 -> "21 dias! O mito diz que já é hábito. A ciência diz: continue até 66."
        30 -> "Um mês de constância. Isso já faz parte de você."
        66 -> "66 dias! Em média, é quando o comportamento fica automático (Lally et al., 2010)."
        100 -> "100 dias. Poucas pessoas chegam aqui."
        365 -> "UM ANO. Lenda."
        else -> "$days dias seguidos!"
    }
}
