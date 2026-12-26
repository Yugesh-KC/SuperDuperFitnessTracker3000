package com.example.superduperfitnesstracker3000.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DailyNutrition(
    val date: LocalDate,
    val total: Nutrition,
    val itemCount: Int,
    val pendingCount: Int,
) {
    /** True if at least one item that day has nutrition values. */
    val hasData get() = itemCount > pendingCount
}

data class WeeklySummary(
    val weekStart: LocalDate,
    val avgWeight: Double?,
    val weighIns: Int,
    val avgCalories: Double?,
    val avgProtein: Double?,
    val daysLogged: Int,
)

/** All sets of one exercise on one day. */
data class LiftSession(val date: LocalDate, val sets: List<ExerciseSet>) {
    val topWeight get() = sets.maxOf { it.weightKg }
    val bestE1rm get() = sets.maxOf { Stats.e1rm(it.weightKg, it.reps) }
    val bestReps get() = sets.maxOf { it.reps }
    val volume get() = sets.sumOf { it.weightKg * it.reps }
    val totalReps get() = sets.sumOf { it.reps }
}

enum class TargetStatus {
    /** Target met for the current period. */
    DONE,
    /** Sessions still to do, with enough days left to spread them out. */
    TODO,
    /** Sessions left to do on (nearly) every remaining day of the period, or more than days remain. */
    BEHIND,
}

/** Progress toward an exercise's frequency target in the period containing today. */
data class TargetProgress(
    val done: Int,
    val target: Int,
    val period: TargetPeriod,
    /** Days left in the period, today included. */
    val daysLeft: Int,
    val trainedToday: Boolean,
) {
    val remaining get() = (target - done).coerceAtLeast(0)
    val status get() = when {
        remaining == 0 -> TargetStatus.DONE
        // A day already trained can't hold another session, so it doesn't count as available.
        remaining >= daysLeft - (if (trainedToday) 1 else 0) -> TargetStatus.BEHIND
        else -> TargetStatus.TODO
    }
}

object Stats {

    /** Estimated one-rep max (Epley). */
    fun e1rm(weightKg: Double, reps: Int): Double = if (reps <= 1) weightKg else weightKg * (1 + reps / 30.0)

    /** Sessions (one per training day) for the given sets of a single exercise, oldest first. */
    fun liftSessions(sets: List<ExerciseSet>): List<LiftSession> =
        sets.groupBy { it.date }.map { (date, s) -> LiftSession(date, s) }.sortedBy { it.date }

    /** Exercises where no set ever had added weight are tracked by reps instead of estimated 1RM. */
    fun isBodyweight(sets: List<ExerciseSet>) = sets.all { it.weightKg == 0.0 }

    /** The number progress is judged by: best estimated 1RM, or best reps for bodyweight exercises. */
    fun sessionScore(session: LiftSession, bodyweight: Boolean): Double =
        if (bodyweight) session.bestReps.toDouble() else session.bestE1rm

    /**
     * Overall strength index per training day: for every exercise trained on or before that day,
     * its latest session score relative to its first session (first = 100), averaged across exercises.
     */
    fun strengthIndex(sets: List<ExerciseSet>): List<Pair<LocalDate, Double>> {
        val perExercise = sets.groupBy { it.exerciseId }.values.map { s ->
            val bw = isBodyweight(s)
            liftSessions(s).map { it.date to sessionScore(it, bw) }
        }.filter { it.first().second > 0 }
        val dates = perExercise.flatMap { e -> e.map { it.first } }.distinct().sorted()
        return dates.map { d ->
            val ratios = perExercise.mapNotNull { e ->
                val latest = e.lastOrNull { it.first <= d } ?: return@mapNotNull null
                latest.second / e.first().second
            }
            d to ratios.average() * 100
        }
    }

    fun dailyNutrition(foods: List<FoodEntry>): List<DailyNutrition> =
        foods.groupBy { it.date }
            .map { (date, items) ->
                DailyNutrition(
                    date = date,
                    total = items.mapNotNull { it.nutrition }.fold(Nutrition.ZERO, Nutrition::plus),
                    itemCount = items.size,
                    pendingCount = items.count { !it.isCalculated },
                )
            }
            .sortedBy { it.date }

    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** First day of the target period containing [date] (weeks start on Monday). */
    fun periodStart(date: LocalDate, period: TargetPeriod): LocalDate = when (period) {
        TargetPeriod.WEEK -> weekStart(date)
        TargetPeriod.MONTH -> date.withDayOfMonth(1)
    }

    /** Progress toward [exercise]'s target this period, counting training days; null if it has no target. */
    fun targetProgress(exercise: Exercise, sets: List<ExerciseSet>, today: LocalDate): TargetProgress? {
        if (!exercise.hasTarget) return null
        val start = periodStart(today, exercise.targetPeriod)
        val end = when (exercise.targetPeriod) {
            TargetPeriod.WEEK -> start.plusDays(6)
            TargetPeriod.MONTH -> start.plusMonths(1).minusDays(1)
        }
        val days = sets.filter { it.exerciseId == exercise.id && it.date in start..end }.map { it.date }.toSet()
        return TargetProgress(
            done = days.size,
            target = exercise.targetCount,
            period = exercise.targetPeriod,
            daysLeft = (end.toEpochDay() - today.toEpochDay() + 1).toInt(),
            trainedToday = today in days,
        )
    }

    /** Weekly (Monday-start) averages, newest week first. Only days with calculated food count toward intake averages. */
    fun weeklySummaries(weights: List<WeightEntry>, foods: List<FoodEntry>): List<WeeklySummary> {
        val weightsByWeek = weights.groupBy { weekStart(it.date) }
        val daysByWeek = dailyNutrition(foods).filter { it.hasData }.groupBy { weekStart(it.date) }
        return (weightsByWeek.keys + daysByWeek.keys).distinct().sortedDescending().map { week ->
            val w = weightsByWeek[week].orEmpty()
            val d = daysByWeek[week].orEmpty()
            WeeklySummary(
                weekStart = week,
                avgWeight = w.map { it.kg }.averageOrNull(),
                weighIns = w.size,
                avgCalories = d.map { it.total.calories }.averageOrNull(),
                avgProtein = d.map { it.total.protein }.averageOrNull(),
                daysLogged = d.size,
            )
        }
    }

    /** Time-based moving average: each point is the mean of all weigh-ins in the [windowDays] days ending on that date. */
    fun movingAverage(weights: List<WeightEntry>, windowDays: Long = 7): List<WeightEntry> {
        val sorted = weights.sortedBy { it.date }
        return sorted.map { e ->
            val from = e.date.minusDays(windowDays - 1)
            val window = sorted.filter { it.date in from..e.date }
            WeightEntry(e.date, window.map { it.kg }.average())
        }
    }

    fun averageBetween(weights: List<WeightEntry>, from: LocalDate, to: LocalDate): Double? =
        weights.filter { it.date in from..to }.map { it.kg }.averageOrNull()

    /** Linear-regression slope over the given entries, in kg per week. Needs at least 2 distinct days. */
    fun trendPerWeek(weights: List<WeightEntry>): Double? {
        if (weights.size < 2) return null
        val xs = weights.map { it.date.toEpochDay().toDouble() }
        val ys = weights.map { it.kg }
        val mx = xs.average()
        val my = ys.average()
        val denom = xs.sumOf { (it - mx) * (it - mx) }
        if (denom == 0.0) return null
        val slope = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / denom
        return slope * 7
    }

    fun List<Double>.averageOrNull(): Double? = if (isEmpty()) null else average()
}
