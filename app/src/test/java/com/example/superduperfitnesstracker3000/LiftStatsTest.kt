package com.example.superduperfitnesstracker3000

import com.example.superduperfitnesstracker3000.data.ExerciseSet
import com.example.superduperfitnesstracker3000.data.Stats
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LiftStatsTest {
    private val d1 = LocalDate.of(2026, 1, 1)
    private val d2 = d1.plusDays(3)
    private fun set(ex: Long, date: LocalDate, kg: Double, reps: Int) = ExerciseSet(0, ex, date, kg, reps, 0)

    @Test
    fun e1rm() {
        assertEquals(100.0, Stats.e1rm(100.0, 1), 1e-9)
        assertEquals(100.0 * (1 + 5 / 30.0), Stats.e1rm(100.0, 5), 1e-9)
    }

    @Test
    fun strengthIndexAveragesExercisesAndCarriesForward() {
        val sets = listOf(
            set(1, d1, 100.0, 1), // bench baseline 100
            set(2, d1, 0.0, 10),  // pull-ups baseline 10 reps
            set(1, d2, 110.0, 1), // bench +10%
        )
        val index = Stats.strengthIndex(sets)
        assertEquals(listOf(d1, d2), index.map { it.first })
        assertEquals(100.0, index[0].second, 1e-9)
        assertEquals((110.0 + 100.0) / 2, index[1].second, 1e-9) // pull-ups carried forward at 100
    }
}
