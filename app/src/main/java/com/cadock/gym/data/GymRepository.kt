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

    // ───────────── Fichas ─────────────

    fun observeRoutine(id: Long) = rDao.observe(id)

    suspend fun createRoutine(): Long {
        val existing = rDao.getRoutines()
        val used = existing.map { it.letter }.toSet()
        val letter = ('A'..'Z').map { it.toString() }.firstOrNull { it !in used } ?: "?"
        return rDao.insert(
            RoutineEntity(
                letter = letter, title = "Treino $letter", color = ROUTINE_COLORS[existing.size % ROUTINE_COLORS.size],
                position = existing.size,
            )
        )
    }

    suspend fun updateRoutine(r: RoutineEntity) = rDao.update(r)
    suspend fun deleteRoutine(id: Long) = rDao.delete(id)

    suspend fun moveRoutine(id: Long, delta: Int) {
        val list = rDao.getRoutines().toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        java.util.Collections.swap(list, i, j)
        rDao.updateAll(list.mapIndexed { k, r -> r.copy(position = k) })
    }

    suspend fun duplicateRoutine(id: Long): Long? {
        val src = rDao.get(id) ?: return null
        val newId = createRoutine()
        val created = rDao.get(newId)!!.routine
        rDao.update(created.copy(title = src.routine.title + " (cópia)", color = src.routine.color))
        src.sortedItems.forEach { rDao.insertItem(it.copy(id = 0, routineId = newId)) }
        return newId
    }

    suspend fun addItem(routineId: Long, e: ExerciseEntity): Long {
        val r = rDao.get(routineId) ?: return -1
        val cardio = e.muscleGroup == "Cardio"
        val mode = when {
            cardio || e.equipment == "Peso Corporal" -> LoadMode.BODYWEIGHT
            e.equipment == "Halter" -> LoadMode.PER_DUMBBELL
            e.equipment == "Barra" -> LoadMode.PER_SIDE_BAR
            else -> LoadMode.TOTAL
        }
        return rDao.insertItem(
            RoutineItemEntity(
                routineId = routineId, exerciseId = e.id, position = (r.items.maxOfOrNull { it.position } ?: -1) + 1,
                sets = if (cardio) 1 else 3, repMin = if (cardio) 20 else 8, repMax = if (cardio) 25 else 12,
                unit = if (cardio) Units.MIN else Units.REPS, restSec = if (cardio) 0 else 90, loadMode = mode.name,
            )
        )
    }

    suspend fun updateItem(i: RoutineItemEntity) = rDao.updateItem(i)
    suspend fun removeItem(i: RoutineItemEntity) = rDao.deleteItem(i)

    suspend fun moveItem(routineId: Long, itemId: Long, delta: Int) {
        val items = rDao.get(routineId)?.sortedItems?.toMutableList() ?: return
        val i = items.indexOfFirst { it.id == itemId }
        val j = i + delta
        if (i < 0 || j !in items.indices) return
        java.util.Collections.swap(items, i, j)
        rDao.updateItems(items.mapIndexed { k, it -> it.copy(position = k) })
    }

    // ───────────── Treino ativo ─────────────

    suspend fun startSession(routineId: Long): Long = db.withTransaction {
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
            )
        )
        sDao.insertSets(buildSets(exId, item, exerciseId, substituted = exerciseId != item.exerciseId))
    }

    /** Séries pré-preenchidas com o último treino do exercício (ou carga inicial da ficha). */
    private suspend fun buildSets(exId: Long, item: RoutineItemEntity, exerciseId: String, substituted: Boolean): List<SetEntity> {
        val last = sDao.history(exerciseId, -1, 1).firstOrNull()?.validSets.orEmpty()
        return (0 until maxOf(1, item.sets)).map { i ->
            val ls = last.getOrNull(i) ?: last.lastOrNull()
            SetEntity(
                sessionExerciseId = exId, position = i,
                weight = ls?.weight ?: if (substituted) 0.0 else item.startWeight,
                reps = ls?.reps ?: item.repMin,
            )
        }
    }

    suspend fun updateSet(s: SetEntity) = sDao.updateSet(s)

    suspend fun addSet(exId: Long, warmup: Boolean) = db.withTransaction {
        val sets = sDao.getSets(exId)
        if (warmup) {
            val first = sets.firstOrNull()
            sDao.updateSets(sets.map { it.copy(position = it.position + 1) })
            sDao.insertSet(
                SetEntity(
                    sessionExerciseId = exId, position = 0,
                    weight = ((first?.weight ?: 0.0) * 0.5 * 2).roundToInt() / 2.0, reps = 12, warmup = true,
                )
            )
        } else {
            val last = sets.lastOrNull()
            sDao.insertSet(
                SetEntity(sessionExerciseId = exId, position = (last?.position ?: -1) + 1, weight = last?.weight ?: 0.0, reps = last?.reps ?: 10)
            )
        }
    }

    suspend fun removeLastSet(exId: Long) {
        val sets = sDao.getSets(exId)
        if (sets.size > 1) sDao.deleteSet(sets.last())
    }

    suspend fun bumpWeights(exId: Long, step: Double) {
        val sets = sDao.getSets(exId)
        sDao.updateSets(sets.filter { !it.done && !it.warmup }.map { it.copy(weight = round2(it.weight + step)) })
    }

    /** "Máquina ocupada": troca só nesta sessão; a ficha original não muda. */
    suspend fun substitute(sessionExerciseId: Long, newExerciseId: String) = db.withTransaction {
        val ex = sDao.getExercise(sessionExerciseId) ?: return@withTransaction
        val item = ex.routineItemId?.let { rDao.getItem(it) } ?: RoutineItemEntity(
            id = 0, routineId = 0, exerciseId = ex.originalExerciseId, position = ex.position, sets = ex.plannedSets,
            repMin = ex.repMin, repMax = ex.repMax, unit = ex.unit, restSec = ex.restSec, loadMode = ex.loadMode,
            barWeight = ex.barWeight, note = ex.note,
        )
        sDao.deleteSetsOf(ex.id)
        sDao.updateExercise(ex.copy(exerciseId = newExerciseId, name = exercise(newExerciseId).name))
        sDao.insertSets(buildSets(ex.id, item, newExerciseId, substituted = newExerciseId != ex.originalExerciseId))
    }

    suspend fun cancelSession(id: Long) = sDao.delete(id)
    suspend fun deleteSession(id: Long) = sDao.delete(id)

    suspend fun finishSession(id: Long): FinishSummary? {
        val full = sDao.getFull(id) ?: return null
        val prs = mutableListOf<PersonalRecord>()
        var volume = 0.0
        var setsDone = 0
        var planned = 0
        var completed = 0
        for (sx in full.sortedExercises) {
            val valid = sx.sets.filter { it.done && !it.warmup }
            setsDone += valid.size
            // Exercício trocado na "Máquina ocupada" conta normalmente: o plano é da posição na ficha
            val plan = if (sx.ex.plannedSets > 0) sx.ex.plannedSets else sx.sets.count { !it.warmup }.coerceAtLeast(1)
            planned += plan
            completed += minOf(valid.size, plan)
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
        return FinishSummary(done, done.durationSec, setsDone, volume, prs, planned, completed)
    }

    companion object {
        fun round2(v: Double) = (v * 100).roundToInt() / 100.0
    }
}

fun SessionEntity.prs(): List<PersonalRecord> =
    runCatching { AppJson.decodeFromString<List<PersonalRecord>>(prsJson) }.getOrDefault(emptyList())

fun SessionFull.volume(): Double = exercises.filter { it.ex.unit == Units.REPS }
    .sumOf { sx -> sx.sets.filter { it.done && !it.warmup && it.reps > 0 }.sumOf { sx.ex.totalLoad(it) * it.reps } }
