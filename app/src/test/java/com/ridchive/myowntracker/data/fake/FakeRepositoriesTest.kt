package com.ridchive.myowntracker.data.fake

import com.ridchive.myowntracker.domain.model.SmartListType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FakeRepositoriesTest {

    @Test
    fun `fake habit repository seeds active and completed habits and updates logs reactively`() = runTest {
        val repo = FakeHabitRepository()
        val today = LocalDate.now()

        val active = repo.observeActiveHabits(today).first()
        val completed = repo.observeCompletedHabits(today).first()

        assertEquals(4, active.size)
        assertEquals(1, completed.size)

        val targetDate = today.minusDays(1)
        repo.upsertHabitLog(FakeHabitRepository.HABIT_PRODUKTIF_ID, targetDate, 150.0)
        val logs = repo.observeHabitLogs(
            listOf(FakeHabitRepository.HABIT_PRODUKTIF_ID),
            targetDate,
            targetDate
        ).first()
        assertEquals(1, logs.size)
        assertEquals(150.0, logs.first().value, 0.001)
    }

    @Test
    fun `fake task repository generates next instance on recurring task completion`() = runTest {
        val repo = FakeTaskRepository()
        val today = LocalDate.now()

        val beforeCount = repo.observeTasksBySmartList(SmartListType.ALL, today).first().size
        repo.toggleTaskCompletion(FakeTaskRepository.TASK_TODAY_RECUR_ID, true)
        val afterAll = repo.observeTasksBySmartList(SmartListType.ALL, today).first()

        assertEquals(beforeCount + 1, afterAll.size)
        assertTrue(afterAll.any { it.task.id == FakeTaskRepository.TASK_TODAY_RECUR_ID && it.task.isCompleted })
        assertTrue(afterAll.any { it.task.id != FakeTaskRepository.TASK_TODAY_RECUR_ID && it.task.title.contains("Evaluasi mingguan") && !it.task.isCompleted })
    }
}
