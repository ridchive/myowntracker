package com.ridchive.myowntracker.domain.calculator

import com.ridchive.myowntracker.domain.model.RecurrenceFrequency
import com.ridchive.myowntracker.domain.model.RecurrenceRule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Pure calculator for TickTick-style recurring tasks.
 */
object RecurrenceEngine {

    fun nextDueDate(currentDueDate: LocalDate, rule: RecurrenceRule?): LocalDate? {
        if (rule == null || rule.frequency == RecurrenceFrequency.NONE) return null
        val interval = rule.interval.coerceAtLeast(1)

        return when (rule.frequency) {
            RecurrenceFrequency.NONE -> null
            RecurrenceFrequency.DAILY -> currentDueDate.plusDays(interval.toLong())
            RecurrenceFrequency.WEEKLY -> nextWeeklyDate(currentDueDate, interval, rule.daysOfWeek)
            RecurrenceFrequency.MONTHLY -> currentDueDate.plusMonths(interval.toLong())
            RecurrenceFrequency.YEARLY -> currentDueDate.plusYears(interval.toLong())
        }
    }

    private fun nextWeeklyDate(
        currentDueDate: LocalDate,
        interval: Int,
        daysOfWeek: Set<Int>
    ): LocalDate {
        val validDays = daysOfWeek.filter { it in 1..7 }.sorted()
        if (validDays.isEmpty()) {
            return currentDueDate.plusWeeks(interval.toLong())
        }

        val currentIsoDay = currentDueDate.dayOfWeek.value
        val currentWeekMonday = currentDueDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        val nextInSameWeek = validDays.firstOrNull { it > currentIsoDay }
        return if (nextInSameWeek != null) {
            currentWeekMonday.plusDays((nextInSameWeek - 1).toLong())
        } else {
            val firstDayNextCycle = validDays.first()
            currentWeekMonday
                .plusWeeks(interval.toLong())
                .plusDays((firstDayNextCycle - 1).toLong())
        }
    }
}
