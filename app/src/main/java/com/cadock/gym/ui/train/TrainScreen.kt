package com.cadock.gym.ui.train

import com.cadock.gym.ui.theme.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.HorizontalDivider
import java.util.Calendar
import kotlin.math.roundToInt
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
import androidx.compose.material.icons.filled.History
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import com.cadock.gym.ui.components.ExerciseHistorySheet
import com.cadock.gym.ui.components.FitText
import com.cadock.gym.data.GymRepository.Companion.round2
import com.cadock.gym.data.db.ExerciseEntity
import com.cadock.gym.ui.components.fmtKg
import com.cadock.gym.ui.components.fmtLoadRange
import com.cadock.gym.ui.components.fmtRange
import com.cadock.gym.ui.gymViewModel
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
    val loadedRoutines by vm.routines.collectAsState()
    val loadedDone by vm.done.collectAsState()
    val routines = loadedRoutines ?: return
    val done = loadedDone ?: return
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
    val df = remember { SimpleDateFormat("dd/MM", Locale("pt", "BR")) }
    val catalog by container.repo.catalog.collectAsState()
    var confirmDelete by remember { mutableStateOf<RoutineWithItems?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Cabeçalho editorial
        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(
                        SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR")).format(Date()),
                        color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    )
                    Text("Bora treinar", fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
                }
                if (routines.isNotEmpty()) NewRoutineButton(onCreateRoutine)
            }
        }
        item { WeekStrip(done, streak, onOpenCalendar) }
        if (routines.isEmpty()) {
            item {
                GymCard(Modifier.fillMaxWidth().padding(top = 12.dp), padding = PaddingValues(20.dp)) {
                    Icon(Icons.Outlined.FitnessCenter, null, tint = TextTertiary, modifier = Modifier.size(32.dp).align(Alignment.CenterHorizontally))
                    Text(
                        "Nenhuma ficha ainda", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = TextAlign.Center,
                    )
                    Text(
                        "Monte sua ficha A, B, C… escolhendo os exercícios no catálogo visual.",
                        color = TextSecondary, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp), textAlign = TextAlign.Center,
                    )
                    BigButton("Criar minha primeira ficha", Modifier.fillMaxWidth(), icon = Icons.Rounded.Add, onClick = onCreateRoutine)
                }
            }
        }
        itemsIndexed(routines, key = { _, r -> r.routine.id }) { index, r ->
            val isNext = next?.routine?.id == r.routine.id
            val last = done.firstOrNull { it.session.routineId == r.routine.id }
            var expanded by rememberSaveable(r.routine.id) { mutableStateOf(false) }
            val arrow by animateFloatAsState(if (expanded) 180f else 0f, tween(180, easing = FastOutSlowInEasing), label = "arrow")
            val count = "${r.items.size} exercício${if (r.items.size == 1) "" else "s"}"
            val lastTxt = last?.session?.finishedAt?.let { "último " + df.format(Date(it)) }
            GymCard(
                Modifier.fillMaxWidth().animateContentSize(tween(180, easing = FastOutSlowInEasing)),
                borderColor = if (isNext) Accent.copy(alpha = 0.35f) else Color.Transparent,
                padding = if (isNext) PaddingValues(16.dp) else PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (isNext) {
                    // Card herói: o treino do dia
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Today, null, tint = Accent, modifier = Modifier.size(14.dp))
                        Text(
                            " PRÓXIMO TREINO", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.Rounded.ExpandMore, if (expanded) "Recolher" else "Ver exercícios", tint = TextSecondary,
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable { expanded = !expanded }.padding(4.dp).rotate(arrow),
                        )
                    }
                    Row(
                        Modifier.padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).clickable { expanded = !expanded },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LetterBadge(r.routine.letter, r.routine.color, 48, 20, highlight = true)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(r.routine.title, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(count, "~${estimateMinutes(r)} min", lastTxt ?: "Novo").joinToString(" · "),
                                color = TextSecondary, fontSize = 13.sp,
                            )
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { expanded = !expanded },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LetterBadge(r.routine.letter, r.routine.color, 40, 16)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(r.routine.title, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(listOfNotNull(count, lastTxt).joinToString(" · "), color = TextSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(
                                Icons.Rounded.ExpandMore, if (expanded) "Recolher" else "Ver exercícios", tint = TextTertiary,
                                modifier = Modifier.padding(horizontal = 6.dp).size(22.dp).rotate(arrow),
                            )
                        }
                        // Play compacto: inicia com 1 toque
                        val canStart = r.items.isNotEmpty()
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(BadgeBg).border(1.dp, BadgeBorder, CircleShape)
                                .clickable(enabled = canStart) { start(r.routine.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, "Iniciar ${r.routine.title}", tint = if (canStart) TextPrimary else TextTertiary, modifier = Modifier.size(22.dp))
                        }
                    }
                }
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(120)),
                ) {
                    Column(Modifier.padding(top = 10.dp)) {
                        HorizontalDivider(color = HairlineBorder)
                        if (r.items.isEmpty()) {
                            Text("Nenhum exercício ainda. Toque em Editar para adicionar.", color = TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp))
                        }
                        Column(Modifier.padding(vertical = 4.dp)) {
                            r.sortedItems.forEachIndexed { i, item ->
                                RoutineItemLine(i + 1, catalog[item.exerciseId]?.name ?: item.exerciseId, item)
                            }
                        }
                        HorizontalDivider(color = HairlineBorder)
                        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onOpenRoutine(r.routine.id) }) {
                                Icon(Icons.Outlined.Edit, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                Text("  Editar", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { vm.moveRoutine(r.routine.id, -1) }, enabled = index > 0) {
                                Icon(Icons.Rounded.KeyboardArrowUp, "Subir ficha", tint = if (index > 0) TextSecondary else TextTertiary.copy(alpha = 0.4f))
                            }
                            IconButton(onClick = { vm.moveRoutine(r.routine.id, 1) }, enabled = index < routines.size - 1) {
                                Icon(Icons.Rounded.KeyboardArrowDown, "Descer ficha", tint = if (index < routines.size - 1) TextSecondary else TextTertiary.copy(alpha = 0.4f))
                            }
                            IconButton(onClick = { confirmDelete = r }) {
                                Icon(Icons.Outlined.Delete, "Excluir ficha", tint = Danger.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                if (isNext) {
                    Spacer(Modifier.height(14.dp))
                    BigButton(
                        "Iniciar ${r.routine.title}", Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow,
                        enabled = r.items.isNotEmpty(),
                    ) { start(r.routine.id) }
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

/** Uma linha da lista de exercícios da ficha: "1  Supino reto · 3 × 8-12 reps · 20 kg" + nota fixa. */
@Composable
private fun RoutineItemLine(n: Int, name: String, item: RoutineItemEntity) {
    val mode = LoadMode.of(item.loadMode)
    val load = if (mode != LoadMode.BODYWEIGHT && item.unit == Units.REPS && item.loadMax > 0) " · ${fmtLoadRange(item.loadMin, item.loadMax)} kg ${mode.short}" else ""
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text("$n", color = TextTertiary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.sets} × ${fmtRange(item.repMin, item.repMax)} ${Units.label(item.unit)}$load", color = TextSecondary, fontSize = 13.sp)
            if (item.note.isNotBlank()) Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.PushPin, null, tint = TextTertiary, modifier = Modifier.padding(top = 2.dp).size(12.dp))
                Text(item.note, color = TextTertiary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** Botão compacto tonal para não competir com o "Iniciar". */
@Composable
private fun NewRoutineButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.height(40.dp).clip(shape).background(Card2).border(1.dp, HairlineBorder, shape).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, null, tint = Accent, modifier = Modifier.size(18.dp))
        Text(" Nova ficha", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Faixa de consistência: os 7 dias da semana atual, dias treinados em verde, hoje com contorno. */
@Composable
private fun WeekStrip(done: List<SessionFull>, streak: Int, onOpenCalendar: () -> Unit) {
    val days = remember(done) {
        val cal = Calendar.getInstance().apply { timeInMillis = Stats.mondayOf(System.currentTimeMillis()) }
        val todayKey = dayKey(System.currentTimeMillis())
        val trainedKeys = done.map { dayKey(it.session.startedAt) }.toSet()
        (0 until 7).map {
            val k = dayKey(cal.timeInMillis)
            val d = Triple(cal.get(Calendar.DAY_OF_MONTH), k in trainedKeys, k == todayKey)
            cal.add(Calendar.DAY_OF_YEAR, 1); d
        }
    }
    val letters = listOf("S", "T", "Q", "Q", "S", "S", "D")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).clickable(onClick = onOpenCalendar)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEachIndexed { i, (day, trained, today) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(letters[i], color = if (today) TextPrimary else TextTertiary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Box(
                        Modifier.padding(top = 4.dp).size(28.dp).clip(CircleShape)
                            .background(if (trained) Accent else Color.Transparent)
                            .border(
                                if (today) 1.5.dp else 1.dp,
                                when {
                                    trained -> Accent
                                    today -> TextPrimary
                                    else -> HairlineBorder
                                },
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$day", fontSize = 12.sp, fontWeight = if (trained || today) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                trained -> OnAccent
                                today -> TextPrimary
                                else -> TextTertiary
                            },
                        )
                    }
                }
            }
        }
        Box(Modifier.padding(horizontal = 12.dp).width(1.dp).height(32.dp).background(HairlineBorder))
        Column(horizontalAlignment = Alignment.End) {
            Text("$streak sem.", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (streak > 0) TextPrimary else TextTertiary)
            Text("seguidas", fontSize = 11.sp, color = TextTertiary)
        }
    }
}

private fun dayKey(ts: Long): Int = Calendar.getInstance().run { timeInMillis = ts; get(Calendar.YEAR) * 1000 + get(Calendar.DAY_OF_YEAR) }

/** Duração aproximada só para exibição: séries × (execução + descanso) + cardio em minutos, arredondado a 5. */
private fun estimateMinutes(r: RoutineWithItems): Int {
    val sec = r.items.sumOf { item ->
        when (item.unit) {
            Units.MIN -> item.sets * item.repMax * 60
            Units.SEC -> item.sets * (item.repMax + item.restSec + 15)
            else -> item.sets * (40 + item.restSec)
        }
    }
    return ((sec / 60.0) / 5).roundToInt().coerceAtLeast(1) * 5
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
    var historyId by remember { mutableStateOf<String?>(null) }
    val records by vm.records.collectAsState()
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
        // Cabeçalho fixo compacto: fechar · ficha + tempo/contador · Finalizar, barra de 2dp colada embaixo
        val progress by animateFloatAsState(
            if (total == 0) 0f else doneCount / total.toFloat(), tween(180, easing = FastOutSlowInEasing), label = "progress",
        )
        Column(Modifier.background(Bg)) {
            Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { confirmCancel = true }) {
                    Icon(Icons.Rounded.Close, "Cancelar treino", tint = TextSecondary)
                }
                Column(Modifier.weight(1f).padding(start = 2.dp)) {
                    Text(
                        full.session.title.ifBlank { "Treino ${full.session.letter}" },
                        fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text("${fmtDuration((now - full.session.startedAt) / 1000)} · $doneCount/$total", color = TextSecondary, fontSize = 13.sp)
                }
                val shape = RoundedCornerShape(12.dp)
                Row(
                    Modifier.height(40.dp).clip(shape).background(Accent).clickable { requestFinish() }.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Check, null, tint = OnAccent, modifier = Modifier.size(18.dp))
                    Text(" Finalizar", color = OnAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(Card2)) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Accent))
            }
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(exercises, key = { it.ex.id }) { sx ->
                ExerciseCard(
                    index = exercises.indexOf(sx), sx = sx, last = lastPerf[sx.ex.exerciseId], step = settings.weightStep, vm = vm,
                    record = records[sx.ex.exerciseId], recordLoaded = records.containsKey(sx.ex.exerciseId),
                    onView = { viewId = sx.ex.exerciseId }, onSwap = { swapFor = sx }, onHistory = { historyId = sx.ex.exerciseId },
                )
            }
            item { BigButton("Finalizar treino", Modifier.fillMaxWidth().padding(top = 6.dp), icon = Icons.Rounded.Check) { requestFinish() } }
        }
    }

    viewId?.let { id ->
        ModalBottomSheet(onDismissRequest = { viewId = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = com.cadock.gym.ui.theme.Card) {
            ExerciseDetail(id, compact = true)
        }
    }
    historyId?.let { ExerciseHistorySheet(it) { historyId = null } }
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
    record: Double?, recordLoaded: Boolean,
    onView: () -> Unit, onSwap: () -> Unit, onHistory: () -> Unit,
) {
    val ex = sx.ex
    val container = LocalContainer.current
    val catalog by container.repo.catalog.collectAsState()
    // Exercício personalizado excluído no meio do treino: o card continua, só sem foto
    val meta = catalog[ex.exerciseId] ?: ExerciseEntity(id = ex.exerciseId, name = ex.name)
    val original = if (ex.substituted) catalog[ex.originalExerciseId] else null
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val mode = LoadMode.of(ex.loadMode)
    val showWeight = ex.unit == Units.REPS && mode != LoadMode.BODYWEIGHT
    val unitLabel = Units.label(ex.unit)
    val sets = sx.sortedSets
    val allDone = sets.isNotEmpty() && sets.all { it.done }
    // Só sugere subir a carga se a última vez fez TODAS as séries planejadas no topo da faixa
    // (drop-set não conta: é bônus e costuma sair com menos repetições)
    val progress = ex.unit == Units.REPS && last != null && last.ex.unit == ex.unit && last.workSets.isNotEmpty() &&
        last.workSets.size >= last.ex.plannedSets.coerceAtLeast(1) && last.workSets.all { it.reps >= ex.repMax }
    var confirmRemove by remember { mutableStateOf(false) }
    var editWeight by remember { mutableStateOf<SetEntity?>(null) }
    var editReps by remember { mutableStateOf<SetEntity?>(null) }
    // Exercício concluído fica recolhido numa linha só (toque para reabrir)
    var expanded by remember(ex.id) { mutableStateOf(false) }
    // Maior carga total feita hoje (séries válidas); passa do recorde histórico = novo recorde
    val todayBest = if (ex.unit == Units.REPS && mode != LoadMode.BODYWEIGHT)
        sets.filter { it.done && !it.warmup && it.reps > 0 }.maxOfOrNull { ex.totalLoad(it) } else null
    val newRecord = recordLoaded && record != null && todayBest != null && todayBest > record
    val shownRecord = listOfNotNull(record, todayBest).maxOrNull()?.takeIf { it > 0 }

    if (allDone && !expanded) {
        val best = sets.filter { !it.warmup }.maxWithOrNull(compareBy({ if (showWeight) it.weight else 0.0 }, { it.reps }))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExerciseAnimator(meta, Modifier.size(40.dp), showControls = false, cornerRadius = 10)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(ex.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = TextSecondary)
                Text(
                    "${sets.count { !it.warmup && !it.dropSet }} séries" + (best?.let { " · " + (if (showWeight) "${fmtKg(it.weight)} kg × " else "") + "${it.reps} $unitLabel" } ?: ""),
                    color = TextTertiary, fontSize = 12.sp,
                )
                if (newRecord) RecordBadge(compact = true)
            }
            Box(Modifier.size(28.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, "Concluído", tint = OnAccent, modifier = Modifier.size(18.dp))
            }
        }
        return
    }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card)) {
        // ── Cabeçalho do exercício ──
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 12.dp), verticalAlignment = Alignment.Top) {
            ExerciseAnimator(meta, Modifier.size(56.dp).clickable(onClick = onView), showControls = false, cornerRadius = 12)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                // Toque no nome: histórico rápido do exercício
                Text(
                    ex.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 21.sp,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onHistory),
                )
                Text(
                    "${sets.count { !it.warmup && !it.dropSet }} × ${fmtRange(ex.repMin, ex.repMax)} $unitLabel" +
                        (if (ex.restSec > 0) " · ${ex.restSec}s" else ""),
                    color = TextSecondary, fontSize = 13.sp,
                )
                if (showWeight) {
                    val parts = listOfNotNull(
                        if (ex.maxWeight > 0) "Faixa alvo: ${fmtKg(ex.minWeight)} kg – ${fmtKg(ex.maxWeight)} kg${if (mode.short.isNotBlank()) " ${mode.short}" else ""}" else null,
                        "Recorde: " + (shownRecord?.let { "${fmtKg(it)} kg" } ?: "—"),
                    )
                    Text(parts.joinToString(" • "), color = TextTertiary, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
            IconButton(onClick = onView, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Outlined.PlayCircle, "Execução", tint = TextSecondary, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = onHistory, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.History, "Ver histórico", tint = TextSecondary, modifier = Modifier.size(22.dp))
            }
        }
        Row(Modifier.padding(start = 80.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSwap).padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SwapHoriz, null, tint = Warning, modifier = Modifier.size(16.dp))
                Text(" Máquina ocupada", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            if (newRecord) {
                Spacer(Modifier.width(8.dp))
                RecordBadge()
            }
        }
        original?.let {
            Text("Hoje no lugar de: ${it.name}", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 84.dp, end = 12.dp))
        }

        Column(Modifier.padding(horizontal = 12.dp)) {
            if (progress) ProgressBadge(showWeight, step) { vm.bump(ex.id) }
            if (ex.note.isNotBlank()) PinnedNote(ex.note, Modifier.padding(top = 10.dp))
        }

        HorizontalDivider(Modifier.padding(top = 12.dp), color = HairlineBorder)

        // ── Tabela de séries ──
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ColHeader("SET", Modifier.width(28.dp))
                ColHeader("ÚLTIMO", Modifier.width(48.dp))
                if (showWeight) ColHeader(
                    if (mode.short.isBlank() || mode == LoadMode.TOTAL) "KG" else "KG ${mode.short.uppercase()}",
                    Modifier.weight(1.12f),
                )
                ColHeader(if (ex.unit == Units.REPS) "REPS" else unitLabel.uppercase(), Modifier.weight(1f))
                Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = TextTertiary, modifier = Modifier.size(14.dp))
                }
            }
            val nextPendingId = sets.firstOrNull { !it.done }?.id
            var workIdx = 0
            sets.forEach { s ->
                if (!s.warmup && !s.dropSet) workIdx++
                // "Anterior" compara série de trabalho N com a série de trabalho N da última vez
                val ls = if (s.warmup || s.dropSet) null else last?.takeIf { it.ex.unit == ex.unit }?.workSets?.getOrNull(workIdx - 1)
                val rowBg by animateColorAsState(if (s.done) DoneRow else Color.Transparent, tween(180, easing = FastOutSlowInEasing), label = "row")
                val dim = if (s.done) TextSecondary else TextPrimary
                Column(
                    Modifier
                        // Drop recuado e conectado à série anterior por uma linha fina âmbar
                        .then(if (s.dropSet) Modifier.padding(start = 12.dp).drawBehind {
                            val c = Warning.copy(alpha = 0.5f); val x = -6.dp.toPx()
                            drawLine(c, Offset(x, -4.dp.toPx()), Offset(x, size.height / 2), 1.5.dp.toPx())
                            drawLine(c, Offset(x, size.height / 2), Offset(0f, size.height / 2), 1.5.dp.toPx())
                        } else Modifier)
                        .padding(vertical = 2.dp).clip(RoundedCornerShape(10.dp)).background(rowBg).padding(vertical = 3.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier.width(28.dp).height(40.dp).clip(RoundedCornerShape(8.dp))
                                .then(if (s.dropSet) Modifier else Modifier.clickable { vm.toggleWarmup(s) }),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                s.dropSet -> SetKindBadge("D", Warning)
                                s.warmup -> SetKindBadge("W", WarmupBlue)
                                else -> Text(
                                    "$workIdx", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                    color = when {
                                        s.done -> TextTertiary
                                        s.id == nextPendingId -> Accent
                                        else -> TextSecondary
                                    },
                                )
                            }
                        }
                        FitText(
                            ls?.let {
                                // Mesma unidade dos botões ao lado, mesmo que o modo de carga tenha mudado
                                val w = if (showWeight) last?.weightIn(it, ex.loadMode, ex.barWeight) else null
                                (if (w != null) "${fmtKg(w)}×" else "") + it.reps
                            } ?: "—",
                            12.sp, FontWeight.Normal, TextTertiary, Modifier.width(48.dp),
                        )
                        if (showWeight) {
                            Stepper(
                                fmtKg(s.weight),
                                onMinus = { vm.editSet(s.id) { it.copy(weight = maxOf(0.0, round2(it.weight - step))) } },
                                onPlus = { vm.editSet(s.id) { it.copy(weight = round2(it.weight + step)) } },
                                onValueClick = { editWeight = s },
                                modifier = Modifier.weight(1.12f), valueColor = dim, buttonWidth = 28,
                            )
                        }
                        Stepper(
                            "${s.reps}",
                            onMinus = { vm.editSet(s.id) { it.copy(reps = maxOf(0, it.reps - 1)) } },
                            onPlus = { vm.editSet(s.id) { it.copy(reps = it.reps + 1) } },
                            onValueClick = { editReps = s },
                            modifier = Modifier.weight(1f), valueColor = dim, buttonWidth = if (showWeight) 28 else 44,
                        )
                        val checkBg by animateColorAsState(if (s.done) Accent else Card2, tween(180, easing = FastOutSlowInEasing), label = "check")
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(checkBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.toggleDone(ctx, ex, s)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Check, if (s.done) "Desmarcar série" else "Concluir série", tint = if (s.done) OnAccent else TextTertiary, modifier = Modifier.size(22.dp))
                        }
                    }
                    val showTotal = showWeight && mode in listOf(LoadMode.PER_SIDE_BAR, LoadMode.PER_SIDE, LoadMode.PER_DUMBBELL)
                    if (showTotal) {
                        Text(
                            "= ${fmtKg(mode.total(s.weight, ex.barWeight))} kg total", color = TextTertiary, fontSize = 11.sp,
                            modifier = Modifier.fillMaxWidth().padding(end = 48.dp, top = 1.dp), textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = HairlineBorder)
        // ── Rodapé: ações planas ──
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            FlatAction("Série", Icons.Rounded.Add, TextSecondary) { vm.addSet(ex.id, false) }
            FlatAction("Aquecimento", Icons.Rounded.Add, WarmupBlue) { vm.addSet(ex.id, true) }
            // Drop só faz sentido depois de uma série de trabalho
            if (showWeight && sets.any { !it.warmup }) FlatAction("Drop", Icons.Rounded.Add, Warning) { vm.addDropSet(ctx, ex) }
            Spacer(Modifier.weight(1f))
            if (sets.size > 1) IconButton(onClick = { if (sets.last().done) confirmRemove = true else vm.removeLastSet(ex.id) }) {
                Icon(Icons.Rounded.Remove, "Remover última série", tint = TextTertiary, modifier = Modifier.size(20.dp))
            }
        }
    }

    if (confirmRemove) {
        ConfirmDialog("Remover série", "A última série já está marcada como feita. Remover mesmo assim?", "Remover", { confirmRemove = false }, danger = true) { vm.removeLastSet(ex.id) }
    }
    editWeight?.let { s ->
        NumberInputDialog("Carga (kg ${mode.short})", fmtKg(s.weight), decimal = true, onDismiss = { editWeight = null }) { v ->
            vm.editSet(s.id) { it.copy(weight = round2(v.coerceIn(0.0, 9999.0))) }
        }
    }
    editReps?.let { s ->
        NumberInputDialog(unitLabel.replaceFirstChar { it.uppercase() }, "${s.reps}", decimal = false, onDismiss = { editReps = null }) { v ->
            vm.editSet(s.id) { it.copy(reps = v.coerceIn(0.0, 999.0).toInt()) }
        }
    }
}

@Composable
private fun ColHeader(text: String, modifier: Modifier) {
    FitText(text, 11.sp, FontWeight.Medium, TextTertiary, modifier)
}

/** Selo quadrado de 24dp para séries especiais: W = aquecimento, D = drop-set. */
@Composable
private fun SetKindBadge(letter: String, color: Color) {
    Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
        Text(letter, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Nota fixa: barra lateral fina + pino vetorial, sem bloco colorido. */
@Composable
private fun PinnedNote(note: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)).background(NoteBg)
            .drawBehind { drawRect(Warning.copy(alpha = 0.5f), size = Size(2.dp.toPx(), size.height)) }
            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Outlined.PushPin, null, tint = TextTertiary, modifier = Modifier.padding(top = 2.dp).size(14.dp))
        Text(note, color = TextSecondary, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(start = 8.dp).weight(1f))
    }
}

private val NoteBg = Color(0xFF171A20)

/** Ação de rodapé: botão de texto plano com ícone colorido pequeno. */
@Composable
private fun FlatAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, iconColor: Color, onClick: () -> Unit) {
    Row(
        Modifier.height(40.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp))
        Text(" $label", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Selo de novo recorde de carga neste treino (ícone vetorial, sem emoji). */
@Composable
private fun RecordBadge(compact: Boolean = false) {
    Row(
        Modifier.padding(top = if (compact) 3.dp else 0.dp).clip(RoundedCornerShape(6.dp)).background(Warning.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.EmojiEvents, null, tint = Warning, modifier = Modifier.size(13.dp))
        Text(" Novo recorde", color = Warning, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

/** Meta batida: faixa tonal discreta (sem brilho pulsante) com o atalho de subir a carga. */
@Composable
private fun ProgressBadge(showWeight: Boolean, step: Double, onBump: () -> Unit) {
    Row(
        Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AccentContainer)
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.TrendingUp, null, tint = Accent, modifier = Modifier.size(18.dp))
        Text("  Meta batida · hora de subir a carga", color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
        if (showWeight) {
            Text(
                "+${fmtKg(step)} kg", color = OnAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Accent).clickable(onClick = onBump).padding(horizontal = 10.dp, vertical = 6.dp),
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
                        SubstituteRanker.DIRECT_PRIORITY -> CardTag("Equivalente direto", Accent)
                        else -> CardTag("Mesmo movimento · ${e.equipment}", TextSecondary)
                    }
                }
            } else null,
            emptyText = if (directOnly) "Nenhum equivalente direto disponível. Toque em \"Todos do músculo\"." else null,
            header = {
                Text("Máquina ocupada", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Card2)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Trocando ${sx.ex.name} só hoje. A ficha original não muda; a carga de hoje fica no histórico do substituto.", fontSize = 14.sp)
                        val lost = sx.sets.count { it.done }
                        if (lost > 0) {
                            Text(
                                "Atenção: ${if (lost == 1) "a série já marcada" else "as $lost séries já marcadas"} deste exercício ${if (lost == 1) "será apagada" else "serão apagadas"} na troca.",
                                color = Warning, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp),
                            )
                        }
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
            "Hoje você malhou fofo, parabéns!" to "Faltou metade da ficha. Veio só passear no ar-condicionado?",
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
        GymCard(Modifier.fillMaxWidth(), padding = PaddingValues(20.dp), borderColor = HairlineBorder) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).size(72.dp)
                    .clip(CircleShape).background(verdict.color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    verdict.icon, null,
                    // "Fogo apagando": chama desbotada e caída para o lado
                    tint = if (verdict == Verdict.SOFT) verdict.color.copy(alpha = 0.55f) else verdict.color,
                    modifier = Modifier.size(36.dp).rotate(if (verdict == Verdict.SOFT) -20f else 0f),
                )
            }
            Text(
                title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = verdict.color, lineHeight = 27.sp,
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
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                color = verdict.color, trackColor = Card2, gapSize = 0.dp, drawStopIndicator = {},
            )

            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat("Tempo", fmtDuration(f.durationSec), Modifier.weight(1f))
                Stat("Volume", "${fmtKg(f.volume)} kg", Modifier.weight(1f))
                Stat("Recordes", "${f.prs.size}", Modifier.weight(1f))
            }
            f.prs.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(Card2).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = Warning, modifier = Modifier.size(20.dp))
                    Column(Modifier.padding(start = 10.dp)) {
                        Text(p.name, fontWeight = FontWeight.SemiBold)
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
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Card2).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        FitText(value, 18.sp, FontWeight.Bold, TextPrimary, Modifier.padding(horizontal = 6.dp))
        Text(label, color = Muted, fontSize = 11.sp)
    }
}
