package com.pedro.habito.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Estado de gamificação e preferências simples. */
class Prefs(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("habito", Context.MODE_PRIVATE)

    var xp: Int
        get() = sp.getInt("xp", 0)
        set(v) = sp.edit().putInt("xp", v).apply()

    var chestsOpened: Int
        get() = sp.getInt("chests", 0)
        set(v) = sp.edit().putInt("chests", v).apply()

    var morningEnabled: Boolean
        get() = sp.getBoolean("morning", true)
        set(v) = sp.edit().putBoolean("morning", v).apply()

    var eveningEnabled: Boolean
        get() = sp.getBoolean("evening", true)
        set(v) = sp.edit().putBoolean("evening", v).apply()

    var eveningHour: Int
        get() = sp.getInt("eveningHour", 21)
        set(v) = sp.edit().putInt("eveningHour", v).apply()

    var morningHour: Int
        get() = sp.getInt("morningHour", 7)
        set(v) = sp.edit().putInt("morningHour", v).apply()

    var lastFreezeCheckDay: Long
        get() = sp.getLong("lastFreezeCheck", -1)
        set(v) = sp.edit().putLong("lastFreezeCheck", v).apply()

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()

    var whyStatement: String
        get() = sp.getString("why", "") ?: ""
        set(v) = sp.edit().putString("why", v).apply()

    var lastCelebratedLevel: Int
        get() = sp.getInt("lastLevel", 1)
        set(v) = sp.edit().putInt("lastLevel", v).apply()

    var widgetHintHidden: Boolean
        get() = sp.getBoolean("widgetHint", false)
        set(v) = sp.edit().putBoolean("widgetHint", v).apply()

    fun observeChanges(): Flow<Unit> = callbackFlow {
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
        sp.registerOnSharedPreferenceChangeListener(l)
        trySend(Unit)
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(l) }
    }
}
