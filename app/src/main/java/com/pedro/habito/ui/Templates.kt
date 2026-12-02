package com.pedro.habito.ui

data class Template(
    val name: String, val emoji: String, val identity: String, val cue: String,
    val location: String, val mini: String, val reward: String, val hour: Int, val color: Long,
    val target: Int = 1, val times: String = "",
)

object Templates {
    val all = listOf(
        Template("Ler 10 páginas", "📚", "lê todos os dias", "Depois de deitar na cama", "no quarto", "Ler 1 página", "Um episódio da série", 22, 0xFF8E4EC6),
        Template("Treinar", "💪", "cuida do próprio corpo", "Depois do café da manhã", "em casa", "Fazer 5 flexões", "Smoothie favorito", 7, 0xFFE5484D),
        Template("Meditar", "🧘", "tem a mente calma", "Depois de escovar os dentes de manhã", "na sala", "Respirar fundo 3 vezes", "Café especial", 7, 0xFF12A594),
        Template("Beber água (8 copos)", "💧", "se hidrata bem", "Sempre que o lembrete tocar", "onde estiver", "Beber 1 copo", "", 8, 0xFF0091FF,
            target = 8, times = "08:00,10:00,12:00,14:00,16:00,18:00,20:00,22:00"),
        Template("Estudar", "🎯", "aprende algo novo todo dia", "Depois do almoço", "na escrivaninha", "Abrir o material por 2 minutos", "Música favorita depois", 13, 0xFF3E63DD),
        Template("Caminhar", "🚶", "se movimenta todo dia", "Depois do trabalho", "no bairro", "Andar até a esquina", "Podcast favorito durante", 18, 0xFF30A46C),
        Template("Diário", "📝", "reflete sobre a vida", "Depois do jantar", "na mesa", "Escrever uma frase", "Chá quentinho", 21, 0xFFF5D90A),
    )
}
