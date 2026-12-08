package com.ridchive.myowntracker.domain

import com.ridchive.myowntracker.data.fake.FakeSpaceRepository
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.DEFAULT_SPACE_ID
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.domain.model.PaceStatus
import com.ridchive.myowntracker.domain.model.Space
import com.ridchive.myowntracker.domain.model.WORK_SPACE_ID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class SpaceAndDailyFrequencyTest {

    @Test
    fun `daily habit with Wednesday greyed out counts only 6 active days per week`() {
        val monday = LocalDate.of(2026, 2, 2) // Monday
        val sunday = LocalDate.of(2026, 2, 8) // Sunday (7 calendar days, 6 active days)
        val habit = Habit(
            id = "h-daily",
            name = "Olahraga",
            inputType = HabitInputType.CHECKLIST,
            periodType = HabitPeriodType.DAILY,
            activeDays = setOf(1, 2, 4, 5, 6, 7), // Wednesday (3) disabled
            targetPerPeriod = 1.0,
            startDate = monday,
            endDate = sunday
        )

        val logs = listOf(0, 1, 3, 4, 5, 6).map { offset ->
            HabitLog(habitId = habit.id, logDate = monday.plusDays(offset.toLong()), value = 1.0)
        }
        val pace = PaceCalculator.calculatePace(habit, logs, sunday)

        assertEquals(6, pace.elapsedPeriods)
        assertEquals(6.0, pace.runningTarget, 0.001)
        assertEquals(6.0, pace.fullTarget!!, 0.001)
        assertEquals(100.0, pace.pacePercentage, 0.001)
        assertEquals(PaceStatus.GREEN, pace.status)
    }

    @Test
    fun `logging on greyed-out off-day supports overflow above 100 percent`() {
        val monday = LocalDate.of(2026, 2, 2)
        val sunday = LocalDate.of(2026, 2, 8)
        val habit = Habit(
            id = "h-daily-overflow",
            name = "Olahraga",
            inputType = HabitInputType.CHECKLIST,
            periodType = HabitPeriodType.DAILY,
            activeDays = setOf(1, 2, 4, 5, 6, 7),
            targetPerPeriod = 1.0,
            startDate = monday,
            endDate = sunday
        )
        // Logged all 7 days including Wednesday off-day
        val logs = (0..6).map { offset ->
            HabitLog(habitId = habit.id, logDate = monday.plusDays(offset.toLong()), value = 1.0)
        }
        val pace = PaceCalculator.calculatePace(habit, logs, sunday)

        assertEquals(7.0, pace.totalAchieved, 0.001)
        assertEquals(6.0, pace.runningTarget, 0.001)
        assertTrue(pace.pacePercentage > 116.0)
        assertEquals(PaceStatus.GREEN, pace.status)
    }

    @Test
    fun `space cannot archive or trash last remaining active space`() = runTest {
        val repo = FakeSpaceRepository()
        // Move second space (WORK) to trash -> allowed
        assertTrue(repo.moveSpaceToTrash(WORK_SPACE_ID))
        assertEquals(1, repo.observeActiveSpaces().first().size)

        // Now only DEFAULT_SPACE_ID remains active -> must be rejected
        assertFalse(repo.moveSpaceToTrash(DEFAULT_SPACE_ID))
        assertFalse(repo.archiveSpace(DEFAULT_SPACE_ID, true))
        assertEquals(1, repo.observeActiveSpaces().first().size)
    }

    @Test
    fun `trashed space auto-purges after 7 days and supports immediate delete`() = runTest {
        val repo = FakeSpaceRepository()
        val now = 1_700_000_000_000L
        val sixDaysLater = now + TimeUnit.DAYS.toMillis(6)
        val sevenDaysLater = now + TimeUnit.DAYS.toMillis(7)

        val temp = Space(
            id = "space-temp",
            name = "Temp",
            isTrashed = true,
            trashedAt = now
        )
        repo.upsertSpace(temp)

        assertFalse(temp.isTrashExpired(sixDaysLater))
        assertEquals(1, temp.daysUntilAutoPurge(sixDaysLater))
        assertEquals(0, repo.purgeExpiredTrashedSpaces(sixDaysLater))

        assertTrue(temp.isTrashExpired(sevenDaysLater))
        assertEquals(0, temp.daysUntilAutoPurge(sevenDaysLater))
        assertEquals(1, repo.purgeExpiredTrashedSpaces(sevenDaysLater))
        assertEquals(0, repo.observeTrashedSpaces().first().size)
    }
}
