# Hábito 🔥

Habit tracker Android pessoal, offline, construído em cima de pesquisa de psicologia comportamental.

## Instalar
Vá em **Releases**, baixe o `Habito-N.apk` mais recente no celular e abra. Permita "instalar apps desconhecidos" se o Android pedir.
Cada push na `main` gera um novo APK automaticamente (GitHub Actions). Todos são assinados com a mesma chave, então atualizam por cima sem perder dados.

## O que tem e por quê

| Recurso | Base |
|---|---|
| Intenção de implementação: "Depois de X, eu vou Y em Z" | Gollwitzer & Sheeran (2006); empilhamento de hábitos (Atomic Habits) |
| Identidade: "Eu sou uma pessoa que…" e "+1 voto" a cada check-in | James Clear, hábitos baseados em identidade |
| Versão de 2 minutos (conta como feito) | Fogg Behavior Model (B = MAP), Tiny Habits |
| Sequência 🔥 com congelamentos 🧊 ganhos a cada 7 dias e aplicados automaticamente | Aversão à perda (Kahneman & Tversky); Streak Freeze do Duolingo |
| Alerta "nunca falhe duas vezes" | Lally et al. (2010): falhar um dia não prejudica a formação do hábito |
| Progresso até 66 dias para o automático | Lally et al. (2010) |
| Força do hábito que cai devagar em vez de zerar | Score do Loop Habit Tracker |
| XP, níveis e baús surpresa de raridade variável | Recompensa variável (Skinner; Hooked, Nir Eyal); Habitica |
| 24 conquistas | Gamificação / metas progressivas |
| Banner e notificação de novo começo (segunda, dia 1, ano novo) | Fresh Start Effect (Dai, Milkman & Riis, 2014) |
| Recompensa associada | Temptation bundling (Milkman, 2014) |
| "Seu porquê" no topo da tela | Motivação autônoma (Self-Determination Theory) |
| Humor e notas no check-in | Auto-monitoramento e reflexão |
| Confete, vibração e diálogo de recompensa | Celebração imediata (Fogg, "Shine") |
| Lembrete no horário do gatilho, alerta de sequência em risco às 21h e resumo da manhã às 7h, com textos variados | Gatilhos (Fogg); variação evita habituação a notificações |
| Notificação com botões "Feito" e "Versão 2 min" | Reduz atrito |
| Widget "Hoje" com check-in por toque e widget de sequência + mapa de calor | Reduz atrito, lembrete visual constante |

## Stack
Kotlin, Jetpack Compose (Material 3), Room, AlarmManager, Glance (widgets). Sem internet, sem conta.
