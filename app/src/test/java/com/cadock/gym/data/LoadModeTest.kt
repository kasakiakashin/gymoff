package com.cadock.gym.data

import com.cadock.gym.data.db.ExerciseHistory
import com.cadock.gym.data.db.LoadMode
import com.cadock.gym.data.db.SessionExerciseEntity
import com.cadock.gym.data.db.SetEntity
import com.cadock.gym.data.db.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoadModeTest {

    private fun history(mode: LoadMode, unit: String = Units.REPS, bar: Double = 20.0, vararg sets: SetEntity) = ExerciseHistory(
        SessionExerciseEntity(
            sessionId = 1, routineItemId = null, exerciseId = "x", originalExerciseId = "x", name = "X", position = 0,
            loadMode = mode.name, barWeight = bar, repMin = 8, repMax = 12, unit = unit, restSec = 60, note = "", plannedSets = 3,
        ),
        finishedAt = 0, sets = sets.toList(),
    )

    private fun set(weight: Double, reps: Int, drop: Boolean = false, warmup: Boolean = false) =
        SetEntity(sessionExerciseId = 1, position = 0, weight = weight, reps = reps, done = true, dropSet = drop, warmup = warmup)

    @Test
    fun convertKeepsRealLoad() {
        assertEquals(20.0, LoadMode.convert(60.0, LoadMode.TOTAL, 0.0, LoadMode.PER_SIDE_BAR, 20.0)!!, 0.0)
        assertEquals(60.0, LoadMode.convert(20.0, LoadMode.PER_SIDE_BAR, 20.0, LoadMode.TOTAL, 0.0)!!, 0.0)
        assertEquals(22.5, LoadMode.convert(22.5, LoadMode.PER_DUMBBELL, 0.0, LoadMode.PER_SIDE, 0.0)!!, 0.0)
    }

    @Test
    fun convertNeverGoesNegativeAndHandlesBodyweight() {
        assertEquals(0.0, LoadMode.convert(10.0, LoadMode.TOTAL, 0.0, LoadMode.PER_SIDE_BAR, 20.0)!!, 0.0)
        assertEquals(0.0, LoadMode.convert(50.0, LoadMode.TOTAL, 0.0, LoadMode.BODYWEIGHT, 0.0)!!, 0.0)
        assertNull(LoadMode.convert(0.0, LoadMode.BODYWEIGHT, 0.0, LoadMode.TOTAL, 0.0))
    }

    @Test
    fun describeUsesRealLoadAndTags() {
        val bar = set(20.0, 12)
        assertEquals("60×12", history(LoadMode.PER_SIDE_BAR, sets = arrayOf(bar)).describe(bar))
        val drop = set(48.0, 10, drop = true)
        assertEquals("DROP 48×10", history(LoadMode.TOTAL, sets = arrayOf(drop)).describe(drop))
        val body = set(0.0, 13)
        assertEquals("13 reps", history(LoadMode.BODYWEIGHT, sets = arrayOf(body)).describe(body))
        val hold = set(0.0, 30)
        assertEquals("30 seg", history(LoadMode.TOTAL, unit = Units.SEC, sets = arrayOf(hold)).describe(hold))
    }
}
