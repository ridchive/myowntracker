package com.ridchive.myowntracker.domain.repository

import com.ridchive.myowntracker.domain.model.DEFAULT_SPACE_ID
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun observeActiveHabits(
        today: LocalDate = LocalDate.now(),
        spaceId: String = DEFAULT_SPACE_ID
    ): Flow<List<Habit>>
    fun observeCompletedHabits(
        today: LocalDate = LocalDate.now(),
        spaceId: String = DEFAULT_SPACE_ID
    ): Flow<List<Habit>>
    fun observeAllHabitLogs(): Flow<List<HabitLog>>
    fun observeHabitLogs(
        habitIds: List<String>,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<HabitLog>>
    suspend fun getHabitById(id: String): Habit?
    suspend fun upsertHabit(habit: Habit)
    suspend fun archiveHabit(id: String, archived: Boolean)
    suspend fun softDeleteHabit(id: String)
    suspend fun upsertHabitLog(habitId: String, date: LocalDate, value: Double, note: String? = null)
    suspend fun deleteHabitLog(habitId: String, date: LocalDate)
}
