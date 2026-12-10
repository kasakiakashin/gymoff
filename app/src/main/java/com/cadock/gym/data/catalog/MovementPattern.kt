package com.cadock.gym.data.catalog

import com.cadock.gym.data.db.ExerciseEntity

/**
 * Padrão de movimento biomecânico. Usado na "Máquina ocupada" para sugerir substitutos
 * que treinam o mesmo movimento (ex.: Supino reto com barra → Supino reto com halteres / máquina / Smith),
 * em vez de qualquer exercício do mesmo grupo muscular.
 *
 * [isolation] é a mecânica padrão do padrão, usada quando o catálogo não informa "mechanic".
 */
enum class MovementPattern(val label: String, val isolation: Boolean) {
    // Peito
    CHEST_FLAT_PRESS("Supino reto", false),
    CHEST_INCLINE_PRESS("Supino inclinado", false),
    CHEST_DECLINE_PRESS("Supino declinado / paralelas", false),
    CHEST_FLY("Crucifixo / voadora", true),

    // Costas
    BACK_VERTICAL_PULL("Puxada vertical", false),
    BACK_HORIZONTAL_ROW("Remada", false),
    BACK_PULLOVER("Pullover / isolado de costas", true),
    BACK_SHRUG("Encolhimento", true),
    BACK_LOWER("Lombar / extensão de tronco", false),

    // Ombros
    SHOULDER_PRESS("Desenvolvimento", false),
    SHOULDER_LATERAL("Elevação lateral", true),
    SHOULDER_FRONT("Elevação frontal", true),
    SHOULDER_REAR("Crucifixo inverso / posterior", true),

    // Bíceps
    BICEPS_CURL("Rosca direta", true),
    BICEPS_PREACHER("Rosca Scott / concentrada", true),
    BICEPS_HAMMER("Rosca martelo", true),
    FOREARM("Antebraço", true),

    // Tríceps
    TRICEPS_PUSHDOWN("Tríceps polia", true),
    TRICEPS_OVERHEAD("Tríceps francês / testa", true),
    TRICEPS_DIP_CLOSE("Mergulho / supino fechado", false),

    // Pernas
    LEG_SQUAT_PRESS("Agachamento / leg press / hack", false),
    LEG_UNILATERAL("Afundo / búlgaro", false),
    LEG_EXTENSION("Cadeira extensora", true),
    LEG_HAMSTRING("Flexora / stiff", true),
    LEG_HIP_THRUST("Elevação pélvica / glúteo", false),
    LEG_AB_ADDUCTION("Abdutora / adutora", true),
    CALF("Panturrilha", true),

    // Abdômen
    ABS_CRUNCH("Abdominal supra", true),
    ABS_LEG_RAISE("Abdominal infra", true),
    ABS_PLANK("Prancha / estabilidade", true),
    ABS_ROTATION("Oblíquos / rotação", true),

    CARDIO("Cardio", false),

    /** Não reconhecido: cai para "mesmo grupo + mesma mecânica". */
    OTHER("Outro", false),
}

private val CHEST = setOf("Peito")
private val BACK = setOf("Costas")
private val SHOULDERS = setOf("Ombros")
private val ARMS_B = setOf("Bíceps")
private val ARMS_T = setOf("Tríceps")
private val LEGS = setOf("Quadríceps", "Posterior", "Glúteos", "Panturrilha")
private val ABS = setOf("Abdômen")
private val ANY = emptySet<String>()

/** Regra: aplica [pattern] se o grupo do exercício estiver em [groups] (vazio = qualquer) e o texto contiver alguma palavra-chave. */
private class Rule(val pattern: MovementPattern, val groups: Set<String>, vararg val keywords: String)

/** Ordem importa: regras mais específicas primeiro (ex.: "crucifixo inclinado" é crucifixo, não supino inclinado). */
private val RULES = listOf(
    Rule(MovementPattern.CARDIO, setOf("Cardio"), ""),
    Rule(MovementPattern.BACK_SHRUG, ANY, "shrug", "encolhimento"),
    Rule(MovementPattern.BACK_PULLOVER, CHEST + BACK, "pullover", "pull over", "straight arm", "bracos estendidos"),

    // Pernas (antes de ombros/peito, porque "press" e "raise" aparecem em leg press / calf raise)
    Rule(MovementPattern.CALF, ANY, "calf", "panturrilha", "gemeos", "soleo", "donkey"),
    Rule(MovementPattern.LEG_AB_ADDUCTION, ANY, "abduct", "adduct", "abdut", "adut", "hip adduction", "thigh adductor"),
    Rule(MovementPattern.LEG_UNILATERAL, LEGS, "lunge", "afundo", "bulgar", "split squat", "step up", "passada", "avanco", "pistol", "single leg squat", "one leg squat"),
    Rule(MovementPattern.LEG_EXTENSION, ANY, "leg extension", "extensora"),
    Rule(MovementPattern.LEG_HAMSTRING, ANY, "leg curl", "flexora", "hamstring curl", "stiff", "romanian", "rdl", "good morning", "glute ham", "nordic", "deadlift", "levantamento terra"),
    Rule(MovementPattern.LEG_HIP_THRUST, LEGS, "hip thrust", "glute bridge", "bridge", "elevacao pelvica", "kickback", "pull through", "hip extension", "glute"),
    Rule(MovementPattern.LEG_SQUAT_PRESS, ANY, "squat", "agachamento", "leg press", "hack", "sissy", "box squat", "front squat"),
    Rule(MovementPattern.LEG_SQUAT_PRESS, LEGS, "press"),

    // Peito
    Rule(MovementPattern.CHEST_FLY, CHEST, "fly", "flye", "crucifixo", "voador", "voadora", "peck", "pec deck", "crossover", "cross over", "butterfly"),
    Rule(MovementPattern.CHEST_INCLINE_PRESS, CHEST, "incline", "inclinado"),
    Rule(MovementPattern.CHEST_DECLINE_PRESS, CHEST, "decline", "declinado", "dip", "paralela", "mergulho"),
    Rule(MovementPattern.CHEST_FLAT_PRESS, CHEST, "press", "supino", "push up", "pushup", "flexao", "push"),

    // Tríceps (antes de costas/ombros: "close grip bench press", "dip")
    Rule(MovementPattern.TRICEPS_DIP_CLOSE, ARMS_T, "dip", "mergulho", "paralela", "close grip", "fechado", "diamond", "bench press", "push up", "pushup"),
    Rule(MovementPattern.TRICEPS_OVERHEAD, ARMS_T, "overhead", "french", "frances", "skull", "testa", "lying", "deitado", "incline", "seated triceps", "extension"),
    Rule(MovementPattern.TRICEPS_DIP_CLOSE, ARMS_T, "press", "body up"),
    Rule(MovementPattern.TRICEPS_PUSHDOWN, ARMS_T, "pushdown", "push down", "pressdown", "press down", "polia", "corda", "rope", "kickback", "cable", ""),

    // Bíceps / antebraço
    Rule(MovementPattern.FOREARM, ARMS_B, "wrist", "forearm", "punho", "antebraco", "finger", "farmer", "carry", "pinch", "squeeze", "pronation", "supination"),
    Rule(MovementPattern.BICEPS_HAMMER, ARMS_B, "hammer", "martelo", "neutral", "neutra", "cross body", "pinwheel", "reverse"),
    Rule(MovementPattern.BICEPS_PREACHER, ARMS_B, "preacher", "scott", "concentration", "concentrada", "spider", "incline", "inclinado", "machine", "maquina"),
    Rule(MovementPattern.BICEPS_CURL, ARMS_B, "curl", "rosca", ""),

    // Ombros
    Rule(MovementPattern.SHOULDER_REAR, SHOULDERS, "rear", "reverse fly", "back fly", "pull apart", "face pull", "crucifixo inverso", "voador invertido", "posterior", "bent over lateral", "inverso"),
    Rule(MovementPattern.SHOULDER_LATERAL, SHOULDERS, "lateral", "side raise", "upright row", "remada alta"),
    Rule(MovementPattern.SHOULDER_FRONT, SHOULDERS, "front", "frontal"),
    Rule(MovementPattern.SHOULDER_PRESS, SHOULDERS, "press", "desenvolvimento", "arnold", "military", "jerk", "handstand", "push"),

    // Costas
    Rule(MovementPattern.SHOULDER_LATERAL, BACK, "upright"),
    Rule(MovementPattern.BACK_VERTICAL_PULL, BACK, "pulldown", "pull down", "pull up", "pullup", "chin", "puxada", "barra fixa", "lat pull", "muscle up"),
    Rule(MovementPattern.BACK_HORIZONTAL_ROW, BACK, "row", "remada", "cavalinho", "t bar", "seal"),
    Rule(MovementPattern.BACK_LOWER, BACK, "hyperextension", "extensao lombar", "back extension", "superman", "good morning", "deadlift", "terra", "rack pull"),

    // Abdômen
    Rule(MovementPattern.ABS_ROTATION, ABS, "twist", "oblique", "obliquo", "woodchop", "wood chop", "rotation", "rotacao", "side bend", "russian", "windmill", "side"),
    Rule(MovementPattern.ABS_LEG_RAISE, ABS, "leg raise", "knee raise", "leg lift", "elevacao de pernas", "infra", "reverse crunch", "hanging", "flutter", "scissor", "knee tuck", "jackknife"),
    Rule(MovementPattern.ABS_PLANK, ABS, "plank", "prancha", "rollout", "roll out", "ab wheel", "roda", "hollow", "dead bug", "pallof", "bird dog", "carry"),
    Rule(MovementPattern.ABS_CRUNCH, ABS, "crunch", "sit up", "situp", "abdominal", "supra", ""),
)

private val NON_ALNUM = Regex("[^a-z0-9]+")

/** Nome PT + EN + apelidos, sem acento, só letras/números separados por espaço (" supino reto com barra | barbell bench press "). */
private fun textOf(e: ExerciseEntity): String =
    " " + normalize((listOf(e.name, e.nameEn) + e.aliasList).joinToString(" ")).replace(NON_ALNUM, " ") + " "

/** Classifica um exercício pelo nome (PT/EN + apelidos), grupo muscular e músculos primários. */
fun movementPattern(e: ExerciseEntity): MovementPattern {
    val text = textOf(e)
    val group = e.muscleGroup
    for (r in RULES) {
        if (r.groups.isNotEmpty() && group !in r.groups) continue
        // Casa no início de palavra: " chin" não casa com "machine", " row" não casa com "throw"
        if (r.keywords.any { it.isEmpty() || text.contains(" $it") }) return r.pattern
    }
    // Sem palavra-chave: usa o músculo primário para os casos óbvios
    val primary = e.primaryList.firstOrNull()
    return when (primary) {
        "calves" -> MovementPattern.CALF
        "abductors", "adductors" -> MovementPattern.LEG_AB_ADDUCTION
        "forearms" -> MovementPattern.FOREARM
        "traps" -> MovementPattern.BACK_SHRUG
        "lower back" -> MovementPattern.BACK_LOWER
        else -> MovementPattern.OTHER
    }
}

/** "compound" ou "isolation": do catálogo quando existe, senão inferido do padrão de movimento. */
fun mechanicOf(e: ExerciseEntity, pattern: MovementPattern = movementPattern(e)): String =
    e.mechanic.ifBlank { if (pattern.isolation) "isolation" else "compound" }

/**
 * Ordena substitutos para "Máquina ocupada":
 * 1. Mesmo padrão de movimento, equipamento diferente (Supino barra ocupado → halteres, máquina, Smith…)
 * 2. Mesmo padrão de movimento, mesmo equipamento
 * 3. Mesmo grupo muscular e mesma mecânica (composto/isolado)
 * Exercícios que não se encaixam em nenhum nível ficam de fora.
 */
object SubstituteRanker {
    const val SAME_MOVEMENT = 0
    const val SAME_MOVEMENT_SAME_EQUIP = 1
    const val SAME_MECHANIC = 2

    fun tier(busy: ExerciseEntity, busyPattern: MovementPattern, busyMechanic: String, c: ExerciseEntity): Int? {
        val p = movementPattern(c)
        if (busyPattern != MovementPattern.OTHER && p == busyPattern) {
            return if (c.equipment != busy.equipment) SAME_MOVEMENT else SAME_MOVEMENT_SAME_EQUIP
        }
        if (c.muscleGroup == busy.muscleGroup && mechanicOf(c, p) == busyMechanic) return SAME_MECHANIC
        return null
    }

    /** Mantém a ordem de relevância da busca dentro de cada nível (sort estável). */
    fun rank(busy: ExerciseEntity, candidates: List<ExerciseEntity>): List<Pair<ExerciseEntity, Int>> {
        val bp = movementPattern(busy)
        val bm = mechanicOf(busy, bp)
        return candidates.mapNotNull { c -> tier(busy, bp, bm, c)?.let { c to it } }
            .sortedWith(compareBy({ it.second }, { gymFit(it.first) }))
    }

    /** Dentro de cada nível: equipamento de academia primeiro, depois peso corporal, depois o resto (pliometria, strongman…). */
    private fun gymFit(e: ExerciseEntity): Int {
        val equip = when (e.equipment) {
            "Máquina", "Halter", "Barra", "Polia" -> 0
            "Peso Corporal" -> 1
            else -> 2
        }
        val sport = if (e.category in setOf("plyometrics", "strongman", "olympic weightlifting")) 3 else 0
        return equip + sport
    }
}
