package com.cadock.gym.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable

/** Catálogo (open-source + personalizados). Listas guardadas como texto separado por SEP. */
@Serializable
@Entity(
    tableName = "exercises",
    indices = [Index("muscleGroup"), Index("equipment"), Index("searchText"), Index("isCustom")],
)
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameEn: String = "",
    val aliases: String = "",
    val userAliases: String = "",
    val searchText: String = "",
    val muscleGroup: String = "Outros",
    val equipment: String = "Outros",
    val category: String = "strength",
    /** "compound" | "isolation" | "" (desconhecido) — vem do free-exercise-db. */
    val mechanic: String = "",
    val level: String? = null,
    val primaryMuscles: String = "",
    val secondaryMuscles: String = "",
    val instructions: String = "",
    val tips: String = "",
    val remoteImages: String = "",
    val isCustom: Boolean = false,
    val translated: Boolean = false,
    val userImageCount: Int = 0,
    val updatedAt: Long = 0,
) {
    val aliasList get() = split(aliases) + split(userAliases)
    val tipList get() = split(tips)
    val instructionList get() = split(instructions)
    val remoteImageList get() = split(remoteImages)
    val primaryList get() = split(primaryMuscles)
    val secondaryList get() = split(secondaryMuscles)

    companion object {
        const val SEP = "\u001F"
        fun split(s: String) = if (s.isBlank()) emptyList() else s.split(SEP).filter { it.isNotBlank() }
        fun join(l: List<String>) = l.filter { it.isNotBlank() }.joinToString(SEP)
    }
}

@Serializable
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val letter: String,
    val title: String,
    val color: Long,
    val position: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "routine_items",
    foreignKeys = [ForeignKey(RoutineEntity::class, ["id"], ["routineId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("routineId"), Index("exerciseId")],
)
data class RoutineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseId: String,
    val position: Int,
    val sets: Int = 3,
    val repMin: Int = 8,
    val repMax: Int = 12,
    val unit: String = Units.REPS,
    val restSec: Int = 90,
    val loadMode: String = LoadMode.TOTAL.name,
    val barWeight: Double = 20.0,
    /** Carga mínima (piso), na unidade do modo de carga. Nome antigo mantido para não quebrar backups. */
    val startWeight: Double = 0.0,
    val note: String = "",
    /** Carga máxima (teto). 0 = não informada. */
    val maxWeight: Double = 0.0,
) {
    /** Se só um dos dois foi preenchido, piso e teto são iguais. */
    val loadMin: Double get() = if (startWeight > 0) startWeight else maxWeight
    val loadMax: Double get() = if (maxWeight > 0) maxOf(maxWeight, loadMin) else startWeight
}

@Serializable
@Entity(tableName = "sessions", indices = [Index("status"), Index("startedAt"), Index("finishedAt")])
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long?,
    val letter: String,
    val title: String,
    val color: Long,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val status: String = STATUS_ACTIVE,
    val durationSec: Long = 0,
    val prsJson: String = "",
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_DONE = "DONE"
    }
}

@Serializable
@Entity(
    tableName = "session_exercises",
    foreignKeys = [ForeignKey(SessionEntity::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SessionExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val routineItemId: Long?,
    val exerciseId: String,
    val originalExerciseId: String,
    val name: String,
    val position: Int,
    val loadMode: String,
    val barWeight: Double,
    val repMin: Int,
    val repMax: Int,
    val unit: String,
    val restSec: Int,
    val note: String,
    val plannedSets: Int,
    /** Faixa alvo da ficha (unidade do modo de carga). 0/0 = sem faixa (ex.: exercício trocado). */
    val minWeight: Double = 0.0,
    val maxWeight: Double = 0.0,
) {
    val substituted get() = exerciseId != originalExerciseId

    /** Carga real da série: "por lado"/"por halter" × 2 (+ barra). Volume e recordes usam este valor. */
    fun totalLoad(s: SetEntity) = LoadMode.of(loadMode).total(s.weight, barWeight)
}

@Serializable
@Entity(
    tableName = "sets",
    foreignKeys = [ForeignKey(SessionExerciseEntity::class, ["id"], ["sessionExerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionExerciseId")],
)
data class SetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionExerciseId: Long,
    val position: Int,
    val weight: Double,
    val reps: Int,
    val warmup: Boolean = false,
    val done: Boolean = false,
    val doneAt: Long? = null,
    /** Sub-série de drop-set: carga reduzida, feita sem descanso logo após a série anterior. */
    val dropSet: Boolean = false,
)

// ───── Relações ─────

data class RoutineWithItems(
    @Embedded val routine: RoutineEntity,
    @Relation(parentColumn = "id", entityColumn = "routineId") val items: List<RoutineItemEntity>,
) {
    val sortedItems get() = items.sortedBy { it.position }
}

data class SessionExerciseWithSets(
    @Embedded val ex: SessionExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionExerciseId") val sets: List<SetEntity>,
) {
    val sortedSets get() = sets.sortedBy { it.position }
}

data class SessionFull(
    @Embedded val session: SessionEntity,
    @Relation(entity = SessionExerciseEntity::class, parentColumn = "id", entityColumn = "sessionId")
    val exercises: List<SessionExerciseWithSets>,
) {
    val sortedExercises get() = exercises.sortedBy { it.ex.position }
}

/** Uma execução passada de um exercício (com a data do treino). */
data class ExerciseHistory(
    @Embedded val ex: SessionExerciseEntity,
    val finishedAt: Long,
    @Relation(parentColumn = "id", entityColumn = "sessionExerciseId") val sets: List<SetEntity>,
) {
    val sortedSets get() = sets.sortedBy { it.position }
    val doneSets get() = sortedSets.filter { it.done }
    /** Séries válidas para volume/recorde (inclui drops). */
    val validSets get() = sortedSets.filter { it.done && !it.warmup }
    /** Séries de trabalho "de verdade" (sem aquecimento e sem drop): base do pré-preenchimento e da meta. */
    val workSets get() = sortedSets.filter { it.done && !it.warmup && !it.dropSet }
    val dropSets get() = sortedSets.filter { it.done && it.dropSet }

    /** Carga de uma série antiga na unidade usada hoje (o modo de carga pode ter mudado desde então). */
    fun weightIn(s: SetEntity, loadMode: String, bar: Double): Double? =
        LoadMode.convert(s.weight, LoadMode.of(ex.loadMode), ex.barWeight, LoadMode.of(loadMode), bar)

    /** "60×8", "DROP 48×8", "12 reps" (peso corporal) ou "30 seg". Cargas em kg totais. */
    fun describe(s: SetEntity): String {
        val tag = when {
            s.warmup -> "AQ "
            s.dropSet -> "DROP "
            else -> ""
        }
        val weighted = ex.unit == Units.REPS && LoadMode.of(ex.loadMode) != LoadMode.BODYWEIGHT
        return tag + if (weighted) "${com.cadock.gym.ui.components.fmtKg(ex.totalLoad(s))}×${s.reps}" else "${s.reps} ${Units.label(ex.unit)}"
    }
}

object Units {
    const val REPS = "reps"
    const val MIN = "min"
    const val SEC = "sec"
    fun label(u: String) = when (u) { MIN -> "min"; SEC -> "seg"; else -> "reps" }
}

enum class LoadMode(val label: String, val short: String) {
    PER_SIDE_BAR("Por lado + barra", "/lado + barra"),
    PER_SIDE("Por lado", "/lado"),
    PER_DUMBBELL("Por halter", "/halter"),
    TOTAL("Carga total", "total"),
    BODYWEIGHT("Peso corporal", "");

    fun total(weight: Double, bar: Double) = when (this) {
        PER_SIDE_BAR -> weight * 2 + bar
        PER_SIDE, PER_DUMBBELL -> weight * 2
        else -> weight
    }

    /** Inverso de [total]: carga total → valor digitado (por lado / por halter / total). */
    fun fromTotal(total: Double, bar: Double) = when (this) {
        PER_SIDE_BAR -> ((total - bar) / 2).coerceAtLeast(0.0)
        PER_SIDE, PER_DUMBBELL -> total / 2
        else -> total
    }

    companion object {
        fun of(s: String) = entries.firstOrNull { it.name == s } ?: TOTAL

        /** Modo natural de um equipamento (usado ao adicionar ou trocar exercício). */
        fun defaultFor(muscleGroup: String, equipment: String) = when {
            muscleGroup == "Cardio" || equipment == "Peso Corporal" -> BODYWEIGHT
            equipment == "Halter" -> PER_DUMBBELL
            equipment == "Barra" -> PER_SIDE_BAR
            else -> TOTAL
        }

        /**
         * Leva uma carga digitada num modo para outro mantendo o peso real (ex.: 60 kg total → 20 kg por lado + barra de 20).
         * Null quando não há equivalência (peso corporal).
         */
        fun convert(weight: Double, from: LoadMode, fromBar: Double, to: LoadMode, toBar: Double): Double? = when {
            to == BODYWEIGHT -> 0.0
            from == BODYWEIGHT -> null
            from == to -> weight
            else -> Math.round(to.fromTotal(from.total(weight, fromBar), toBar) * 2) / 2.0
        }
    }
}
