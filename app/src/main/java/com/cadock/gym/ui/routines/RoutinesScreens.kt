package com.cadock.gym.ui.routines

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadock.gym.AppContainer
import com.cadock.gym.data.ROUTINE_COLORS
import com.cadock.gym.data.db.ExerciseEntity
import com.cadock.gym.data.db.LoadMode
import com.cadock.gym.data.db.RoutineEntity
import com.cadock.gym.data.db.RoutineItemEntity
import com.cadock.gym.data.db.Units
import com.cadock.gym.ui.components.BigButton
import com.cadock.gym.ui.components.ConfirmDialog
import com.cadock.gym.ui.components.CustomExerciseDialog
import com.cadock.gym.ui.components.ExerciseAnimator
import com.cadock.gym.ui.components.ExerciseBrowser
import com.cadock.gym.ui.components.ExerciseDetail
import com.cadock.gym.ui.components.GymCard
import com.cadock.gym.ui.components.LetterBadge
import com.cadock.gym.ui.components.LocalContainer
import com.cadock.gym.ui.components.SecondaryButton
import com.cadock.gym.ui.components.SectionLabel
import com.cadock.gym.ui.components.SelectChip
import com.cadock.gym.ui.components.Stepper
import com.cadock.gym.ui.components.fmtKg
import com.cadock.gym.ui.components.fmtRange
import com.cadock.gym.ui.components.gymTextFieldColors
import com.cadock.gym.ui.gymViewModel
import com.cadock.gym.ui.theme.Card
import com.cadock.gym.ui.theme.Card2
import com.cadock.gym.ui.theme.Danger
import com.cadock.gym.ui.theme.Emerald
import com.cadock.gym.ui.theme.Line
import com.cadock.gym.ui.theme.Muted
import com.cadock.gym.ui.theme.PinYellow
import com.cadock.gym.ui.theme.Soft
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RoutinesViewModel(private val c: AppContainer) : ViewModel() {
    private val repo = c.repo
    val routines = repo.routines.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun create(onCreated: (Long) -> Unit) = viewModelScope.launch { onCreated(repo.createRoutine()) }
    fun move(id: Long, d: Int) = viewModelScope.launch { repo.moveRoutine(id, d) }
}

class RoutineEditorViewModel(private val c: AppContainer, val routineId: Long) : ViewModel() {
    private val repo = c.repo
    val routine = repo.observeRoutine(routineId).stateIn(viewModelScope, SharingStarted.Eagerly, null)
    fun update(r: RoutineEntity) = viewModelScope.launch { repo.updateRoutine(r) }
    fun add(e: ExerciseEntity, onAdded: (Long) -> Unit = {}) = viewModelScope.launch {
        onAdded(repo.addItem(routineId, repo.catalog.value[e.id] ?: e))
    }
    fun updateItem(i: RoutineItemEntity) = viewModelScope.launch { repo.updateItem(i) }
    fun removeItem(i: RoutineItemEntity) = viewModelScope.launch { repo.removeItem(i) }
    fun moveItem(id: Long, d: Int) = viewModelScope.launch { repo.moveItem(routineId, id, d) }
    fun delete(done: () -> Unit) = viewModelScope.launch { repo.deleteRoutine(routineId); done() }
    fun duplicate(done: (Long) -> Unit) = viewModelScope.launch { repo.duplicateRoutine(routineId)?.let(done) }
}

@Composable
fun RoutinesScreen(onOpen: (Long) -> Unit) {
    val vm = gymViewModel { RoutinesViewModel(it) }
    val routines by vm.routines.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Fichas", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold) }
        if (routines.isEmpty()) {
            item {
                GymCard(Modifier.fillMaxWidth(), borderColor = Emerald.copy(alpha = 0.5f)) {
                    Text("Você ainda não tem fichas.", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Crie a ficha A e adicione os exercícios pelo catálogo visual.", color = Muted, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
                    BigButton("+ Criar Minha Primeira Ficha", Modifier.fillMaxWidth(), height = 58) { vm.create(onOpen) }
                }
            }
        }
        itemsIndexed(routines, key = { _, r -> r.routine.id }) { i, r ->
            GymCard(Modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable { onOpen(r.routine.id) }, verticalAlignment = Alignment.CenterVertically) {
                        LetterBadge(r.routine.letter, r.routine.color, 56, 26)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(r.routine.title, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${r.items.size} exercício${if (r.items.size == 1) "" else "s"} · toque para editar", color = Muted, fontSize = 13.sp)
                        }
                    }
                    Column {
                        IconButton(onClick = { vm.move(r.routine.id, -1) }, enabled = i > 0) { Icon(Icons.Default.KeyboardArrowUp, "Subir") }
                        IconButton(onClick = { vm.move(r.routine.id, 1) }, enabled = i < routines.size - 1) { Icon(Icons.Default.KeyboardArrowDown, "Descer") }
                    }
                }
            }
        }
        if (routines.isNotEmpty()) item { BigButton("Nova ficha", Modifier.fillMaxWidth(), icon = Icons.Default.Add) { vm.create(onOpen) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorScreen(routineId: Long, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val vm = gymViewModel(key = "routine-$routineId") { RoutineEditorViewModel(it, routineId) }
    val data by vm.routine.collectAsState()
    val catalog by LocalContainer.current.repo.catalog.collectAsState()
    var picker by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<ExerciseEntity?>(null) }
    var newCustom by remember { mutableStateOf(false) }
    var editItemId by remember { mutableStateOf<Long?>(null) }
    var swapItem by remember { mutableStateOf<RoutineItemEntity?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val r = data ?: return
    var letter by remember(r.routine.id) { mutableStateOf(r.routine.letter) }
    var title by remember(r.routine.id) { mutableStateOf(r.routine.title) }
    val items = r.sortedItems

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.clickable(onClick = onBack).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ArrowBack, null, tint = Soft)
                Text("  Fichas", color = Soft)
            }
        }
        item {
            GymCard(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = letter, onValueChange = { v -> letter = v.take(3).uppercase(); vm.update(r.routine.copy(letter = letter, title = title)) },
                        label = { Text("Letra") }, singleLine = true, colors = gymTextFieldColors(), shape = RoundedCornerShape(12.dp),
                        textStyle = androidx.compose.material3.LocalTextStyle.current.copy(fontWeight = FontWeight.Black, textAlign = TextAlign.Center, fontSize = 20.sp),
                        modifier = Modifier.width(84.dp),
                    )
                    OutlinedTextField(
                        value = title, onValueChange = { v -> title = v; vm.update(r.routine.copy(letter = letter, title = title)) },
                        label = { Text("Nome do treino") }, singleLine = true, colors = gymTextFieldColors(), shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ROUTINE_COLORS.forEach { c ->
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(Color(c))
                                .border(3.dp, if (r.routine.color == c) Color.White else Color.Transparent, CircleShape)
                                .clickable { vm.update(r.routine.copy(color = c, letter = letter, title = title)) },
                        )
                    }
                }
            }
        }
        item { Text("Exercícios (${items.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp)) }
        itemsIndexed(items, key = { _, it -> it.id }) { i, it ->
            val e = catalog[it.exerciseId] ?: ExerciseEntity(id = it.exerciseId, name = it.exerciseId)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f).clickable { editItemId = it.id }, verticalAlignment = Alignment.CenterVertically) {
                    ExerciseAnimator(e, Modifier.size(60.dp), showControls = false, cornerRadius = 10)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${i + 1}. ${e.name}", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val mode = LoadMode.of(it.loadMode)
                        Text(
                            "${it.sets}× ${fmtRange(it.repMin, it.repMax)} ${Units.label(it.unit)} · ${it.restSec}s descanso" +
                                if (mode != LoadMode.BODYWEIGHT && it.unit == Units.REPS && it.startWeight > 0) " · ${fmtKg(it.startWeight)}kg ${mode.short}" else "",
                            color = Muted, fontSize = 12.sp, maxLines = 1,
                        )
                        if (it.note.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PushPin, null, tint = PinYellow, modifier = Modifier.size(11.dp).rotate(45f))
                            Text(" ${it.note}", color = PinYellow, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Column {
                    IconButton(onClick = { vm.moveItem(it.id, -1) }, enabled = i > 0, modifier = Modifier.size(36.dp)) { Icon(Icons.Default.KeyboardArrowUp, "Subir") }
                    IconButton(onClick = { vm.moveItem(it.id, 1) }, enabled = i < items.size - 1, modifier = Modifier.size(36.dp)) { Icon(Icons.Default.KeyboardArrowDown, "Descer") }
                }
            }
        }
        item { BigButton("Adicionar exercício", Modifier.fillMaxWidth(), icon = Icons.Default.Add) { picker = true } }
        item {
            Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Duplicar", Modifier.weight(1f), icon = Icons.Default.ContentCopy) { vm.duplicate(onOpen) }
                SecondaryButton("Excluir ficha", Modifier.weight(1f), icon = Icons.Default.Delete, color = Danger) { confirmDelete = true }
            }
        }
    }

    // Catálogo para adicionar (ou trocar) exercício
    if (picker || swapItem != null) {
        ModalBottomSheet(
            onDismissRequest = { picker = false; swapItem = null; preview = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Card,
        ) {
            val p = preview
            if (p == null) {
                ExerciseBrowser(
                    onSelect = { preview = it },
                    header = {
                        Text(if (swapItem != null) "Trocar exercício na ficha" else "Adicionar exercício", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        SecondaryButton("Cadastrar exercício personalizado", Modifier.fillMaxWidth(), icon = Icons.Default.Add, color = Emerald) { newCustom = true }
                    },
                )
            } else {
                // Prévia animada antes de adicionar
                ExerciseDetail(p.id, compact = true, actionButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton("Voltar", Modifier.weight(1f)) { preview = null }
                        BigButton(if (swapItem != null) "Usar este" else "Adicionar à ficha", Modifier.weight(1.6f), height = 48) {
                            val s = swapItem
                            if (s != null) vm.updateItem(s.copy(exerciseId = p.id)) else vm.add(p)
                            preview = null; picker = false; swapItem = null
                        }
                    }
                })
            }
        }
    }

    if (newCustom) {
        CustomExerciseDialog(editId = null, onDismiss = { newCustom = false }) { id ->
            newCustom = false
            catalog[id]?.let { preview = it } ?: run { preview = ExerciseEntity(id = id, name = "") }
        }
    }

    items.firstOrNull { it.id == editItemId }?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { editItemId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Card,
        ) {
            ItemEditor(
                item, catalog[item.exerciseId]?.name ?: item.exerciseId,
                onChange = vm::updateItem,
                onRemove = { vm.removeItem(item); editItemId = null },
                onSwap = { swapItem = item; editItemId = null },
                onDone = { editItemId = null },
            )
        }
    }

    if (confirmDelete) {
        ConfirmDialog("Excluir ficha", "Excluir a ficha ${r.routine.letter} — ${r.routine.title}? O histórico de treinos é mantido.", "Excluir", { confirmDelete = false }, danger = true) {
            vm.delete(onBack)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemEditor(
    item: RoutineItemEntity, name: String, onChange: (RoutineItemEntity) -> Unit, onRemove: () -> Unit, onSwap: () -> Unit, onDone: () -> Unit,
) {
    var note by remember(item.id) { mutableStateOf(item.note) }
    LaunchedEffect(item.id) { note = item.note }
    val mode = LoadMode.of(item.loadMode)
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Séries")
                Stepper("${item.sets}", { onChange(item.copy(sets = maxOf(1, item.sets - 1))) }, { onChange(item.copy(sets = minOf(20, item.sets + 1))) })
            }
            Column(Modifier.weight(1f)) {
                SectionLabel("Descanso (s)")
                Stepper("${item.restSec}", { onChange(item.copy(restSec = maxOf(0, item.restSec - 15))) }, { onChange(item.copy(restSec = minOf(600, item.restSec + 15))) })
            }
        }
        Column {
            SectionLabel("Unidade")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Units.REPS to "Repetições", Units.MIN to "Minutos", Units.SEC to "Segundos").forEach { (u, l) ->
                    SelectChip(l, item.unit == u, Emerald) { onChange(item.copy(unit = u)) }
                }
            }
        }
        Column {
            SectionLabel("Faixa alvo (${Units.label(item.unit)})")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Stepper("${item.repMin}", { onChange(item.copy(repMin = maxOf(1, item.repMin - 1))) }, {
                    val v = item.repMin + 1; onChange(item.copy(repMin = v, repMax = maxOf(v, item.repMax)))
                }, Modifier.weight(1f))
                Text("a", color = Muted)
                Stepper("${item.repMax}", { onChange(item.copy(repMax = maxOf(item.repMin, item.repMax - 1))) }, { onChange(item.copy(repMax = item.repMax + 1)) }, Modifier.weight(1f))
            }
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(6 to 8, 8 to 12, 10 to 12, 12 to 15, 15 to 20).forEach { (a, b) ->
                    SelectChip("$a-$b", item.repMin == a && item.repMax == b) { onChange(item.copy(repMin = a, repMax = b)) }
                }
            }
            Text("Bater o topo da faixa em todas as séries ativa o alerta de subir carga.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Column {
            SectionLabel("Modo de carga")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LoadMode.entries.forEach { m -> SelectChip(m.label, mode == m, Emerald) { onChange(item.copy(loadMode = m.name)) } }
            }
        }
        if (mode != LoadMode.BODYWEIGHT) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    SectionLabel("Carga inicial (kg ${mode.short})")
                    Stepper(fmtKg(item.startWeight), { onChange(item.copy(startWeight = maxOf(0.0, item.startWeight - 0.5))) }, { onChange(item.copy(startWeight = item.startWeight + 0.5)) })
                }
                if (mode == LoadMode.PER_SIDE_BAR) Column(Modifier.weight(1f)) {
                    SectionLabel("Peso da barra (kg)")
                    Stepper(fmtKg(item.barWeight), { onChange(item.copy(barWeight = maxOf(0.0, item.barWeight - 1))) }, { onChange(item.copy(barWeight = item.barWeight + 1)) })
                }
            }
        }
        OutlinedTextField(
            value = note, onValueChange = { note = it; onChange(item.copy(note = it)) },
            label = { Text("Nota fixa (pinada)") }, placeholder = { Text("Ex.: Banco no furo 4 · Pausar 1s embaixo") },
            colors = gymTextFieldColors(), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Trocar", Modifier.weight(1f), icon = Icons.Default.SwapHoriz, onClick = onSwap)
            SecondaryButton("Remover", Modifier.weight(1f), icon = Icons.Default.Delete, color = Danger, onClick = onRemove)
        }
        BigButton("Pronto", Modifier.fillMaxWidth(), onClick = onDone)
        Spacer(Modifier.height(8.dp))
    }
    @Suppress("UNUSED_VARIABLE") val unused = Card2 to Soft
}
