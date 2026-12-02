package com.pedro.habito.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import com.pedro.habito.data.Habit
import com.pedro.habito.data.Repository
import com.pedro.habito.notify.runAsync
import com.pedro.habito.ui.HabitoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Guarda qual hábito cada widget de sequência mostra (-1 = todos). */
object WidgetConfig {
    private fun sp(c: Context) = c.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    fun habitFor(c: Context, appWidgetId: Int): Long = sp(c).getLong("streak_$appWidgetId", -1L)
    fun set(c: Context, appWidgetId: Int, habitId: Long) = sp(c).edit().putLong("streak_$appWidgetId", habitId).apply()

    /** Hábito escolhido no app antes de fixar o widget (alguns launchers abrem a tela de configuração mesmo assim). */
    fun setPending(c: Context, habitId: Long) =
        sp(c).edit().putLong("pending_habit", habitId).putLong("pending_time", System.currentTimeMillis()).apply()

    fun takePending(c: Context): Long? {
        val p = sp(c)
        val t = p.getLong("pending_time", 0)
        if (System.currentTimeMillis() - t > 120_000) return null
        val id = p.getLong("pending_habit", -1L)
        p.edit().remove("pending_time").remove("pending_habit").apply()
        return id
    }

    fun observe(c: Context, appWidgetId: Int): Flow<Long> = callbackFlow {
        val prefs = sp(c)
        val l = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "streak_$appWidgetId") trySend(habitFor(c, appWidgetId))
        }
        prefs.registerOnSharedPreferenceChangeListener(l)
        trySend(habitFor(c, appWidgetId))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(l) }
    }

    suspend fun apply(c: Context, appWidgetId: Int, habitId: Long) {
        set(c, appWidgetId, habitId)
        runCatching {
            val gid = GlanceAppWidgetManager(c).getGlanceIdBy(appWidgetId)
            StreakWidget().update(c, gid)
        }
    }
}

/** Tela que aparece ao adicionar/reconfigurar o widget de sequência. */
class StreakWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        fun choose(habitId: Long) {
            lifecycleScope.launch {
                WidgetConfig.apply(applicationContext, appWidgetId, habitId)
                setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                finish()
            }
        }

        WidgetConfig.takePending(applicationContext)?.let { pending ->
            choose(pending)
            return
        }

        setContent {
            HabitoTheme {
                var habits by remember { mutableStateOf<List<Habit>>(emptyList()) }
                LaunchedEffect(Unit) {
                    habits = withContext(Dispatchers.IO) { Repository.get(applicationContext).dao.active() }
                }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(20.dp)) {
                        Spacer(Modifier.height(24.dp))
                        Text("Qual hábito este widget mostra?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        LazyColumn {
                            item { Option("🔥", "Todos os hábitos", "Maior sequência e mapa geral") { choose(-1) } }
                            items(habits, key = { it.id }) { h -> Option(h.emoji, h.name, null) { choose(h.id) } }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun Option(emoji: String, title: String, sub: String?, onClick: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 26.sp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider()
    }
}

/** Recebe o id do widget recém-fixado pelo app e associa ao hábito escolhido. */
class WidgetPinnedReceiver : BroadcastReceiver() {
    companion object { const val EXTRA_HABIT = "habit" }

    override fun onReceive(context: Context, intent: Intent) = runAsync {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetConfig.takePending(context)
            WidgetConfig.apply(context, id, intent.getLongExtra(EXTRA_HABIT, -1L))
        }
    }
}
