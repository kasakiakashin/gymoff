package com.cadock.gym.ui.train

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadock.gym.AppContainer
import com.cadock.gym.data.FinishSummary
import com.cadock.gym.data.db.ExerciseHistory
import com.cadock.gym.data.db.SessionExerciseEntity
import com.cadock.gym.data.db.SessionFull
import com.cadock.gym.data.db.SetEntity
import com.cadock.gym.timer.RestTimer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActiveState(val loaded: Boolean = false, val session: SessionFull? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class TrainViewModel(private val c: AppContainer) : ViewModel() {
    private val repo = c.repo
    val settings = c.settings.state

    val routines = repo.routines.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val done = repo.doneSessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val active: StateFlow<ActiveState> = repo.activeSession.map { ActiveState(true, it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ActiveState())

    /** Último desempenho por exercício (para "Último: 7,5 kg × 10" e o alerta de progressão). */
    val lastPerf: StateFlow<Map<String, ExerciseHistory?>> = active
        .map { s -> s.session?.let { it.session.id to it.exercises.map { e -> e.ex.exerciseId }.toSet() } }
        .distinctUntilChanged()
        .mapLatest { p -> p?.let { (sid, ids) -> ids.associateWith { repo.history(it, sid, 1).firstOrNull() } } ?: emptyMap() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Recorde histórico de carga (total real, kg) por exercício, sem contar o treino atual. */
    val records: StateFlow<Map<String, Double?>> = active
        .map { s -> s.session?.let { it.session.id to it.exercises.map { e -> e.ex.exerciseId }.toSet() } }
        .distinctUntilChanged()
        .mapLatest { p -> p?.let { (sid, ids) -> ids.associateWith { repo.bestWeight(it, sid) } } ?: emptyMap() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val finish = MutableStateFlow<FinishSummary?>(null)

    fun start(routineId: Long) = viewModelScope.launch { repo.startSession(routineId) }
    fun moveRoutine(id: Long, delta: Int) = viewModelScope.launch { repo.moveRoutine(id, delta) }
    fun deleteRoutine(id: Long) = viewModelScope.launch { repo.deleteRoutine(id) }

    fun updateSet(s: SetEntity) = viewModelScope.launch { repo.updateSet(s) }

    fun toggleDone(context: Context, ex: SessionExerciseEntity, s: SetEntity) = viewModelScope.launch {
        if (!s.done) {
            repo.updateSet(s.copy(done = true, doneAt = System.currentTimeMillis()))
            // Copia a carga para as próximas séries de trabalho ainda zeradas (menos toques)
            val sets = active.value.session?.exercises?.firstOrNull { it.ex.id == ex.id }?.sortedSets.orEmpty()
            if (!s.warmup && !s.dropSet && s.weight > 0) {
                sets.filter { it.position > s.position && !it.done && !it.warmup && !it.dropSet && it.weight == 0.0 }
                    .forEach { repo.updateSet(it.copy(weight = s.weight)) }
            }
            // Drop-set é feito sem descanso: se a próxima série é um drop pendente, o cronômetro espera o drop terminar
            val next = sets.firstOrNull { it.position > s.position }
            val dropComing = next != null && next.dropSet && !next.done
            if (ex.restSec > 0 && !dropComing) RestTimer.start(context.applicationContext, ex.restSec, ex.name)
        } else {
            repo.updateSet(s.copy(done = false, doneAt = null))
        }
    }

    fun toggleWarmup(s: SetEntity) = updateSet(s.copy(warmup = !s.warmup))
    fun addSet(exId: Long, warmup: Boolean) = viewModelScope.launch { repo.addSet(exId, warmup) }
    fun addDropSet(context: Context, ex: SessionExerciseEntity) = viewModelScope.launch {
        repo.addDropSet(ex.id)
        // Decidiu fazer o drop depois de concluir a série: o descanso dela é cancelado (drop é sem descanso)
        val t = RestTimer.state.value
        if (t != null && !t.finished && t.label == ex.name) RestTimer.skip(context.applicationContext)
    }
    fun removeLastSet(exId: Long) = viewModelScope.launch { repo.removeLastSet(exId) }
    fun bump(exId: Long) = viewModelScope.launch { repo.bumpWeights(exId, c.settings.current.weightStep) }
    fun substitute(sessionExId: Long, newExerciseId: String) = viewModelScope.launch { repo.substitute(sessionExId, newExerciseId) }

    fun finishSession(context: Context) = viewModelScope.launch {
        val id = active.value.session?.session?.id ?: return@launch
        RestTimer.skip(context.applicationContext)
        finish.value = repo.finishSession(id)
    }

    fun cancel(context: Context) = viewModelScope.launch {
        val id = active.value.session?.session?.id ?: return@launch
        RestTimer.skip(context.applicationContext)
        repo.cancelSession(id)
    }
}
