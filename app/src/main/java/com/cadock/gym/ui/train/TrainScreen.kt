package com.cadock.gym.ui.train

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import com.cadock.gym.data.db.RoutineItemEntity
import com.cadock.gym.data.db.RoutineWithItems
import com.cadock.gym.ui.theme.Danger
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.cadock.gym.data.FinishSummary
import com.cadock.gym.data.db.ExerciseHistory
import com.cadock.gym.data.db.LoadMode
import com.cadock.gym.data.db.SessionExerciseWithSets
import com.cadock.gym.data.db.SessionFull
import com.cadock.gym.data.db.SetEntity
import com.cadock.gym.data.db.Units
import com.cadock.gym.ui.Stats
import com.cadock.gym.ui.components.BigButton
import com.cadock.gym.ui.components.CardTag
import com.cadock.gym.ui.components.SelectChip
import com.cadock.gym.data.catalog.MovementPattern
import com.cadock.gym.data.catalog.SubstituteRanker
import com.cadock.gym.data.catalog.mechanicOf
import com.cadock.gym.data.catalog.movementPattern
import com.cadock.gym.ui.components.BorderedBox
import com.cadock.gym.ui.components.ConfirmDialog
import com.cadock.gym.ui.components.ExerciseAnimator
import com.cadock.gym.ui.components.ExerciseBrowser
import com.cadock.gym.ui.components.ExerciseDetail
import com.cadock.gym.ui.components.GymCard
import com.cadock.gym.ui.components.LetterBadge
import com.cadock.gym.ui.components.LocalContainer
import com.cadock.gym.ui.components.NumberInputDialog
import com.cadock.gym.ui.components.SecondaryButton
import com.cadock.gym.ui.components.Stepper
import com.cadock.gym.ui.components.fmtDuration
import com.cadock.gym.ui.components.fmtKg
import com.cadock.gym.ui.components.fmtRange
import com.cadock.gym.ui.gymViewModel
import com.cadock.gym.ui.theme.Amber
import com.cadock.gym.ui.theme.Bg
import com.cadock.gym.ui.theme.Card2
import com.cadock.gym.ui.theme.Emerald
import com.cadock.gym.ui.theme.Ink
import com.cadock.gym.ui.theme.Line
import com.cadock.gym.ui.theme.Muted
import com.cadock.gym.ui.theme.PinYellow
import com.cadock.gym.ui.theme.Sky
import com.cadock.gym.ui.theme.Soft
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrainScreen(onCreateRoutine: () -> Unit, onOpenRoutine: (Long) -> Unit, onOpenCalendar: () -> Unit) {
    val vm = gymViewModel { TrainViewModel(it) }
    val active by vm.active.collectAsState()
    val finish by vm.finish.collectAsState()

    when {
        !active.loaded -> Box(Modifier.fillMaxSize())
        active.session != null -> ActiveWorkout(vm, active.session!!)
        else -> RoutinePicker(vm, onCreateRoutine, onOpenRoutine, onOpenCalendar)
    }
    finish?.let { FinishDialog(it, onClose = { vm.finish.value = null }, onCalendar = { vm.finish.value = null; onOpenCalendar() }) }
}

// ───────────────────────── Escolha da ficha ─────────────────────────

@Composable
private fun RoutinePicker(vm: TrainViewModel, onCreateRoutine: () -> Unit, onOpenRoutine: (Long) -> Unit, onOpenCalendar: () -> Unit) {
    val routines by vm.routines.collectAsState()
    val done by vm.done.collectAsState()
    val ctx = LocalContext.current
    val container = LocalContainer.current
    var pendingStart by remember { mutableStateOf<Long?>(null) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingStart?.let(vm::start); pendingStart = null
    }
    fun start(id: Long) {
        val needs = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs && !container.settings.notificationAsked) {
            container.settings.notificationAsked = true
            pendingStart = id
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else vm.start(id)
    }

    val next = Stats.suggestNext(routines, done)
    val streak = Stats.weeklyStreak(done)
    val df = remember { SimpleDateFormat("dd 'de' MMM", Locale("pt", "BR")) }
    val catalog by container.repo.catalog.collectAsState()
    var confirmDelete by remember { mutableStateOf<RoutineWithItems?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(Date()), color = Muted, fontSize = 14.sp)
                    Text("Bora treinar", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Row(Modifier.clickable(onClick = onOpenCalendar).padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalFireDepartment, null, tint = Emerald, modifier = Modifier.size(16.dp))
                        Text(" $streak " + if (streak == 1) "semana seguida" else "semanas seguidas", color = Muted, fontSize = 13.sp)
                    }
                }
                if (routines.isNotEmpty()) BigButton("Nova ficha", icon = Icons.Default.Add, height = 44, onClick = onCreateRoutine)
            }
        }
        if (routines.isEmpty()) {
            item {
                GymCard(Modifier.fillMaxWidth().padding(top = 24.dp), borderColor = Emerald.copy(alpha = 0.5f)) {
                    Icon(Icons.Default.Bolt, null, tint = Emerald, modifier = Modifier.size(40.dp).align(Alignment.CenterHorizontally))
                    Text(
                        "Nenhuma ficha ainda", fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center,
                    )
                    Text(
                        "Monte sua ficha A, B, C… escolhendo os exercícios no catálogo visual.",
                        color = Muted, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp), textAlign = TextAlign.Center,
                    )
                    BigButton("+ Criar Minha Primeira Ficha", Modifier.fillMaxWidth(), height = 58, onClick = onCreateRoutine)
                }
            }
        }
        itemsIndexed(routines, key = { _, r -> r.routine.id }) { index, r ->
            val isNext = next?.routine?.id == r.routine.id
            val last = done.firstOrNull { it.session.routineId == r.routine.id }
            var expanded by rememberSaveable(r.routine.id) { mutableStateOf(false) }
            val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
            GymCard(Modifier.fillMaxWidth(), borderColor = if (isNext) Emerald.copy(alpha = 0.6f) else Line) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { expanded = !expanded },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LetterBadge(r.routine.letter, r.routine.color, 56, 26)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        if (isNext) Text("PRÓXIMO SUGERIDO", color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(r.routine.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${r.items.size} exercício${if (r.items.size == 1) "" else "s"} · " + (last?.session?.finishedAt?.let { "último: " + df.format(Date(it)) } ?: "ainda não feito"),
                            color = Muted, fontSize = 13.sp,
                        )
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(Icons.Default.ExpandMore, if (expanded) "Recolher" else "Ver exercícios", tint = Soft, modifier = Modifier.rotate(arrow))
                    }
                }
                AnimatedVisibility(visible = expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(Modifier.padding(top = 10.dp)) {
                        if (r.items.isEmpty()) {
                            Text("Nenhum exercício ainda. Toque em Editar para adicionar.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
                        }
                        r.sortedItems.forEachIndexed { i, item ->
                            RoutineItemLine(i + 1, catalog[item.exerciseId]?.name ?: item.exerciseId, item)
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp).border(1.dp, Line, RoundedCornerShape(12.dp)).padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { onOpenRoutine(r.routine.id) }) {
                                Icon(Icons.Default.Edit, null, tint = Emerald, modifier = Modifier.size(18.dp))
                                Text(" Editar", color = Emerald, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { vm.moveRoutine(r.routine.id, -1) }, enabled = index > 0) {
                                Icon(Icons.Default.KeyboardArrowUp, "Subir ficha", tint = if (index > 0) Soft else Line)
                            }
                            IconButton(onClick = { vm.moveRoutine(r.routine.id, 1) }, enabled = index < routines.size - 1) {
                                Icon(Icons.Default.KeyboardArrowDown, "Descer ficha", tint = if (index < routines.size - 1) Soft else Line)
                            }
                            IconButton(onClick = { confirmDelete = r }) {
                                Icon(Icons.Default.Delete, "Excluir ficha", tint = Danger)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (isNext) {
                    BigButton("Iniciar Treino ${r.routine.letter}", Modifier.fillMaxWidth(), icon = Icons.Default.PlayArrow, enabled = r.items.isNotEmpty()) { start(r.routine.id) }
                } else {
                    SecondaryButton("Iniciar Treino ${r.routine.letter}", Modifier.fillMaxWidth(), icon = Icons.Default.PlayArrow, enabled = r.items.isNotEmpty()) { start(r.routine.id) }
                }
            }
        }
    }

    confirmDelete?.let { r ->
        ConfirmDialog(
            "Excluir ${r.routine.title}?",
            "A ficha e a lista de exercícios dela serão apagadas. Os treinos já feitos continuam no histórico.",
            "Excluir", onDismiss = { confirmDelete = null }, danger = true,
        ) { vm.deleteRoutine(r.routine.id); confirmDelete = null }
    }
}

/** Uma linha da lista de exercícios da ficha: "1. Supino reto · 3 × 8-12 reps · 20 kg" + nota fixa. */
@Composable
private fun RoutineItemLine(n: Int, name: String, item: RoutineItemEntity) {
    val mode = LoadMode.of(item.loadMode)
    val load = if (mode != LoadMode.BODYWEIGHT && item.unit == Units.REPS && item.startWeight > 0) " · ${fmtKg(item.startWeight)} kg ${mode.short}" else ""
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("$n.", color = Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(26.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.sets} × ${fmtRange(item.repMin, item.repMax)} ${Units.label(item.unit)}$load", color = Muted, fontSize = 13.sp)
            if (item.note.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PushPin, null, tint = PinYellow, modifier = Modifier.size(12.dp).rotate(45f))
                Text(" ${item.note}", color = PinYellow, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ───────────────────────── Treino ativo ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveWorkout(vm: TrainViewModel, full: SessionFull) {
    val ctx = LocalContext.current
    val lastPerf by vm.lastPerf.collectAsState()
    val settings by vm.settings.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    var viewId by remember { mutableStateOf<String?>(null) }
    var swapFor by remember { mutableStateOf<SessionExerciseWithSets?>(null) }
    var confirmFinish by remember { mutableStateOf<String?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }

    val exercises = full.sortedExercises
    val total = exercises.sumOf { it.sets.size }
    val doneCount = exercises.sumOf { sx -> sx.sets.count { it.done } }

    fun requestFinish() {
        confirmFinish = when {
            doneCount == 0 -> "Nenhuma série marcada. Descartar este treino?"
            doneCount < total -> "Ainda faltam ${total - doneCount} série${if (total - doneCount == 1) "" else "s"}. Finalizar mesmo assim?"
            else -> null
        }
        if (confirmFinish == null) vm.finishSession(ctx)
    }

    Column(Modifier.fillMaxSize()) {
        // Cabeçalho fixo
        Column(Modifier.background(Bg).padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LetterBadge(full.session.letter, full.session.color, 44, 20)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(full.session.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, null, tint = Muted, modifier = Modifier.size(14.dp))
                        Text(" ${fmtDuration((now - full.session.startedAt) / 1000)} · $doneCount/$total", color = Muted, fontSize = 13.sp)
                    }
                }
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Card2).clickable { confirmCancel = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.Close, "Cancelar treino", tint = Muted) }
                Spacer(Modifier.width(8.dp))
                BigButton("Finalizar", height = 44, icon = Icons.Default.Check) { requestFinish() }
            }
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else doneCount / total.toFloat() },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = Emerald, trackColor = Card2, gapSize = 0.dp, drawStopIndicator = {},
            )
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(exercises, key = { it.ex.id }) { sx ->
                ExerciseCard(
                    index = exercises.indexOf(sx), sx = sx, last = lastPerf[sx.ex.exerciseId], step = settings.weightStep, vm = vm,
                    onView = { viewId = sx.ex.exerciseId }, onSwap = { swapFor = sx },
                )
            }
            item { BigButton("Finalizar treino", Modifier.fillMaxWidth(), icon = Icons.Default.Check) { requestFinish() } }
        }
    }

    viewId?.let { id ->
        ModalBottomSheet(onDismissRequest = { viewId = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = com.cadock.gym.ui.theme.Card) {
            ExerciseDetail(id, compact = true)
        }
    }
    val activeExerciseIds = remember(exercises) {
        exercises.flatMap { listOf(it.ex.exerciseId, it.ex.originalExerciseId) }.toSet()
    }
    swapFor?.let { sx -> SwapSheet(sx, activeExerciseIds, vm) { swapFor = null } }
    confirmFinish?.let { msg ->
        ConfirmDialog("Finalizar treino", msg, if (doneCount == 0) "Descartar" else "Finalizar", { confirmFinish = null }, danger = doneCount == 0) {
            if (doneCount == 0) vm.cancel(ctx) else vm.finishSession(ctx)
        }
    }
    if (confirmCancel) {
        ConfirmDialog("Cancelar treino", "Descartar este treino? Nada será salvo no histórico.", "Descartar", { confirmCancel = false }, danger = true) { vm.cancel(ctx) }
    }
}

@Composable
private fun ExerciseCard(
    index: Int, sx: SessionExerciseWithSets, last: ExerciseHistory?, step: Double, vm: TrainViewModel,
    onView: () -> Unit, onSwap: () -> Unit,
) {
    val ex = sx.ex
    val container = LocalContainer.current
    val catalog by container.repo.catalog.collectAsState()
    val meta = catalog[ex.exerciseId] ?: return
    val original = if (ex.substituted) catalog[ex.originalExerciseId] else null
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val mode = LoadMode.of(ex.loadMode)
    val showWeight = ex.unit == Units.REPS && mode != LoadMode.BODYWEIGHT
    val unitLabel = Units.label(ex.unit)
    val sets = sx.sortedSets
    val allDone = sets.isNotEmpty() && sets.all { it.done }
    val lastDone = last?.doneSets.orEmpty()
    // Só sugere subir a carga se a última vez fez TODAS as séries planejadas no topo da faixa
    val progress = ex.unit == Units.REPS && last != null && last.validSets.isNotEmpty() &&
        last.validSets.size >= last.ex.plannedSets.coerceAtLeast(1) && last.validSets.all { it.reps >= ex.repMax }
    var editWeight by remember { mutableStateOf<SetEntity?>(null) }
    var editReps by remember { mutableStateOf<SetEntity?>(null) }
    // Exercício concluído fica recolhido numa linha só (toque para reabrir)
    var expanded by remember(ex.id) { mutableStateOf(false) }

    if (allDone && !expanded) {
        val best = sets.filter { !it.warmup }.maxByOrNull { it.weight }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Emerald.copy(alpha = 0.08f))
                .border(1.dp, Emerald.copy(alpha = 0.4f), RoundedCornerShape(18.dp)).clickable { expanded = true }.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExerciseAnimator(meta, Modifier.size(44.dp), showControls = false, cornerRadius = 10)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(ex.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${sets.count { !it.warmup }} séries" + (best?.let { " · " + (if (showWeight) "${fmtKg(it.weight)} kg × " else "") + "${it.reps} $unitLabel" } ?: ""),
                    color = Muted, fontSize = 12.sp,
                )
            }
            Icon(Icons.Default.Check, "Concluído", tint = Emerald)
        }
        return
    }

    GymCard(Modifier.fillMaxWidth(), borderColor = if (allDone) Emerald.copy(alpha = 0.5f) else Line, padding = PaddingValues(12.dp)) {
        Row {
            ExerciseAnimator(meta, Modifier.size(76.dp).clickable(onClick = onView), showControls = false)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ex.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp, modifier = Modifier.clickable { if (allDone) expanded = false })
                Text(
                    "${sets.count { !it.warmup }} × ${fmtRange(ex.repMin, ex.repMax)} $unitLabel" +
                        (if (ex.restSec > 0) " · ${ex.restSec}s descanso" else ""),
                    color = Muted, fontSize = 13.sp,
                )
                original?.let { Text("Hoje no lugar de: ${it.name}", color = Amber, fontSize = 12.sp) }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniAction("Execução", Icons.Default.Visibility, Soft, onView)
                    MiniAction("Máquina ocupada", Icons.Default.SwapHoriz, Amber, onSwap)
                }
            }
        }

        if (progress) ProgressBadge(showWeight, step) { vm.bump(ex.id) }

        if (ex.note.isNotBlank()) {
            Row(
                Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(PinYellow.copy(alpha = 0.10f)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.PushPin, null, tint = PinYellow, modifier = Modifier.size(16.dp).rotate(45f))
                Text("  ${ex.note}", color = PinYellow, fontSize = 14.sp)
            }
        }

        // Cabeçalho das séries
        Row(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("SÉR.", Modifier.width(36.dp), color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
            Text(if (showWeight) "KG ${mode.short.uppercase()}" else "", Modifier.weight(1f), color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
            Text(unitLabel.uppercase(), Modifier.weight(1f), color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.width(56.dp))
        }

        var workIdx = 0
        sets.forEachIndexed { i, s ->
            if (!s.warmup) workIdx++
            val ls = lastDone.getOrNull(i)
            Column(
                Modifier.padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (s.done) Emerald.copy(alpha = 0.10f) else Color.Transparent).padding(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier.width(32.dp).height(50.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (s.warmup) Sky.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { vm.toggleWarmup(s) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (s.warmup) "AQ" else "$workIdx", color = if (s.warmup) Sky else Soft, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    if (showWeight) {
                        Stepper(
                            fmtKg(s.weight),
                            onMinus = { vm.updateSet(s.copy(weight = maxOf(0.0, com.cadock.gym.data.GymRepository.round2(s.weight - step)))) },
                            onPlus = { vm.updateSet(s.copy(weight = com.cadock.gym.data.GymRepository.round2(s.weight + step))) },
                            onValueClick = { editWeight = s },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Text(if (ex.unit == Units.REPS) "peso corporal" else "", Modifier.weight(1f), color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                    Stepper(
                        "${s.reps}",
                        onMinus = { vm.updateSet(s.copy(reps = maxOf(0, s.reps - 1))) },
                        onPlus = { vm.updateSet(s.copy(reps = s.reps + 1)) },
                        onValueClick = { editReps = s },
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier.size(50.dp).clip(RoundedCornerShape(14.dp))
                            .background(if (s.done) Emerald else Card2)
                            .border(2.dp, if (s.done) Emerald else Line, RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                vm.toggleDone(ctx, ex, s)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Check, if (s.done) "Desmarcar série" else "Concluir série", tint = if (s.done) Ink else Muted, modifier = Modifier.size(28.dp))
                    }
                }
                val showTotal = showWeight && mode in listOf(LoadMode.PER_SIDE_BAR, LoadMode.PER_SIDE, LoadMode.PER_DUMBBELL)
                if (s.warmup || ls != null || showTotal) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 1.dp)) {
                    Text(
                        when {
                            s.warmup -> "Aquecimento · fora dos recordes"
                            ls != null -> "Último: " + (if (showWeight) "${fmtKg(ls.weight)} kg × " else "") + ls.reps + (if (ex.unit != Units.REPS) " $unitLabel" else "")
                            else -> ""
                        },
                        color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f),
                    )
                    if (showTotal) {
                        Text("= ${fmtKg(mode.total(s.weight, ex.barWeight))} kg total", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            MiniAction("Série", Icons.Default.Add, Soft) { vm.addSet(ex.id, false) }
            MiniAction("Aquecimento", Icons.Default.Bolt, Sky) { vm.addSet(ex.id, true) }
            Spacer(Modifier.weight(1f))
            if (sets.size > 1) MiniAction("Remover", Icons.Default.Remove, Muted) { vm.removeLastSet(ex.id) }
        }
    }

    editWeight?.let { s ->
        NumberInputDialog("Carga (kg ${mode.short})", fmtKg(s.weight), decimal = true, onDismiss = { editWeight = null }) {
            vm.updateSet(s.copy(weight = com.cadock.gym.data.GymRepository.round2(it.coerceAtLeast(0.0))))
        }
    }
    editReps?.let { s ->
        NumberInputDialog(unitLabel.replaceFirstChar { it.uppercase() }, "${s.reps}", decimal = false, onDismiss = { editReps = null }) {
            vm.updateSet(s.copy(reps = it.toInt().coerceAtLeast(0)))
        }
    }
}

/** Ação discreta em formato de pílula (sem competir com os botões de série). */
@Composable
private fun MiniAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.height(36.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.10f)).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Text(" $label", color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Selo "Meta batida!" com brilho pulsando suavemente. */
@Composable
private fun ProgressBadge(showWeight: Boolean, step: Double, onBump: () -> Unit) {
    val t = rememberInfiniteTransition(label = "glow")
    val glow by t.animateFloat(0.10f, 0.28f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "a")
    val scale by t.animateFloat(1f, 1.015f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "s")
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().scale(scale).clip(RoundedCornerShape(16.dp))
            .background(Emerald.copy(alpha = glow)).border(1.dp, Emerald.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.LocalFireDepartment, null, tint = Emerald, modifier = Modifier.size(24.dp))
        Text("  Meta batida! Hora de subir a carga hoje", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (showWeight) {
            Text(
                "+${fmtKg(step)}kg", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Emerald).clickable(onClick = onBump).padding(horizontal = 10.dp, vertical = 7.dp),
            )
        }
    }
}

// ───────────────────────── Máquina ocupada ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwapSheet(
    sx: SessionExerciseWithSets,
    activeExerciseIds: Set<String>,
    vm: TrainViewModel,
    onDismiss: () -> Unit,
) {
    val catalog by LocalContainer.current.repo.catalog.collectAsState()
    val original = catalog[sx.ex.originalExerciseId]
    // O movimento a substituir é o da ficha (mesmo se já houve troca hoje)
    val busy = original ?: catalog[sx.ex.exerciseId]
    val pattern = remember(busy?.id) { busy?.let(::movementPattern) ?: MovementPattern.OTHER }
    val mechanic = remember(busy?.id) { busy?.let { mechanicOf(it, pattern) } ?: "compound" }
    var directOnly by rememberSaveable { mutableStateOf(true) }
    val mechanicLabel = if (mechanic == "isolation") "isolado" else "composto"
    val blockedIds = remember(activeExerciseIds, sx.ex.exerciseId, busy?.id) {
        activeExerciseIds + setOfNotNull(sx.ex.exerciseId, busy?.id)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = com.cadock.gym.ui.theme.Card) {
        ExerciseBrowser(
            initialGroup = busy?.muscleGroup?.takeIf { it != "Outros" },
            excludeIds = blockedIds,
            onSelect = { vm.substitute(sx.ex.id, it.id); onDismiss() },
            showGroupChips = !directOnly,
            rankKey = directOnly to blockedIds,
            rank = if (directOnly && busy != null) { list ->
                SubstituteRanker.rank(busy, list, excludeIds = blockedIds).map { (e, tier) ->
                    e to when (tier) {
                        SubstituteRanker.DIRECT_PRIORITY -> CardTag("Equivalente direto", Emerald)
                        else -> CardTag("Mesmo movimento · ${e.equipment}", Sky)
                    }
                }
            } else null,
            emptyText = if (directOnly) "Nenhum equivalente direto disponível. Toque em \"Todos do músculo\"." else null,
            header = {
                Text("Máquina ocupada", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                BorderedBox(Amber, Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Trocando ${sx.ex.name} só hoje. A ficha original não muda; a carga de hoje fica no histórico do substituto.", fontSize = 14.sp)
                        if (pattern != MovementPattern.OTHER) {
                            Text("Movimento: ${pattern.label} · $mechanicLabel", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                        if (sx.ex.substituted && original != null) {
                            SecondaryButton("Voltar para ${original.name}", Modifier.fillMaxWidth().padding(top = 8.dp), icon = Icons.Default.Undo) {
                                vm.substitute(sx.ex.id, sx.ex.originalExerciseId); onDismiss()
                            }
                        }
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip("Equivalentes diretos", directOnly) { directOnly = true }
                    SelectChip("Todos do músculo", !directOnly) { directOnly = false }
                }
            },
        )
    }
}

// ───────────────────────── Resumo final ─────────────────────────

private val Coral = Color(0xFFF97316)

/** Avaliação do treino pela % da ficha cumprida. */
private enum class Verdict(val color: Color, val icon: androidx.compose.ui.graphics.vector.ImageVector, val phrases: List<Pair<String, String>>) {
    COMPLETE(
        Emerald, Icons.Default.EmojiEvents,
        listOf(
            "Treino pago sem migué!" to "100% da ficha esmagada. Hoje a barriga sentiu!",
            "Missão cumprida!" to "Nenhum exercício ficou pra trás. Consistência absurda.",
            "Respeita o processo!" to "Ficha zerada com sucesso. Agora é água, proteína e descanso.",
        ),
    ),
    ALMOST(
        Amber, Icons.Default.WarningAmber,
        listOf(
            "Quase lá, mas fugiu do finalzinho, né?" to "Treinou bem, só faltou honrar os últimos exercícios.",
            "Faltou pouco pra zerar!" to "Deixou exercício na mesa hoje. Na próxima não pula!",
        ),
    ),
    SOFT(
        Coral, Icons.Default.LocalFireDepartment,
        listOf(
            "Hoje você malhou fofo, parabéns! 🧸" to "Faltou metade da ficha. Veio só passear no ar-condicionado?",
            "Treino pela metade não seca barriga!" to "O resto dos exercícios ficou pra próxima encarnação?",
            "Modo passeio ativado!" to "Com essa quantidade de séries, nem o suor apareceu direito.",
        ),
    );

    companion object {
        fun of(f: FinishSummary) = when {
            f.complete -> COMPLETE
            f.completionPct >= 70 -> ALMOST
            else -> SOFT
        }
    }
}

@Composable
private fun FinishDialog(f: FinishSummary, onClose: () -> Unit, onCalendar: () -> Unit) {
    val verdict = Verdict.of(f)
    // Sorteia a frase uma vez por treino finalizado (não muda ao recompor)
    val (title, line) = remember(f.session.id) { verdict.phrases.random() }
    Dialog(onDismissRequest = onClose) {
        GymCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp), borderColor = verdict.color.copy(alpha = 0.5f)) {
            val t = rememberInfiniteTransition(label = "pop")
            val s by t.animateFloat(0.95f, 1.08f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "s")
            Box(
                Modifier.align(Alignment.CenterHorizontally).size(84.dp).scale(if (verdict == Verdict.COMPLETE) s else 1f)
                    .clip(CircleShape).background(verdict.color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    verdict.icon, null,
                    // "Fogo apagando": chama desbotada e caída para o lado
                    tint = if (verdict == Verdict.SOFT) verdict.color.copy(alpha = 0.55f) else verdict.color,
                    modifier = Modifier.size(46.dp).rotate(if (verdict == Verdict.SOFT) -20f else 0f),
                )
            }
            Text(
                title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = verdict.color, lineHeight = 28.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = TextAlign.Center,
            )
            Text(line, color = Soft, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
            Text(
                f.session.title.ifBlank { "Treino ${f.session.letter}" }, color = Muted, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center,
            )

            // Quanto da ficha foi cumprido
            Text(
                "${f.completedSets}/${f.plannedSets} séries (${f.completionPct}% da ficha)",
                fontWeight = FontWeight.Bold, fontSize = 15.sp, color = verdict.color,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp), textAlign = TextAlign.Center,
            )
            LinearProgressIndicator(
                progress = { f.completionPct / 100f },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = verdict.color, trackColor = Card2, gapSize = 0.dp, drawStopIndicator = {},
            )

            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Tempo", fmtDuration(f.durationSec), Modifier.weight(1f))
                Stat("Volume", "${fmtKg(f.volume)} kg", Modifier.weight(1f))
                Stat("Recordes", "${f.prs.size}", Modifier.weight(1f))
            }
            f.prs.forEach { p ->
                BorderedBox(Emerald, Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        Text("🏆 ${p.name}", fontWeight = FontWeight.SemiBold)
                        Text(
                            (if (p.type == "carga") "Recorde de carga: " else "Recorde de volume: ") + "${fmtKg(p.value)} kg (antes ${fmtKg(p.prev)} kg)",
                            color = Soft, fontSize = 13.sp,
                        )
                    }
                }
            }
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Calendário", Modifier.weight(1f), onClick = onCalendar)
                BigButton("Fechar", Modifier.weight(1f), height = 48, onClick = onClose)
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Card2).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1)
        Text(label, color = Muted, fontSize = 11.sp)
    }
}
