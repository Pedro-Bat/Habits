package com.pedro.habito.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast

object WidgetPin {
    /**
     * Pede ao launcher para colocar o widget direto na tela inicial (Android 8+).
     * Para o widget de sequência, [habitId] define o hábito mostrado (-1 = todos).
     */
    fun requestWeek(context: Context) = pin(context, ComponentName(context, WeekWidgetReceiver::class.java), null)

    private fun pin(context: Context, provider: ComponentName, callback: PendingIntent?) {
        val mgr = AppWidgetManager.getInstance(context)
        val ok = mgr.isRequestPinAppWidgetSupported &&
            runCatching { mgr.requestPinAppWidget(provider, null, callback) }.getOrDefault(false)
        if (!ok) {
            Toast.makeText(
                context,
                "Seu launcher não aceita adicionar direto. Segure num espaço vazio da tela inicial > Widgets > Hábito.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun request(context: Context, today: Boolean, habitId: Long = -1L) {
        val mgr = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, if (today) TodayWidgetReceiver::class.java else StreakWidgetReceiver::class.java)
        if (!today) WidgetConfig.setPending(context, habitId)
        val callback = if (today) null else PendingIntent.getBroadcast(
            context, (habitId + 1000).toInt(),
            Intent(context, WidgetPinnedReceiver::class.java).putExtra(WidgetPinnedReceiver.EXTRA_HABIT, habitId),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
        )
        val ok = mgr.isRequestPinAppWidgetSupported &&
            runCatching { mgr.requestPinAppWidget(provider, null, callback) }.getOrDefault(false)
        if (!ok) {
            Toast.makeText(
                context,
                "Seu launcher não aceita adicionar direto. Segure num espaço vazio da tela inicial > Widgets > Hábito.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
