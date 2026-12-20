package com.cadock.gym.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadock.gym.data.db.ExerciseHistory
import com.cadock.gym.data.db.Units
import com.cadock.gym.ui.theme.Amber
import com.cadock.gym.ui.theme.Card
import com.cadock.gym.ui.theme.Card2
import com.cadock.gym.ui.theme.Emerald
import com.cadock.gym.ui.theme.Muted
import com.cadock.gym.ui.theme.Soft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class HistoryData(val best: Double?, val bestVolume: Double?, val sessions: List<ExerciseHistory>)

/**
 * Histórico rápido de um exercício: recorde de carga, maior volume numa sessão
 * e as últimas 8 sessões (mais recente primeiro). Cargas em kg totais (lados × 2 + barra).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseHistorySheet(exerciseId: String, onDismiss: () -> Unit) {
    val repo = LocalContainer.current.repo
    val catalog by repo.catalog.collectAsState()
    val name = catalog[exerciseId]?.name ?: exerciseId
    var data by remember(exerciseId) { mutableStateOf<HistoryData?>(null) }
    LaunchedEffect(exerciseId) {
        data = HistoryData(repo.bestWeight(exerciseId), repo.bestVolume(exerciseId), repo.history(exerciseId, limit = 8))
    }
    val df = remember { SimpleDateFormat("EEE, dd 'de' MMM yyyy", Locale("pt", "BR")) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Card) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Histórico", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(name, fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp)
            }
            val d = data
            if (d == null) {
                item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Emerald) } }
                return@LazyColumn
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HistoryStat("Recorde de carga", d.best?.let { "${fmtKg(it)} kg" } ?: "—", Modifier.weight(1f))
                    HistoryStat("Maior volume (sessão)", d.bestVolume?.let { "${fmtKg(it)} kg" } ?: "—", Modifier.weight(1f))
                }
            }
            if (d.sessions.isEmpty()) {
                item { Text("Nenhum treino finalizado com este exercício ainda.", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
            } else {
                item { Text(if (d.sessions.size == 1) "Última sessão" else "Últimas ${d.sessions.size} sessões", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
                items(d.sessions, key = { it.ex.id }) { h -> SessionRow(h, df.format(Date(h.finishedAt))) }
            }
        }
    }
}

@Composable
private fun HistoryStat(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Card2).padding(12.dp)) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Emerald)
        Text(label, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun SessionRow(h: ExerciseHistory, date: String) {
    val isReps = h.ex.unit == Units.REPS
    val unit = Units.label(h.ex.unit)
    val done = h.doneSets
    val work = done.count { !it.warmup && !it.dropSet }
    val drops = done.count { it.dropSet }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card2).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(date.replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                "$work ${if (work == 1) "série" else "séries"}" + if (drops > 0) " + $drops drop" else "",
                color = Muted, fontSize = 12.sp,
            )
        }
        Text(
            done.joinToString("  ·  ") { s ->
                val tag = when {
                    s.warmup -> "AQ "
                    s.dropSet -> "DROP "
                    else -> ""
                }
                tag + (if (isReps) "${fmtKg(h.ex.totalLoad(s))}×${s.reps}" else "${s.reps} $unit")
            },
            color = Soft, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp),
        )
        if (isReps) Text("kg totais × repetições", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
        if (h.ex.substituted) Text("Feito no lugar de outro exercício (máquina ocupada)", color = Amber, fontSize = 11.sp)
    }
}
