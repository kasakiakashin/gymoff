package com.cadock.gym.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.cadock.gym.data.catalog.AppJson
import com.cadock.gym.data.catalog.CATALOG_VERSION
import com.cadock.gym.data.catalog.CatalogLoader
import com.cadock.gym.data.catalog.buildSearchText
import com.cadock.gym.data.catalog.normalize
import com.cadock.gym.data.db.ExerciseEntity
import com.cadock.gym.data.db.ExerciseHistory
import com.cadock.gym.data.db.GymDatabase
import com.cadock.gym.data.db.LoadMode
import com.cadock.gym.data.db.RoutineEntity
import com.cadock.gym.data.db.RoutineItemEntity
import com.cadock.gym.data.db.RoutineWithItems
import com.cadock.gym.data.db.SessionEntity
import com.cadock.gym.data.db.SessionExerciseEntity
import com.cadock.gym.data.db.SessionFull
import com.cadock.gym.data.db.SetEntity
import com.cadock.gym.data.db.Units
import com.cadock.gym.data.images.ImageStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.util.UUID
import kotlin.math.roundToInt

@Serializable
data class PersonalRecord(val exerciseId: String, val name: String, val type: String, val value: Double, val prev: Double)

data class FinishSummary(
    val session: SessionEntity,
    val durationSec: Long,
    val sets: Int,
    val volume: Double,
    val prs: List<PersonalRecord>,
    /** Séries válidas (sem aquecimento) planejadas na ficha. */
    val plannedSets: Int = 0,
    /** Séries válidas concluídas, limitadas ao planejado por exercício (séries extras não compensam as puladas). */
    val completedSets: Int = 0,
) {
    /** 0–100, arredondado para baixo: 99,6% continua "quase lá". */
    val completionPct: Int get() = if (plannedSets <= 0) 100 else (completedSets * 100 / plannedSets).coerceIn(0, 100)
    val complete: Boolean get() = completedSets >= plannedSets
}

val ROUTINE_COLORS = listOf(0xFF38BDF8, 0xFFA78BFA, 0xFFFB923C, 0xFFF472B6, 0xFFFACC15, 0xFF34D399, 0xFFF87171, 0xFF94A3B8)

class GymRepository(
    private val context: Context,
    val db: GymDatabase,
    val images: ImageStore,
    private val settings: SettingsRepository,
    scope: CoroutineScope,
) {
    private val exDao = db.exercises()
    private val rDao = db.routines()
    private val sDao = db.sessions()

    /** Catálogo inteiro em memória (≈ 880 itens) para lookups instantâneos por id. */
    val catalog: StateFlow<Map<String, ExerciseEntity>> =
        exDao.observeAll().map { list -> list.associateBy { it.id } }
            .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    val routines: Flow<List<RoutineWithItems>> = rDao.observeAll()
    val activeSession: Flow<SessionFull?> = sDao.observeActive()
    val doneSessions: Flow<List<SessionFull>> = sDao.observeDone()

    fun exercise(id: String): ExerciseEntity =
        catalog.value[id] ?: ExerciseEntity(id = id, name = id)

    // ───────────── Catálogo ─────────────

    /** Popula o Room a partir de assets/exercises.json (somente o catálogo; nenhuma ficha). */
    suspend fun ensureCatalog() = withContext(Dispatchers.IO) {
        if (settings.catalogVersion >= CATALOG_VERSION && exDao.countCatalog() > 0) return@withContext
        val base = CatalogLoader.loadFromAssets(context)
        val userData = exDao.getWithUserData().associateBy { it.id }
        val merged = base.map { e ->
            val u = userData[e.id] ?: return@map e
            e.copy(
                userAliases = u.userAliases, userImageCount = u.userImageCount, updatedAt = u.updatedAt,
                searchText = buildSearchText(e.name, e.nameEn, e.aliasList + ExerciseEntity.split(u.userAliases)),
            )
        }
        db.withTransaction { exDao.upsertAll(merged) }
        settings.catalogVersion = CATALOG_VERSION
    }

    /** Busca por nome PT, nome EN e apelidos, com filtros indexados de grupo/equipamento. */
    suspend fun search(query: String, group: String?, equip: String?): List<ExerciseEntity> = withContext(Dispatchers.IO) {
        val q = normalize(query)
        val terms = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        val rows = exDao.search(group, equip, terms.firstOrNull() ?: "")
        rows.asSequence()
            .filter { e -> terms.all { e.searchText.contains(it) } }
            .filter { e -> q.isNotEmpty() || e.category != "stretching" }
            .map { e ->
                var score = 0
                if (q.isNotEmpty()) {
                    val names = (listOf(e.name) + e.aliasList).map(::normalize)
                    score += when {
                        names.any { it == q } -> 100
                        names.any { it.startsWith(q) } -> 50
                        names.any { it.contains(q) } -> 20
                        else -> 0
                    }
                }
                if (e.isCustom) score += 15
                if (e.translated) score += 10
                score to e
            }
            .sortedWith(compareByDescending<Pair<Int, ExerciseEntity>> { it.first }.thenBy { it.second.name })
            .map { it.second }
            .toList()
    }

    suspend fun saveCustomExercise(
        id: String?, name: String, group: String, equipment: String, aliases: List<String>, tips: List<String>,
    ): String {
        val newId = id ?: "custom_" + UUID.randomUUID().toString().take(12)
        val old = id?.let { exDao.get(it) }
        exDao.upsert(
            ExerciseEntity(
                id = newId, name = name.trim(), aliases = ExerciseEntity.join(aliases),
                searchText = buildSearchText(name, "", aliases), muscleGroup = group, equipment = equipment,
                category = if (group == "Cardio") "cardio" else "strength", tips = ExerciseEntity.join(tips),
                isCustom = true, translated = true, userImageCount = old?.userImageCount ?: 0,
                updatedAt = System.currentTimeMillis(),
            )
        )
        return newId
    }

    suspend fun deleteCustomExercise(id: String) {
        exDao.deleteCustom(id)
        images.clearUserImages(id)
    }

    suspend fun setUserAliases(id: String, list: List<String>) {
        val e = exDao.get(id) ?: return
        val updated = if (e.isCustom) {
            e.copy(aliases = ExerciseEntity.join(list))
        } else {
            e.copy(userAliases = ExerciseEntity.join(list))
        }
        exDao.upsert(updated.copy(searchText = buildSearchText(updated.name, updated.nameEn, updated.aliasList)))
    }

    suspend fun setUserImages(id: String, uris: List<Uri>) {
        val n = images.saveUserImages(id, uris)
        exDao.get(id)?.let { exDao.upsert(it.copy(userImageCount = n, updatedAt = System.currentTimeMillis())) }
    }

    suspend fun clearUserImages(id: String) {
        images.clearUserImages(id)
        exDao.get(id)?.let { exDao.upsert(it.copy(userImageCount = 0, updatedAt = System.currentTimeMillis())) }
    }

    suspend fun history(exerciseId: String, excludeSessionId: Long = -1, limit: Int = 1): List<ExerciseHistory> =
        sDao.history(exerciseId, excludeSessionId, limit)

    /** Recorde de carga (total real, kg) em treinos finalizados. */
    suspend fun bestWeight(exerciseId: String, excludeSessionId: Long = -1): Double? = sDao.bestWeight(exerciseId, excludeSessionId)

    /** Maior volume (kg) num único treino. */
    suspend fun bestVolume(exerciseId: String, excludeSessionId: Long = -1): Double? = sDao.bestVolume(exerciseId, excludeSessionId)

    // ───────────── Fichas ─────────────

    fun observeRoutine(id: Long) = rDao.observe(id)

    suspend fun createRoutine(): Long {
        val existing = rDao.getRoutines()
        val used = existing.map { it.letter }.toSet()
        val letter = ('A'..'Z').map { it.toString() }.firstOrNull { it !in used } ?: "?"
        return rDao.insert(
            RoutineEntity(
                letter = letter, title = "Treino $letter", color = ROUTINE_COLORS[existing.size % ROUTINE_COLORS.size],
                // maior posição + 1: depois de excluir fichas, o tamanho da lista pode repetir uma posição
                position = (existing.maxOfOrNull { it.position } ?: -1) + 1,
            )
        )
    }

    suspend fun updateRoutine(r: RoutineEntity) = rDao.update(r)
    suspend fun deleteRoutine(id: Long) = rDao.delete(id)

    suspend fun moveRoutine(id: Long, delta: Int) = db.withTransaction {
        val list = rDao.getRoutines().toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in list.indices) return@withTransaction
        java.util.Collections.swap(list, i, j)
        rDao.updateAll(list.mapIndexed { k, r -> r.copy(position = k) })
    }

    suspend fun duplicateRoutine(id: Long): Long? = db.withTransaction {
        val src = rDao.get(id) ?: return@withTransaction null
        val newId = createRoutine()
        val created = rDao.get(newId)!!.routine
        rDao.update(created.copy(title = src.routine.title + " (cópia)", color = src.routine.color))
        src.sortedItems.forEach { rDao.insertItem(it.copy(id = 0, routineId = newId)) }
        newId
    }

    suspend fun addItem(routineId: Long, e: ExerciseEntity): Long {
        val r = rDao.get(routineId) ?: return -1
        val cardio = e.muscleGroup == "Cardio"
        val mode = LoadMode.defaultFor(e.muscleGroup, e.equipment)
        return rDao.insertItem(
            RoutineItemEntity(
                routineId = routineId, exerciseId = e.id, position = (r.items.maxOfOrNull { it.position } ?: -1) + 1,
                sets = if (cardio) 1 else 3, repMin = if (cardio) 20 else 8, repMax = if (cardio) 25 else 12,
                unit = if (cardio) Units.MIN else Units.REPS, restSec = if (cardio) 0 else 90, loadMode = mode.name,
            )
        )
    }

    /** Edita o item a partir do valor atual do banco (toques rápidos e digitação não se perdem). */
    suspend fun editItem(id: Long, f: (RoutineItemEntity) -> RoutineItemEntity) = editLock.withLock {
        db.withTransaction { rDao.getItem(id)?.let { rDao.updateItem(f(it)) } }
    }

    /** Troca definitiva na ficha: mantém séries/reps, mas a carga e o modo antigos não valem para outro equipamento. */
    suspend fun replaceItemExercise(i: RoutineItemEntity, newExerciseId: String) {
        if (i.exerciseId == newExerciseId) return
        val e = exercise(newExerciseId)
        val cardio = e.muscleGroup == "Cardio"
        val wasCardio = i.unit == Units.MIN
        val base = i.copy(
            exerciseId = newExerciseId, loadMode = LoadMode.defaultFor(e.muscleGroup, e.equipment).name,
            startWeight = 0.0, maxWeight = 0.0,
        )
        rDao.updateItem(
            when {
                cardio && !wasCardio -> base.copy(sets = 1, repMin = 20, repMax = 25, unit = Units.MIN, restSec = 0)
                !cardio && wasCardio -> base.copy(sets = 3, repMin = 8, repMax = 12, unit = Units.REPS, restSec = 90)
                else -> base
            }
        )
    }

    suspend fun removeItem(i: RoutineItemEntity) = rDao.deleteItem(i)

    suspend fun moveItem(routineId: Long, itemId: Long, delta: Int) = db.withTransaction {
        val items = rDao.get(routineId)?.sortedItems?.toMutableList() ?: return@withTransaction
        val i = items.indexOfFirst { it.id == itemId }
        val j = i + delta
        if (i < 0 || j !in items.indices) return@withTransaction
        java.util.Collections.swap(items, i, j)
        rDao.updateItems(items.mapIndexed { k, it -> it.copy(position = k) })
    }

    // ───────────── Treino ativo ─────────────

    suspend fun startSession(routineId: Long): Long = db.withTransaction {
        // Toque duplo em "Iniciar" não pode criar dois treinos ativos
        sDao.activeId()?.let { return@withTransaction it }
        val r = rDao.get(routineId) ?: return@withTransaction -1L
        val sid = sDao.insert(
            SessionEntity(
                routineId = r.routine.id, letter = r.routine.letter, title = r.routine.title,
                color = r.routine.color, startedAt = System.currentTimeMillis(),
            )
        )
        r.sortedItems.forEachIndexed { idx, item -> insertSessionExercise(sid, item, item.exerciseId, idx) }
        sid
    }

    private suspend fun insertSessionExercise(sid: Long, item: RoutineItemEntity, exerciseId: String, position: Int) {
        val e = exercise(exerciseId)
        val exId = sDao.insertExercise(
            SessionExerciseEntity(
                sessionId = sid, routineItemId = item.id, exerciseId = exerciseId, originalExerciseId = item.exerciseId,
                name = e.name, position = position, loadMode = item.loadMode, barWeight = item.barWeight,
                repMin = item.repMin, repMax = item.repMax, unit = item.unit, restSec = item.restSec,
                note = item.note, plannedSets = item.sets,
                // A faixa da ficha só vale para o exercício da ficha (outra máquina = outra carga)
                minWeight = if (exerciseId == item.exerciseId) item.loadMin else 0.0,
                maxWeight = if (exerciseId == item.exerciseId) item.loadMax else 0.0,
            )
        )
        sDao.insertSets(buildSets(exId, item, exerciseId, substituted = exerciseId != item.exerciseId))
    }

    /** Séries pré-preenchidas com o último treino do exercício (ou carga inicial da ficha). */
    private suspend fun buildSets(exId: Long, item: RoutineItemEntity, exerciseId: String, substituted: Boolean): List<SetEntity> {
        // Execução antiga em outra unidade (ex.: segundos × reps) não serve de referência
        val hist = sDao.history(exerciseId, -1, 1).firstOrNull()?.takeIf { it.ex.unit == item.unit }
        val last = hist?.workSets.orEmpty()
        val fallback = if (substituted || LoadMode.of(item.loadMode) == LoadMode.BODYWEIGHT) 0.0 else item.loadMin
        return (0 until maxOf(1, item.sets)).map { i ->
            val ls = last.getOrNull(i) ?: last.lastOrNull()
            SetEntity(
                sessionExerciseId = exId, position = i,
                weight = ls?.let { hist?.weightIn(it, item.loadMode, item.barWeight) } ?: fallback,
                reps = ls?.reps ?: item.repMin,
            )
        }
    }

    /** Edita a série a partir do valor atual do banco: toques rápidos em + e − não se perdem. */
    suspend fun editSet(id: Long, f: (SetEntity) -> SetEntity) = editLock.withLock {
        db.withTransaction { sDao.getSet(id)?.let { sDao.updateSet(f(it)) } }
    }

    /** Mantém as edições na ordem dos toques. */
    private val editLock = Mutex()

    enum class Toggle { IGNORED, REST, NO_REST, UNDONE_LAST, UNDONE }

    /** Marca/desmarca a série vista pela UI como [wasDone]; toque repetido com estado antigo é ignorado. */
    suspend fun toggleDone(id: Long, wasDone: Boolean): Toggle = db.withTransaction {
        val s = sDao.getSet(id)
        if (s == null || s.done != wasDone) return@withTransaction Toggle.IGNORED
        val sets = sDao.getSets(s.sessionExerciseId)
        if (s.done) {
            val isLast = sets.none { it.id != s.id && (it.doneAt ?: 0) > (s.doneAt ?: 0) }
            sDao.updateSet(s.copy(done = false, doneAt = null))
            return@withTransaction if (isLast) Toggle.UNDONE_LAST else Toggle.UNDONE
        }
        sDao.updateSet(s.copy(done = true, doneAt = System.currentTimeMillis()))
        // Copia a carga para as próximas séries de trabalho ainda zeradas (menos toques)
        if (!s.warmup && !s.dropSet && s.weight > 0) {
            sDao.updateSets(
                sets.filter { it.position > s.position && !it.done && !it.warmup && !it.dropSet && it.weight == 0.0 }
                    .map { it.copy(weight = s.weight) }
            )
        }
        // Drop-set é feito sem descanso: se a próxima série é um drop pendente, o cronômetro espera o drop terminar
        val next = sets.firstOrNull { it.position > s.position }
        if (next != null && next.dropSet && !next.done) Toggle.NO_REST else Toggle.REST
    }

    suspend fun addSet(exId: Long, warmup: Boolean) = db.withTransaction {
        val sets = sDao.getSets(exId)
        if (warmup) {
            val first = sets.firstOrNull { !it.warmup } ?: sets.firstOrNull()
            sDao.updateSets(sets.map { it.copy(position = it.position + 1) })
            sDao.insertSet(
                SetEntity(
                    sessionExerciseId = exId, position = 0,
                    weight = ((first?.weight ?: 0.0) * 0.5 * 2).roundToInt() / 2.0, reps = 12, warmup = true,
                )
            )
        } else {
            val last = sets.lastOrNull()
            // Nova série copia a última série de trabalho (não o drop, que é mais leve)
            val ref = sets.lastOrNull { !it.warmup && !it.dropSet } ?: last
            sDao.insertSet(
                SetEntity(sessionExerciseId = exId, position = (last?.position ?: -1) + 1, weight = ref?.weight ?: 0.0, reps = ref?.reps ?: 10)
            )
        }
    }

    /**
     * Drop-set: sub-série logo após a última série, com carga total 20% menor
     * (arredondada a 0,5 kg no valor digitado) e as mesmas repetições.
     */
    suspend fun addDropSet(exId: Long) = db.withTransaction {
        val ex = sDao.getExercise(exId) ?: return@withTransaction
        val sets = sDao.getSets(exId)
        // Pendura o drop na última série concluída (ou na última da lista, se nenhuma foi feita ainda)
        val anchor = sets.lastOrNull { it.done && !it.warmup } ?: sets.lastOrNull { !it.warmup } ?: return@withTransaction
        // Abre espaço logo depois da âncora
        sDao.updateSets(sets.filter { it.position > anchor.position }.map { it.copy(position = it.position + 1) })
        val mode = LoadMode.of(ex.loadMode)
        val target = mode.fromTotal(mode.total(anchor.weight, ex.barWeight) * 0.8, ex.barWeight)
        val rounded = ((target * 2).roundToInt() / 2.0).coerceAtLeast(0.0)
        sDao.insertSet(
            SetEntity(sessionExerciseId = exId, position = anchor.position + 1, weight = rounded, reps = anchor.reps, dropSet = true)
        )
    }

    suspend fun removeLastSet(exId: Long) = db.withTransaction {
        val sets = sDao.getSets(exId)
        if (sets.size > 1) sDao.deleteSet(sets.last())
    }

    suspend fun bumpWeights(exId: Long, step: Double) = db.withTransaction {
        val sets = sDao.getSets(exId)
        sDao.updateSets(sets.filter { !it.done && !it.warmup && !it.dropSet }.map { it.copy(weight = round2(it.weight + step)) })
    }

    /** "Máquina ocupada": troca só nesta sessão; a ficha original não muda. */
    suspend fun substitute(sessionExerciseId: Long, newExerciseId: String) = db.withTransaction {
        val ex = sDao.getExercise(sessionExerciseId) ?: return@withTransaction
        val saved = ex.routineItemId?.let { rDao.getItem(it) }
        val base = saved ?: RoutineItemEntity(
            id = 0, routineId = 0, exerciseId = ex.originalExerciseId, position = ex.position, sets = ex.plannedSets,
            repMin = ex.repMin, repMax = ex.repMax, unit = ex.unit, restSec = ex.restSec, loadMode = ex.loadMode,
            barWeight = ex.barWeight, note = ex.note,
        )
        sDao.deleteSetsOf(ex.id)
        val backToOriginal = newExerciseId == ex.originalExerciseId
        // Outra máquina, outro modo de carga: usa o da última vez nesse exercício ou o natural do equipamento
        val e = exercise(newExerciseId)
        val last = sDao.history(newExerciseId, -1, 1).firstOrNull()?.ex
        val mode = LoadMode.defaultFor(e.muscleGroup, e.equipment).name
        val item = when {
            backToOriginal && saved != null -> base
            last != null && last.unit == base.unit -> base.copy(loadMode = last.loadMode, barWeight = last.barWeight)
            else -> base.copy(loadMode = mode)
        }
        sDao.updateExercise(
            ex.copy(
                exerciseId = newExerciseId, name = e.name, loadMode = item.loadMode, barWeight = item.barWeight,
                minWeight = if (backToOriginal) item.loadMin else 0.0,
                maxWeight = if (backToOriginal) item.loadMax else 0.0,
            )
        )
        sDao.insertSets(buildSets(ex.id, item, newExerciseId, substituted = newExerciseId != ex.originalExerciseId))
    }

    suspend fun cancelSession(id: Long) = sDao.delete(id)
    suspend fun deleteSession(id: Long) = sDao.delete(id)

    suspend fun finishSession(id: Long): FinishSummary? = db.withTransaction {
        // Toque duplo em "Finalizar": o segundo não pode regravar o treino
        val full = sDao.getFull(id)?.takeIf { it.session.status == SessionEntity.STATUS_ACTIVE } ?: return@withTransaction null
        val prs = mutableListOf<PersonalRecord>()
        var volume = 0.0
        var setsDone = 0
        var planned = 0
        var completed = 0
        for (sx in full.sortedExercises) {
            val valid = sx.sets.filter { it.done && !it.warmup }
            // Drop-set é bônus: conta no volume, mas não "paga" série planejada pulada
            val workDone = valid.filter { !it.dropSet }
            setsDone += workDone.size
            // Exercício trocado na "Máquina ocupada" conta normalmente: o plano é da posição na ficha
            val plan = if (sx.ex.plannedSets > 0) sx.ex.plannedSets else sx.sets.count { !it.warmup && !it.dropSet }.coerceAtLeast(1)
            planned += plan
            completed += minOf(workDone.size, plan)
            if (sx.ex.unit != Units.REPS) continue
            val work = valid.filter { it.reps > 0 }
            val vol = work.sumOf { sx.ex.totalLoad(it) * it.reps }
            volume += vol
            if (work.isEmpty()) continue
            val maxW = work.maxOf { sx.ex.totalLoad(it) }
            val bestW = sDao.bestWeight(sx.ex.exerciseId, id) ?: continue
            val bestV = sDao.bestVolume(sx.ex.exerciseId, id) ?: 0.0
            if (maxW > bestW && maxW > 0) prs += PersonalRecord(sx.ex.exerciseId, sx.ex.name, "carga", maxW, bestW)
            else if (vol > bestV && vol > 0) prs += PersonalRecord(sx.ex.exerciseId, sx.ex.name, "volume", vol, bestV)
        }
        val now = System.currentTimeMillis()
        val done = full.session.copy(
            status = SessionEntity.STATUS_DONE, finishedAt = now, durationSec = (now - full.session.startedAt) / 1000,
            prsJson = AppJson.encodeToString(prs.toList()),
        )
        sDao.update(done)
        FinishSummary(done, done.durationSec, setsDone, volume, prs, planned, completed)
    }

    companion object {
        fun round2(v: Double) = (v * 100).roundToInt() / 100.0
    }
}

fun SessionEntity.prs(): List<PersonalRecord> =
    runCatching { AppJson.decodeFromString<List<PersonalRecord>>(prsJson) }.getOrDefault(emptyList())

fun SessionFull.volume(): Double = exercises.filter { it.ex.unit == Units.REPS }
    .sumOf { sx -> sx.sets.filter { it.done && !it.warmup && it.reps > 0 }.sumOf { sx.ex.totalLoad(it) * it.reps } }
