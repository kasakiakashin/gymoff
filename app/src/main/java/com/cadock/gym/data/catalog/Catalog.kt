package com.cadock.gym.data.catalog

import android.content.Context
import com.cadock.gym.data.db.ExerciseEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.Normalizer

val AppJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
    encodeDefaults = true
}

@Serializable
data class RawExercise(
    val id: String,
    val name: String,
    val force: String? = null,
    val level: String? = null,
    val mechanic: String? = null,
    val equipment: String? = null,
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    val category: String? = null,
    val images: List<String> = emptyList(),
)

val MUSCLE_GROUPS = listOf("Peito", "Costas", "Ombros", "Bíceps", "Tríceps", "Quadríceps", "Posterior", "Glúteos", "Panturrilha", "Abdômen", "Cardio")
val EQUIPMENTS = listOf("Máquina", "Halter", "Barra", "Polia", "Peso Corporal", "Outros")

private val MUSCLE_MAP = mapOf(
    "chest" to "Peito", "lats" to "Costas", "middle back" to "Costas", "lower back" to "Costas", "traps" to "Costas",
    "shoulders" to "Ombros", "neck" to "Ombros", "biceps" to "Bíceps", "forearms" to "Bíceps", "triceps" to "Tríceps",
    "quadriceps" to "Quadríceps", "hamstrings" to "Posterior", "glutes" to "Glúteos", "abductors" to "Glúteos",
    "adductors" to "Glúteos", "calves" to "Panturrilha", "abdominals" to "Abdômen",
)
private val EQUIP_MAP = mapOf(
    "machine" to "Máquina", "dumbbell" to "Halter", "barbell" to "Barra", "e-z curl bar" to "Barra",
    "cable" to "Polia", "body only" to "Peso Corporal",
)
private val MUSCLE_PT = mapOf(
    "chest" to "peito", "lats" to "dorsal", "middle back" to "meio das costas", "lower back" to "lombar",
    "traps" to "trapézio", "shoulders" to "ombros", "neck" to "pescoço", "biceps" to "bíceps", "forearms" to "antebraço",
    "triceps" to "tríceps", "quadriceps" to "quadríceps", "hamstrings" to "posterior de coxa", "glutes" to "glúteos",
    "abductors" to "abdutores", "adductors" to "adutores", "calves" to "panturrilha", "abdominals" to "abdômen",
)

fun musclePt(m: String) = MUSCLE_PT[m] ?: m

fun normalize(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().trim()

fun buildSearchText(name: String, nameEn: String, aliases: List<String>) =
    normalize((listOf(name, nameEn) + aliases).joinToString(" | "))

/** Versão do catálogo embutido: aumente para re-popular após mudar traduções. */
const val CATALOG_VERSION = 4

object CatalogLoader {
    fun parseJson(text: String): List<ExerciseEntity> {
        val raw = AppJson.decodeFromString<List<RawExercise>>(text)
        return raw.map { it.toEntity() }
    }

    fun loadFromAssets(context: Context): List<ExerciseEntity> {
        val text = context.assets.open("exercises.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseJson(text)
    }

    private fun RawExercise.toEntity(): ExerciseEntity {
        val tr = TRANSLATIONS[id]
        val group = tr?.group ?: if (category == "cardio") "Cardio" else MUSCLE_MAP[primaryMuscles.firstOrNull()] ?: "Outros"
        val ptName = tr?.pt ?: name
        val aliases = tr?.aliases ?: emptyList()
        return ExerciseEntity(
            id = id,
            name = ptName,
            nameEn = name,
            aliases = ExerciseEntity.join(aliases),
            searchText = buildSearchText(ptName, name, aliases),
            muscleGroup = group,
            equipment = tr?.equipment ?: EQUIP_MAP[equipment] ?: "Outros",
            category = category ?: "strength",
            mechanic = tr?.mechanic ?: mechanic ?: "",
            level = level,
            primaryMuscles = ExerciseEntity.join(primaryMuscles),
            secondaryMuscles = ExerciseEntity.join(secondaryMuscles),
            instructions = ExerciseEntity.join(instructions),
            tips = ExerciseEntity.join(tr?.tips ?: emptyList()),
            remoteImages = ExerciseEntity.join(images),
            isCustom = false,
            translated = tr != null,
        )
    }
}
