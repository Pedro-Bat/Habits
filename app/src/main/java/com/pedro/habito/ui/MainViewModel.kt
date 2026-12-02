package com.pedro.habito.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pedro.habito.data.CheckResult
import com.pedro.habito.data.Checkin
import com.pedro.habito.data.Habit
import com.pedro.habito.data.Repository
import com.pedro.habito.domain.Achievement
import com.pedro.habito.domain.Days
import com.pedro.habito.domain.HabitStats
import com.pedro.habito.domain.StatsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitUi(val habit: Habit, val stats: HabitStats, val checkins: Map<Long, Checkin>)

data class Profile(val xp: Int, val chests: Int, val why: String)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repository.get(app)
    private val today = MutableStateFlow(Days.today())

    val habits: StateFlow<List<HabitUi>> = combine(repo.dao.observeActive(), repo.dao.observeCheckins(), today) { hs, cs, t ->
        val byHabit = cs.groupBy { it.habitId }
        hs.map { h ->
            val m = byHabit[h.id].orEmpty().associateBy { it.day }
            HabitUi(h, StatsCalculator.compute(h, m, t), m)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allCheckins: StateFlow<List<Checkin>> =
        repo.dao.observeCheckins().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profile: StateFlow<Profile> = repo.prefs.observeChanges().map {
        Profile(repo.prefs.xp, repo.prefs.chestsOpened, repo.prefs.whyStatement)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Profile(0, 0, ""))

    val achievements: StateFlow<Map<Achievement, Long>> = repo.dao.observeAchievements().map { rows ->
        rows.mapNotNull { r -> Achievement.byId(r.id)?.let { it to r.unlockedAt } }.toMap()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Resultado do último check-in para mostrar a celebração. */
    val lastResult = MutableStateFlow<CheckResult?>(null)
    val frozenNotice = MutableStateFlow<List<Habit>>(emptyList())

    fun onResume() {
        today.value = Days.today()
        viewModelScope.launch(Dispatchers.IO) {
            val saved = repo.applyFreezes()
            if (saved.isNotEmpty()) frozenNotice.value = saved
        }
    }

    fun checkIn(id: Long, mini: Boolean, day: Long = Days.today()) = viewModelScope.launch(Dispatchers.IO) {
        repo.checkIn(id, mini, day)?.let { lastResult.value = it }
    }

    fun undo(id: Long, day: Long = Days.today()) = viewModelScope.launch(Dispatchers.IO) { repo.undo(id, day) }

    val widgetHintHidden = MutableStateFlow(repo.prefs.widgetHintHidden)
    fun hideWidgetHint() { repo.prefs.widgetHintHidden = true; widgetHintHidden.value = true }

    fun saveNote(id: Long, mood: Int, note: String) = viewModelScope.launch(Dispatchers.IO) {
        repo.updateNote(id, Days.today(), mood, note)
    }

    fun save(h: Habit, onDone: (Long) -> Unit = {}) = viewModelScope.launch(Dispatchers.IO) {
        val id = repo.saveHabit(h)
        launch(Dispatchers.Main) { onDone(id) }
    }

    fun delete(h: Habit) = viewModelScope.launch(Dispatchers.IO) { repo.deleteHabit(h) }
    fun archive(h: Habit) = viewModelScope.launch(Dispatchers.IO) { repo.archive(h, true) }

    fun setWhy(text: String) { repo.prefs.whyStatement = text }
}
