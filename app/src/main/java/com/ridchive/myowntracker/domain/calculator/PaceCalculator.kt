package com.ridchive.myowntracker.domain.calculator

import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.domain.model.HabitPaceSnapshot
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.domain.model.PaceStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Pure domain calculator for Running Pace Target (Target Berjalan), Monday–Sunday weeks,
 * DAILY activeDays (M T W T F S S), overflow-capable percentage (> 100%),
 * and color thresholds (>= 95% Green, 70–94.9% Amber, < 70% Red).
 */
object PaceCalculator {

    const val GREEN_THRESHOLD = 95.0
    const val AMBER_THRESHOLD = 70.0

    fun startOfWeek(date: LocalDate): LocalDate {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    fun endOfWeek(date: LocalDate): LocalDate {
        return startOfWeek(date).plusDays(6)
    }

    fun countWeeksInclusive(startDate: LocalDate, endDate: LocalDate): Int {
        if (endDate.isBefore(startDate)) return 0
        val startMonday = startOfWeek(startDate)
        val endMonday = startOfWeek(endDate)
        return ChronoUnit.WEEKS.between(startMonday, endMonday).toInt() + 1
    }

    fun countMonthsInclusive(startDate: LocalDate, endDate: LocalDate): Int {
        if (endDate.isBefore(startDate)) return 0
        val startYm = YearMonth.from(startDate)
        val endYm = YearMonth.from(endDate)
        return ChronoUnit.MONTHS.between(startYm, endYm).toInt() + 1
    }

    fun countActiveDaysInclusive(
        startDate: LocalDate,
        endDate: LocalDate,
        activeDays: Set<Int>
    ): Int {
        if (endDate.isBefore(startDate) || activeDays.isEmpty()) return 0
        val totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1
        val fullWeeks = totalDays / 7
        val remainderDays = (totalDays % 7).toInt()
        var count = (fullWeeks * activeDays.size).toInt()
        val tailStart = startDate.plusDays(fullWeeks * 7)
        for (i in 0 until remainderDays) {
            if (tailStart.plusDays(i.toLong()).dayOfWeek.value in activeDays) {
                count++
            }
        }
        return count
    }

    fun statusForPercentage(percentage: Double): PaceStatus {
        return when {
            percentage >= GREEN_THRESHOLD -> PaceStatus.GREEN
            percentage >= AMBER_THRESHOLD -> PaceStatus.AMBER
            else -> PaceStatus.RED
        }
    }

    fun calculatePace(
        habit: Habit,
        logs: List<HabitLog>,
        today: LocalDate
    ): HabitPaceSnapshot {
        val validLogs = logs.filter { log ->
            log.habitId == habit.id &&
                log.deletedAt == null &&
                log.value > 0.0 &&
                !log.logDate.isBefore(habit.startDate) &&
                (habit.endDate == null || !log.logDate.isAfter(habit.endDate))
        }
        val totalAchieved = validLogs.sumOf { it.value }

        val (totalPeriods, fullTarget) = computeFullTarget(habit)

        if (today.isBefore(habit.startDate)) {
            return HabitPaceSnapshot(
                totalAchieved = totalAchieved,
                runningTarget = 0.0,
                fullTarget = fullTarget,
                pacePercentage = 0.0,
                status = PaceStatus.NOT_STARTED,
                elapsedPeriods = 0,
                totalPeriods = totalPeriods
            )
        }

        val effectiveDate = if (habit.endDate != null && today.isAfter(habit.endDate)) {
            habit.endDate
        } else {
            today
        }

        val (elapsedPeriods, runningTarget) = when (habit.periodType) {
            HabitPeriodType.DAILY -> {
                val activeDaysCount = countActiveDaysInclusive(
                    startDate = habit.startDate,
                    endDate = effectiveDate,
                    activeDays = habit.activeDays
                )
                activeDaysCount to (activeDaysCount * habit.targetPerPeriod)
            }
            HabitPeriodType.WEEKLY -> {
                val weeks = countWeeksInclusive(habit.startDate, effectiveDate)
                weeks to (weeks * habit.targetPerPeriod)
            }
            HabitPeriodType.MONTHLY -> {
                val months = countMonthsInclusive(habit.startDate, effectiveDate)
                months to (months * habit.targetPerPeriod)
            }
            HabitPeriodType.TOTAL_ONLY -> {
                if (habit.endDate != null) {
                    val totalDays = (ChronoUnit.DAYS.between(habit.startDate, habit.endDate) + 1)
                        .coerceAtLeast(1)
                    val elapsedDays = (ChronoUnit.DAYS.between(habit.startDate, effectiveDate) + 1)
                        .coerceIn(1, totalDays)
                    1 to (habit.targetPerPeriod * (elapsedDays.toDouble() / totalDays.toDouble()))
                } else {
                    1 to habit.targetPerPeriod
                }
            }
        }

        val pacePercentage = if (runningTarget <= 0.0) {
            if (totalAchieved > 0.0) 100.0 else 0.0
        } else {
            (totalAchieved / runningTarget) * 100.0
        }

        return HabitPaceSnapshot(
            totalAchieved = totalAchieved,
            runningTarget = runningTarget,
            fullTarget = fullTarget,
            pacePercentage = pacePercentage,
            status = statusForPercentage(pacePercentage),
            elapsedPeriods = elapsedPeriods,
            totalPeriods = totalPeriods
        )
    }

    private fun computeFullTarget(habit: Habit): Pair<Int?, Double?> {
        val endDate = habit.endDate ?: return null to null
        if (endDate.isBefore(habit.startDate)) return 0 to 0.0

        return when (habit.periodType) {
            HabitPeriodType.DAILY -> {
                val activeDaysCount = countActiveDaysInclusive(
                    startDate = habit.startDate,
                    endDate = endDate,
                    activeDays = habit.activeDays
                )
                activeDaysCount to (activeDaysCount * habit.targetPerPeriod)
            }
            HabitPeriodType.WEEKLY -> {
                val weeks = countWeeksInclusive(habit.startDate, endDate)
                weeks to (weeks * habit.targetPerPeriod)
            }
            HabitPeriodType.MONTHLY -> {
                val months = countMonthsInclusive(habit.startDate, endDate)
                months to (months * habit.targetPerPeriod)
            }
            HabitPeriodType.TOTAL_ONLY -> {
                1 to habit.targetPerPeriod
            }
        }
    }
}
