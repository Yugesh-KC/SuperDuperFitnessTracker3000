package com.example.superduperfitnesstracker3000

import com.example.superduperfitnesstracker3000.data.Exercise
import com.example.superduperfitnesstracker3000.data.ExerciseSet
import com.example.superduperfitnesstracker3000.data.Stats
import com.example.superduperfitnesstracker3000.data.TargetPeriod
import com.example.superduperfitnesstracker3000.data.TargetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    private val monday = LocalDate.of(2026, 12, 21)
    private fun exercise(count: Int, period: TargetPeriod = TargetPeriod.WEEK) = Exercise(1, "Squat", 0, count, period)

    @Test
    fun noTargetHasNoProgress() {
        assertNull(Stats.targetProgress(exercise(0), emptyList(), monday))
    }

    @Test
    fun weeklyTargetCountsTrainingDaysInCurrentWeekOnly() {
        val sets = listOf(
            set(1, monday.minusDays(1), 100.0, 5), // previous week
            set(1, monday, 100.0, 5),
            set(1, monday, 100.0, 5),              // same day counts once
            set(1, monday.plusDays(2), 100.0, 5),
            set(2, monday.plusDays(1), 50.0, 5),   // other exercise
        )
        val p = Stats.targetProgress(exercise(3), sets, monday.plusDays(2))!!
        assertEquals(2, p.done)
        assertEquals(1, p.remaining)
        assertEquals(5, p.daysLeft) // Wed..Sun
        assertEquals(TargetStatus.TODO, p.status)
    }

    @Test
    fun statusTurnsBehindWhenRemainingDaysRunOut() {
        val friday = monday.plusDays(4)
        assertEquals(TargetStatus.BEHIND, Stats.targetProgress(exercise(3), emptyList(), friday)!!.status)
        // Trained today with one left on Sunday: no free day remains.
        val sunday = monday.plusDays(6)
        val sets = listOf(set(1, monday, 100.0, 5), set(1, sunday, 100.0, 5))
        assertEquals(TargetStatus.BEHIND, Stats.targetProgress(exercise(3), sets, sunday)!!.status)
        assertEquals(TargetStatus.DONE, Stats.targetProgress(exercise(2), sets, sunday)!!.status)
    }

    @Test
    fun monthlyTargetUsesCalendarMonth() {
        val sets = listOf(set(1, LocalDate.of(2026, 11, 30), 100.0, 5), set(1, LocalDate.of(2026, 12, 1), 100.0, 5))
        val p = Stats.targetProgress(exercise(4, TargetPeriod.MONTH), sets, LocalDate.of(2026, 12, 26))!!
        assertEquals(1, p.done)
        assertEquals(6, p.daysLeft) // 26..31
        assertEquals(TargetStatus.TODO, p.status)
    }
}
