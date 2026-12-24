package com.cadock.gym.ui.calendar

import com.cadock.gym.ui.theme.*
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadock.gym.AppContainer
import com.cadock.gym.data.db.LoadMode
import com.cadock.gym.data.db.SessionFull
import com.cadock.gym.data.db.Units
import com.cadock.gym.data.prs
import com.cadock.gym.data.volume
import com.cadock.gym.ui.Stats
import com.cadock.gym.ui.components.BigButton
import com.cadock.gym.ui.components.ConfirmDialog
import com.cadock.gym.ui.components.GymCard
import com.cadock.gym.ui.components.LetterBadge
import com.cadock.gym.ui.components.LocalContainer
import com.cadock.gym.ui.components.SecondaryButton
import com.cadock.gym.ui.components.SelectChip
import com.cadock.gym.ui.components.ToggleRow
import com.cadock.gym.ui.components.fmtDuration
import com.cadock.gym.ui.components.fmtKg
import com.cadock.gym.ui.gymViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CalendarViewModel(val c: AppContainer) : ViewModel() {
    val done = c.repo.doneSessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun delete(id: Long) = viewModelScope.launch { c.repo.deleteSession(id) }
}

private fun dayKey(ts: Long): Int = Calendar.getInstance().run { timeInMillis = ts; get(Calendar.YEAR) * 10000 + (get(Calendar.MONTH) + 1) * 100 + get(Calendar.DAY_OF_MONTH) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(onOpenSettings: () -> Unit) {
    val vm = gymViewModel { CalendarViewModel(it) }
    val done by vm.done.collectAsState()
    var month by remember { mutableStateOf(Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis) }
    var openDay by remember { mutableStateOf<Int?>(null) }
    val byDay = remember(done) { done.groupBy { dayKey(it.session.startedAt) } }
    val cal = Calendar.getInstance().apply { timeInMillis = month }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH)
    val monthSessions = done.filter { Calendar.getInstance().apply { timeInMillis = it.session.startedAt }.let { c -> c.get(Calendar.YEAR) == y && c.get(Calendar.MONTH) == m } }
    val streak = Stats.weeklyStreak(done)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.cadock.gym.ui.components.ScreenTitle("Calendário", Modifier.weight(1f))
                IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, "Backup e ajustes", tint = TextSecondary) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kpi("$streak", if (streak == 1) "semana seguida" else "semanas seguidas", Modifier.weight(1f))
                Kpi("${monthSessions.size}", if (monthSessions.size == 1) "treino no mês" else "treinos no mês", Modifier.weight(1f))
                Kpi("${Stats.thisWeek(done)}", "nesta semana", Modifier.weight(1f))
            }
        }
        item {
            GymCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { month = Calendar.getInstance().apply { timeInMillis = month; add(Calendar.MONTH, -1) }.timeInMillis }) { Icon(Icons.Default.ChevronLeft, "Mês anterior") }
                    Text(
                        SimpleDateFormat("MMMM 'de' yyyy", Locale("pt", "BR")).format(Date(month)).replaceFirstChar { it.uppercase() },
                        Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    )
                    IconButton(onClick = { month = Calendar.getInstance().apply { timeInMillis = month; add(Calendar.MONTH, 1) }.timeInMillis }) { Icon(Icons.Default.ChevronRight, "Próximo mês") }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    listOf("S", "T", "Q", "Q", "S", "S", "D").forEach { Text(it, Modifier.weight(1f), color = TextTertiary, textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
                }
                val offset = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
                val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val cells = List(offset) { 0 } + (1..days).toList()
                val today = dayKey(System.currentTimeMillis())
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { d ->
                            val key = y * 10000 + (m + 1) * 100 + d
                            val list = if (d > 0) byDay[key].orEmpty() else emptyList()
                            // Marcador circular preciso: treino = disco verde; hoje = anel fino
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).padding(3.dp).clip(CircleShape)
                                    .background(if (list.isNotEmpty()) Accent else Color.Transparent)
                                    .then(if (key == today && list.isEmpty()) Modifier.border(1.5.dp, TextPrimary, CircleShape) else Modifier)
                                    .clickable(enabled = list.isNotEmpty()) { openDay = key },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (d > 0) {
                                    Text(
                                        "$d", fontSize = 14.sp,
                                        fontWeight = if (list.isNotEmpty() || key == today) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            list.isNotEmpty() -> OnAccent
                                            key == today -> TextPrimary
                                            else -> TextSecondary
                                        },
                                    )
                                    // Mais de um treino no dia: pontinho discreto
                                    if (list.size > 1) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(4.dp).clip(CircleShape).background(OnAccent))
                                }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        item { MonthSummary(monthSessions) }
    }

    openDay?.let { key ->
        ModalBottomSheet(onDismissRequest = { openDay = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Card) {
            val list = byDay[key].orEmpty()
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
                list.firstOrNull()?.let {
                    Text(
                        SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(Date(it.session.startedAt)).replaceFirstChar { c -> c.uppercase() },
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                list.forEach { SessionSummary(it) { vm.delete(it.session.id); if (list.size <= 1) openDay = null } }
            }
        }
    }
}

@Composable
private fun Kpi(value: String, label: String, modifier: Modifier) {
    GymCard(modifier, padding = PaddingValues(12.dp)) {
        Text(value, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextSecondary, fontSize = 12.sp, lineHeight = 15.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthSummary(sessions: List<SessionFull>) {
    GymCard(Modifier.fillMaxWidth()) {
        Text("Resumo do mês", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = TextSecondary)
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Mini("${sessions.size}", if (sessions.size == 1) "treino" else "treinos", Modifier.weight(1f))
            MetricDivider()
            Mini("${sessions.map { dayKey(it.session.startedAt) }.toSet().size}", if (sessions.map { dayKey(it.session.startedAt) }.toSet().size == 1) "dia ativo" else "dias ativos", Modifier.weight(1f))
            MetricDivider()
            Mini("${sessions.sumOf { it.session.durationSec } / 60}", "min no total", Modifier.weight(1f))
        }
        HorizontalDivider(Modifier.padding(top = 12.dp), color = HairlineBorder)
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
            Text("Volume levantado", color = TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("${fmtKg(sessions.sumOf { it.volume() })} kg", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        val per = sessions.groupBy { it.session.letter }
        if (per.isNotEmpty()) FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            per.toSortedMap().forEach { (l, list) ->
                Row(Modifier.clip(RoundedCornerShape(50)).background(Card2).padding(4.dp).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LetterBadge(l, list.first().session.color, 24, 12)
                    Text("  ${list.size}×", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun Mini(value: String, label: String, modifier: Modifier) {
    Column(modifier.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun MetricDivider() = Box(Modifier.width(1.dp).height(36.dp).background(HairlineBorder))

@Composable
private fun SessionSummary(s: SessionFull, onDelete: () -> Unit) {
    val catalog by LocalContainer.current.repo.catalog.collectAsState()
    var confirm by remember { mutableStateOf(false) }
    val prs = s.session.prs()
    Column(Modifier.padding(bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterBadge(s.session.letter, s.session.color, 48, 22)
            Column(Modifier.padding(start = 12.dp)) {
                Text(s.session.title, fontWeight = FontWeight.Bold)
                Text(
                    SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(s.session.startedAt)) +
                        " · ${fmtDuration(s.session.durationSec)} · ${fmtKg(s.volume())} kg volume",
                    color = Muted, fontSize = 13.sp,
                )
            }
        }
        if (prs.isNotEmpty()) Row(
            Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Card2).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.EmojiEvents, null, tint = Warning, modifier = Modifier.size(18.dp))
            Text("  ${prs.size} recorde(s): ${prs.joinToString { it.name }}", color = TextPrimary, fontSize = 13.sp)
        }
        s.sortedExercises.forEach { sx ->
            val doneSets = sx.sortedSets.filter { it.done }
            if (doneSets.isEmpty()) return@forEach
            val mode = LoadMode.of(sx.ex.loadMode)
            val withW = sx.ex.unit == Units.REPS && mode != LoadMode.BODYWEIGHT
            Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Card2).padding(10.dp)) {
                Row {
                    Text(sx.ex.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (withW) Text("máx ${fmtKg(doneSets.filter { !it.warmup }.maxOfOrNull { it.weight } ?: 0.0)}kg", color = Muted, fontSize = 12.sp)
                }
                if (sx.ex.substituted) Text("substituiu ${catalog[sx.ex.originalExerciseId]?.name ?: sx.ex.originalExerciseId}", color = Amber, fontSize = 12.sp)
                Text(
                    doneSets.joinToString("   ") { st ->
                        (if (st.warmup) "AQ " else if (st.dropSet) "DROP " else "") + (if (withW) "${fmtKg(st.weight)}kg×" else "") + st.reps + if (sx.ex.unit != Units.REPS) " ${Units.label(sx.ex.unit)}" else ""
                    },
                    color = Soft, fontSize = 14.sp,
                )
                if (withW) Text(mode.label, color = Muted, fontSize = 11.sp)
            }
        }
        Row(Modifier.padding(top = 8.dp).clickable { confirm = true }, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Delete, null, tint = Danger, modifier = Modifier.size(14.dp))
            Text(" Excluir treino", color = Danger, fontSize = 12.sp)
        }
    }
    if (confirm) ConfirmDialog("Excluir treino", "Excluir este treino do histórico? Não dá para desfazer.", "Excluir", { confirm = false }, danger = true, onConfirm = onDelete)
    @Suppress("UNUSED_VARIABLE") val unused = Sky
}

@Composable
private fun BackupSection() {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf("") }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch { msg = runCatching { c.backup.exportJson(uri); "Backup salvo" }.getOrElse { "Erro: ${it.message}" } }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch { msg = runCatching { "Planilha salva (${c.backup.exportCsv(uri)} linhas)" }.getOrElse { "Erro: ${it.message}" } }
    }

    Text("Backup e dados", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
    GymCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        BigButton("Exportar backup (.json)", Modifier.fillMaxWidth(), icon = Icons.Default.FileDownload) { exportJson.launch("backup-gym_$stamp.json") }
        Spacer(Modifier.height(8.dp))
        SecondaryButton("Importar backup (.json)", Modifier.fillMaxWidth(), icon = Icons.Default.FileUpload) {
            importJson.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
        }
        Spacer(Modifier.height(8.dp))
        SecondaryButton("Exportar planilha (.csv)", Modifier.fillMaxWidth(), icon = Icons.Default.TableChart) { exportCsv.launch("historico-treinos_$stamp.csv") }
        if (msg.isNotEmpty()) Text(msg, color = Soft, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
        Text(
            "O backup inclui fichas, exercícios personalizados, notas fixas, apelidos, fotos e todo o histórico. A planilha usa “;” e UTF-8 com BOM para abrir direto no Excel/Google Planilhas.",
            color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp),
        )
    }
    pendingImport?.let { uri ->
        ConfirmDialog("Importar backup", "Isso SUBSTITUI todas as fichas e o histórico deste aparelho pelos dados do arquivo. Continuar?", "Importar", { pendingImport = null }, danger = true) {
            scope.launch {
                com.cadock.gym.timer.RestTimer.skip(ctx.applicationContext)
                msg = runCatching { c.backup.importJson(uri).let { "Importado ${it.routines} ficha(s), ${it.sessions} treino(s)" } }.getOrElse { "Erro: ${it.message}" }
            }
        }
    }
}

@Composable
private fun OfflineSection() {
    val c = LocalContainer.current
    val p by c.images.progress.collectAsState()
    val settings by c.settings.state.collectAsState()
    LaunchedEffect(Unit) { c.images.refreshCount(c.db.exercises().getAll()) }
    Text("Imagens offline", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
    GymCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("Imagens salvas no aparelho: ${p.done}/${p.total}" + if (p.failed > 0) " · ${p.failed} falharam" else "", fontSize = 14.sp)
        LinearProgressIndicator(
            progress = { if (p.total == 0) 0f else p.done / p.total.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = Emerald, trackColor = Card2, gapSize = 0.dp, drawStopIndicator = {},
        )
        Spacer(Modifier.height(10.dp))
        BigButton(
            if (p.running) "Baixando…" else if (p.total > 0 && p.done >= p.total) "Tudo baixado" else "Baixar todas as imagens agora",
            Modifier.fillMaxWidth(), icon = Icons.Default.CloudDownload, enabled = !p.running && p.done < p.total,
        ) { c.maybeAutoDownload(force = true) }
        ToggleRow("Baixar automaticamente quando houver internet", settings.autoDownload) { v -> c.settings.update { it.copy(autoDownload = v) }; if (v) c.maybeAutoDownload() }
        ToggleRow("Somente no Wi-Fi", settings.wifiOnly, Icons.Default.Wifi) { v -> c.settings.update { it.copy(wifiOnly = v) } }
        Text(
            "Primeiro baixa as imagens dos exercícios das suas fichas. Se você abrir um exercício ainda não baixado, ele é baixado na hora. Com tudo salvo, a busca visual funciona sem internet na academia.",
            color = Muted, fontSize = 12.sp,
        )
    }
}

@Composable
private fun SettingsSection() {
    val c = LocalContainer.current
    val s by c.settings.state.collectAsState()
    Text("Ajustes", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
    GymCard(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp)) {
        Text("Incremento dos botões de carga", color = Soft, fontSize = 14.sp)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.5, 1.0).forEach { v -> SelectChip("${fmtKg(v)} kg", s.weightStep == v, Emerald) { c.settings.update { it.copy(weightStep = v) } } }
        }
        Spacer(Modifier.height(8.dp))
        ToggleRow("Som ao fim do descanso", s.sound, Icons.Default.VolumeUp) { v -> c.settings.update { it.copy(sound = v) } }
        ToggleRow("Vibrar ao fim do descanso", s.vibrate, Icons.Default.Vibration) { v -> c.settings.update { it.copy(vibrate = v) } }
        Text("Velocidade da animação", color = Soft, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(500L to "Rápida", 750L to "Normal", 1100L to "Lenta").forEach { (v, l) ->
                SelectChip(l, s.animMs == v, Emerald) { c.settings.update { it.copy(animMs = v) } }
            }
        }
        Text("Seus dados ficam só neste aparelho (Room/SQLite). Faça backup de vez em quando.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Suppress("unused")
private val keepBox: @Composable () -> Unit = { Box(Modifier) }

/** Backup, imagens offline e ajustes — fora do calendário para não poluir a tela. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.clickable(onClick = onBack).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ArrowBack, null, tint = Soft)
                Text("  Calendário", color = Soft)
            }
        }
        item { Text("Backup e ajustes", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold) }
        item { Column { BackupSection() } }
        item { Column { OfflineSection() } }
        item { Column { SettingsSection() } }
    }
}
