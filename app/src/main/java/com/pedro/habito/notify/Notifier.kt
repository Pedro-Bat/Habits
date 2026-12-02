package com.pedro.habito.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pedro.habito.MainActivity
import com.pedro.habito.R
import com.pedro.habito.data.CheckResult
import com.pedro.habito.data.Habit

object Notifier {
    const val CH_REMINDER = "reminders"
    const val CH_STREAK = "streak"
    const val CH_REWARD = "rewards"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_REMINDER, "Lembretes dos hábitos", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Lembrete no horário do seu gatilho" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_STREAK, "Sequência e motivação", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Sequência em risco, nunca falhe duas vezes, novo começo" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_REWARD, "Recompensas", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "XP, baús e conquistas" }
        )
    }

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openApp(context: Context, req: Int): PendingIntent = PendingIntent.getActivity(
        context, req, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(context: Context, habitId: Long, action: String): PendingIntent = PendingIntent.getBroadcast(
        context, (habitId * 10 + when (action) { ActionReceiver.ACTION_MINI -> 3; ActionReceiver.ACTION_YESTERDAY -> 4; else -> 2 }).toInt(),
        Intent(context, ActionReceiver::class.java).setAction(action).putExtra(ActionReceiver.EXTRA_HABIT, habitId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun habitNotificationId(habitId: Long) = 10_000 + habitId.toInt()

    fun showReminder(
        context: Context, habit: Habit, title: String, body: String,
        channel: String = CH_REMINDER, offerYesterday: Boolean = false, silent: Boolean = false,
    ) {
        if (!canPost(context)) return
        val b = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(habit.color.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(context, habitNotificationId(habit.id)))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(silent)
            .addAction(0, if (habit.targetPerDay > 1) "➕ +1" else "✅ Feito", action(context, habit.id, ActionReceiver.ACTION_DONE))
        if (habit.miniVersion.isNotBlank()) {
            b.addAction(0, "⏱️ Versão 2 min", action(context, habit.id, ActionReceiver.ACTION_MINI))
        }
        if (offerYesterday) {
            b.addAction(0, "🕐 Fiz ontem", action(context, habit.id, ActionReceiver.ACTION_YESTERDAY))
        }
        NotificationManagerCompat.from(context).notify(habitNotificationId(habit.id), b.build())
    }

    fun showMessage(context: Context, id: Int, title: String, body: String, channel: String = CH_STREAK) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(context, id))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    fun showReward(context: Context, r: CheckResult) {
        if (r.partial) {
            // Progresso parcial: atualiza a notificação com o botão +1 de novo
            showReminder(context, r.habit, "${r.habit.emoji} ${r.count}/${r.target}  +${r.xp} XP", r.praise, CH_REWARD, silent = true)
            return
        }
        val lines = mutableListOf("+${r.xp} XP · 🔥 ${r.streak}")
        r.chest?.let { lines += "${it.rarity.emoji} Baú ${it.rarity.label}! +${it.xp} XP" + if (it.freeze) " e 🧊" else "" }
        r.milestone?.let { lines += "🏁 $it dias!" }
        r.levelUp?.let { lines += "⬆️ Nível $it!" }
        r.newAchievements.forEach { lines += "${it.emoji} Conquista: ${it.title}" }
        lines += r.identity
        showMessage(context, habitNotificationId(r.habit.id), "${r.habit.emoji} ${r.praise}", lines.joinToString("\n"), CH_REWARD)
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)
}
