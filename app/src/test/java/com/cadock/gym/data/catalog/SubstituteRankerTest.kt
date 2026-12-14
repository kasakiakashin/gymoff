package com.cadock.gym.data.catalog

import com.cadock.gym.data.db.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class SubstituteRankerTest {

    companion object {
        private lateinit var catalog: List<ExerciseEntity>
        private lateinit var byId: Map<String, ExerciseEntity>

        @JvmStatic
        @BeforeClass
        fun loadCatalog() {
            val candidates = listOf(
                File("src/main/assets/exercises.json"),
                File("app/src/main/assets/exercises.json"),
            )
            val file = candidates.first { it.exists() }
            catalog = CatalogLoader.parseJson(file.readText(Charsets.UTF_8))
                .filter { it.category != "stretching" }
            byId = catalog.associateBy { it.id }
        }
    }

    @Test
    fun keyTranslationsExistInPtBr() {
        val dumbbellSquat = byId.getValue("Dumbbell_Squat")
        assertTrue(dumbbellSquat.translated)
        assertEquals("Agachamento com halteres", dumbbellSquat.name)
        assertEquals("Halter", dumbbellSquat.equipment)

        val gobletSquat = byId.getValue("Goblet_Squat")
        assertTrue(gobletSquat.translated)
        assertEquals("Agachamento Goblet", gobletSquat.name)
        assertEquals("Halter", gobletSquat.equipment)

        val highRow = byId.getValue("Leverage_High_Row")
        assertTrue(highRow.translated)
        assertEquals("Puxada articulada", highRow.name)
        assertEquals(MovementPattern.BACK_VERTICAL_PULL, movementPattern(highRow))
    }

    @Test
    fun pulleyFrentePrioritizesCableAndMachineOverBodyweightAndExcludesObscure() {
        val busy = byId.getValue("Wide-Grip_Lat_Pulldown")
        val ranked = SubstituteRanker.rank(busy, catalog)
        val ids = ranked.map { it.first.id }

        assertTrue("Expected 4..10 direct equivalents, got ${ranked.size}: $ids", ranked.size in 4..10)
        assertFalse(busy.id in ids)

        // Obscure / rehab / band variations must be excluded
        val forbidden = listOf(
            "Gironda_Sternum_Chins",
            "Rocky_Pull-Ups_Pulldowns",
            "Scapular_Pull-Up",
            "Side_To_Side_Chins",
            "Band_Assisted_Pull-Up",
        )
        for (bad in forbidden) {
            assertFalse("Forbidden exercise $bad appeared in $ids", bad in ids)
        }

        // All results must be same movement + same mechanic + PT-BR
        val bp = movementPattern(busy)
        val bm = mechanicOf(busy, bp)
        for ((e, _) in ranked) {
            assertEquals(bp, movementPattern(e))
            assertEquals(bm, mechanicOf(e))
            assertTrue("Expected translated exercise, got ${e.id}", e.translated)
        }

        // Machine & Cable variations must rank above Bodyweight (Barra fixa / Barra fixa supinada)
        val lastCableOrMachine = ranked.indexOfLast { it.first.equipment in setOf("Polia", "Máquina") }
        val firstBodyweight = ranked.indexOfFirst { it.first.equipment == "Peso Corporal" }
        assertTrue("Expected cable/machine suggestions in $ids", lastCableOrMachine >= 0)
        assertTrue("Expected bodyweight last: lastCableOrMachine=$lastCableOrMachine, firstBodyweight=$firstBodyweight, list=$ids",
            firstBodyweight == -1 || lastCableOrMachine < firstBodyweight)

        // Expected practical equivalents present
        assertTrue("V-Bar_Pulldown" in ids)
        assertTrue("Underhand_Cable_Pulldowns" in ids)
        assertTrue("Close-Grip_Front_Lat_Pulldown" in ids)
        assertTrue("Leverage_High_Row" in ids)
    }

    @Test
    fun barbellSquatExcludesActiveWorkoutExercisesAndPrioritizesMachineAndDumbbell() {
        val busy = byId.getValue("Barbell_Squat")
        val activeWorkout = setOf("Barbell_Squat", "Leg_Press", "Leg_Extensions", "Lying_Leg_Curls")
        val ranked = SubstituteRanker.rank(busy, catalog, excludeIds = activeWorkout)
        val ids = ranked.map { it.first.id }

        assertTrue("Expected 5..10 direct equivalents, got ${ranked.size}: $ids", ranked.size in 5..10)
        assertFalse("Leg_Press is already in active workout", "Leg_Press" in ids)
        assertFalse("Chair_Squat must be excluded", "Chair_Squat" in ids)

        // Machine/Smith/Dumbbell must precede Barbell and Bodyweight
        val lastMachineOrDumbbell = ranked.indexOfLast { it.first.equipment in setOf("Máquina", "Halter") }
        val firstBarbell = ranked.indexOfFirst { it.first.equipment == "Barra" }
        val firstBodyweight = ranked.indexOfFirst { it.first.equipment == "Peso Corporal" }
        assertTrue(lastMachineOrDumbbell >= 0)
        if (firstBarbell >= 0) assertTrue("Machine/Halter before Barbell: $ids", lastMachineOrDumbbell < firstBarbell)
        if (firstBodyweight >= 0) assertTrue("Machine/Halter before Bodyweight: $ids", lastMachineOrDumbbell < firstBodyweight)

        assertTrue("Smith_Machine_Squat" in ids)
        assertTrue("Hack_Squat" in ids)
        assertTrue("Dumbbell_Squat" in ids)
        assertTrue("Goblet_Squat" in ids)
    }

    @Test
    fun barbellBenchPressPrioritizesMachineSmithAndDumbbells() {
        val busy = byId.getValue("Barbell_Bench_Press_-_Medium_Grip")
        val ranked = SubstituteRanker.rank(busy, catalog)
        val ids = ranked.map { it.first.id }

        assertTrue("Expected 4..10 direct equivalents, got ${ranked.size}: $ids", ranked.size in 4..10)
        assertTrue("Machine_Bench_Press" in ids)
        assertTrue("Smith_Machine_Bench_Press" in ids)
        assertTrue("Dumbbell_Bench_Press" in ids)

        val firstBodyweight = ranked.indexOfFirst { it.first.equipment == "Peso Corporal" }
        val lastMachineOrDumbbell = ranked.indexOfLast { it.first.equipment in setOf("Máquina", "Halter") }
        assertTrue(lastMachineOrDumbbell >= 0)
        if (firstBodyweight >= 0) assertTrue(lastMachineOrDumbbell < firstBodyweight)
    }

    @Test
    fun allTranslatedExercisesRespectStrictCutoffAndCap() {
        val translated = catalog.filter { it.translated }
        for (busy in translated) {
            val bp = movementPattern(busy)
            val bm = mechanicOf(busy, bp)
            val ranked = SubstituteRanker.rank(busy, catalog)
            assertTrue("${busy.id} returned ${ranked.size} > ${SubstituteRanker.MAX_DIRECT_RESULTS}",
                ranked.size <= SubstituteRanker.MAX_DIRECT_RESULTS)
            for ((e, _) in ranked) {
                assertFalse("${busy.id} returned itself", e.id == busy.id)
                assertEquals("${busy.id} -> ${e.id} pattern mismatch", bp, movementPattern(e))
                assertEquals("${busy.id} -> ${e.id} mechanic mismatch", bm, mechanicOf(e))
            }
        }
    }

    @Test
    fun ptBrAlwaysRanksAboveUntranslatedCleanFallback() {
        val busy = byId.getValue("Front_Dumbbell_Raise")
        val ranked = SubstituteRanker.rank(busy, catalog)
        val lastTranslated = ranked.indexOfLast { it.first.translated }
        val firstUntranslated = ranked.indexOfFirst { !it.first.translated }
        if (lastTranslated >= 0 && firstUntranslated >= 0) {
            assertTrue("Translated must always precede untranslated", lastTranslated < firstUntranslated)
        }
    }
}
