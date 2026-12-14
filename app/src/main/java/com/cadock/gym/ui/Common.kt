package com.cadock.gym.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cadock.gym.AppContainer
import com.cadock.gym.data.db.RoutineWithItems
import com.cadock.gym.data.db.SessionFull
import com.cadock.gym.ui.components.LocalContainer
import java.util.Calendar

@Composable
inline fun <reified VM : ViewModel> gymViewModel(key: String? = null, crossinline create: (AppContainer) -> VM): VM {
    val c = LocalContainer.current
    return viewModel(key = key, factory = viewModelFactory { initializer { create(c) } })
}

object Stats {
    fun mondayOf(ts: Long): Long = Calendar.getInstance().run {
        timeInMillis = ts
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        val dow = (get(Calendar.DAY_OF_WEEK) + 5) % 7 // segunda = 0
        add(Calendar.DAY_OF_YEAR, -dow)
        timeInMillis
    }

    private fun prevWeek(ts: Long) = Calendar.getInstance().run { timeInMillis = ts; add(Calendar.DAY_OF_YEAR, -7); timeInMillis }

    /** Semanas consecutivas com ao menos 1 treino (a semana atual sem treino ainda não quebra a sequência). */
    fun weeklyStreak(done: List<SessionFull>): Int {
        val weeks = done.map { mondayOf(it.session.finishedAt ?: it.session.startedAt) }.toSet()
        var w = mondayOf(System.currentTimeMillis())
        if (w !in weeks) w = prevWeek(w)
        var n = 0
        while (w in weeks) { n++; w = prevWeek(w) }
        return n
    }

    fun thisWeek(done: List<SessionFull>): Int {
        val m = mondayOf(System.currentTimeMillis())
        return done.count { (it.session.finishedAt ?: 0) >= m }
    }

    fun suggestNext(routines: List<RoutineWithItems>, done: List<SessionFull>): RoutineWithItems? {
        // Ficha sem exercícios não pode ser sugerida (o botão Iniciar fica desabilitado)
        val usable = routines.filter { it.items.isNotEmpty() }
        if (usable.isEmpty()) return null
        val last = done.firstOrNull() ?: return usable.first()
        val i = routines.indexOfFirst { it.routine.id == last.session.routineId }
        if (i == -1) return usable.first()
        // Próxima ficha com exercícios depois da última feita, dando a volta na lista
        return (1..routines.size).map { routines[(i + it) % routines.size] }.first { it.items.isNotEmpty() }
    }
}
