package com.ridchive.myowntracker.domain.calculator

import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.domain.model.PaceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PaceCalculatorTest {

    @Test
    fun `weekly duration habit 10h per week over 26 weeks at week 6`() {
        val start = LocalDate.of(2026, 1, 5) // Monday
        val end = start.plusWeeks(26).minusDays(1) // Sunday of week 26
        val week6Wednesday = start.plusWeeks(5).plusDays(2) // Week 6

        val habit = Habit(
            id = "h-prod",
            name = "Produktif",
            inputType = HabitInputType.DURATION,
            unitLabel = "jam.menit",
            periodType = HabitPeriodType.WEEKLY,
            targetPerPeriod = 600.0, // 10 hours in minutes
            startDate = start,
            endDate = end
        )

        // Total achieved = 57h 30m = 3450 minutes -> 3450 / 3600 = 95.833% (GREEN)
        val logs = listOf(
            HabitLog(habitId = habit.id, logDate = start, value = 1800.0),
            HabitLog(habitId = habit.id, logDate = start.plusWeeks(3), value = 1650.0)
        )

        val pace = PaceCalculator.calculatePace(habit, logs, today = week6Wednesday)

        assertEquals(6, pace.elapsedPeriods)
        assertEquals(26, pace.totalPeriods)
        assertEquals(3600.0, pace.runningTarget, 0.001) // 60 hours
        assertEquals(15600.0, pace.fullTarget!!, 0.001) // 260 hours
        assertEquals(3450.0, pace.totalAchieved, 0.001)
        assertEquals(95.833, pace.pacePercentage, 0.01)
        assertEquals(PaceStatus.GREEN, pace.status)
    }

    @Test
    fun `overflow above 100 percent is not capped`() {
        val start = LocalDate.of(2026, 1, 5)
        val habit = Habit(
            id = "h-overflow",
            name = "Tahajjud",
            inputType = HabitInputType.CHECKLIST,
            periodType = HabitPeriodType.WEEKLY,
            targetPerPeriod = 3.0,
            startDate = start,
            endDate = null
        )
        val logs = (0..4).map { dayOffset ->
            HabitLog(habitId = habit.id, logDate = start.plusDays(dayOffset.toLong()), value = 1.0)
        }

        val pace = PaceCalculator.calculatePace(habit, logs, today = start.plusDays(5))

        assertNull(pace.fullTarget)
        assertEquals(3.0, pace.runningTarget, 0.001)
        assertEquals(5.0, pace.totalAchieved, 0.001)
        assertEquals(166.666, pace.pacePercentage, 0.01)
        assertEquals(PaceStatus.GREEN, pace.status)
    }

    @Test
    fun `color thresholds at exact boundaries`() {
        assertEquals(PaceStatus.GREEN, PaceCalculator.statusForPercentage(110.0))
        assertEquals(PaceStatus.GREEN, PaceCalculator.statusForPercentage(95.0))
        assertEquals(PaceStatus.AMBER, PaceCalculator.statusForPercentage(94.99))
        assertEquals(PaceStatus.AMBER, PaceCalculator.statusForPercentage(70.0))
        assertEquals(PaceStatus.RED, PaceCalculator.statusForPercentage(69.99))
        assertEquals(PaceStatus.RED, PaceCalculator.statusForPercentage(0.0))
    }

    @Test
    fun `future start date returns NOT_STARTED without division by zero`() {
        val start = LocalDate.of(2026, 5, 4)
        val today = LocalDate.of(2026, 5, 1)
        val habit = Habit(
            id = "h-future",
            name = "Future Habit",
            inputType = HabitInputType.NUMERIC,
            unitLabel = "halaman",
            periodType = HabitPeriodType.MONTHLY,
            targetPerPeriod = 300.0,
            startDate = start,
            endDate = LocalDate.of(2026, 7, 31)
        )

        val pace = PaceCalculator.calculatePace(habit, emptyList(), today = today)

        assertEquals(0.0, pace.runningTarget, 0.001)
        assertEquals(0.0, pace.pacePercentage, 0.001)
        assertEquals(PaceStatus.NOT_STARTED, pace.status)
        assertEquals(900.0, pace.fullTarget!!, 0.001)
    }

    @Test
    fun `completed habit past endDate clamps runningTarget to fullTarget`() {
        val start = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2026, 3, 31)
        val habit = Habit(
            id = "h-books",
            name = "Baca Buku",
            inputType = HabitInputType.NUMERIC,
            unitLabel = "halaman",
            periodType = HabitPeriodType.MONTHLY,
            targetPerPeriod = 300.0,
            startDate = start,
            endDate = end
        )
        val logs = listOf(
            HabitLog(habitId = habit.id, logDate = LocalDate.of(2026, 1, 15), value = 300.0),
            HabitLog(habitId = habit.id, logDate = LocalDate.of(2026, 2, 15), value = 250.0),
            HabitLog(habitId = habit.id, logDate = LocalDate.of(2026, 3, 15), value = 200.0),
            // Log after endDate should be ignored
            HabitLog(habitId = habit.id, logDate = LocalDate.of(2026, 4, 5), value = 100.0)
        )

        val pace = PaceCalculator.calculatePace(habit, logs, today = LocalDate.of(2026, 6, 1))

        assertEquals(3, pace.elapsedPeriods)
        assertEquals(900.0, pace.runningTarget, 0.001)
        assertEquals(900.0, pace.fullTarget!!, 0.001)
        assertEquals(750.0, pace.totalAchieved, 0.001)
        assertEquals(83.333, pace.pacePercentage, 0.01)
        assertEquals(PaceStatus.AMBER, pace.status)
    }

    @Test
    fun `week starts on Monday and ends on Sunday`() {
        val sunday = LocalDate.of(2026, 2, 15) // Sunday
        val monday = LocalDate.of(2026, 2, 9) // Monday

        assertEquals(monday, PaceCalculator.startOfWeek(sunday))
        assertEquals(sunday, PaceCalculator.endOfWeek(monday))
        assertEquals(1, PaceCalculator.countWeeksInclusive(monday, sunday))
        assertEquals(2, PaceCalculator.countWeeksInclusive(sunday, sunday.plusDays(1)))
    }
}
