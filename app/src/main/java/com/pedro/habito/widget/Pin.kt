package com.pedro.habito.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast

object WidgetPin {
    /** Pede ao launcher para colocar o widget direto na tela inicial (Android 8+). */
    fun request(context: Context, today: Boolean) {
        val mgr = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, if (today) TodayWidgetReceiver::class.java else StreakWidgetReceiver::class.java)
        val ok = mgr.isRequestPinAppWidgetSupported && runCatching { mgr.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        if (!ok) {
            Toast.makeText(
                context,
                "Seu launcher não aceita adicionar direto. Segure num espaço vazio da tela inicial > Widgets > Hábito.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
