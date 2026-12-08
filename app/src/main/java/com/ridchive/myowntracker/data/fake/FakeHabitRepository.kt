package com.ridchive.myowntracker.data.fake

import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.DEFAULT_SPACE_ID
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.domain.model.WORK_SPACE_ID
import com.ridchive.myowntracker.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeHabitRepository @Inject constructor() : HabitRepository {

    private val habitsFlow = MutableStateFlow(seedHabits())
    private val logsFlow = MutableStateFlow(seedHabitLogs())

    override fun observeActiveHabits(today: LocalDate, spaceId: String): Flow<List<Habit>> {
        return habitsFlow.map { list ->
            list.filter { it.deletedAt == null && it.spaceId == spaceId && !it.isCompletedAt(today) }
                .sortedBy { it.sortOrder }
        }
    }

    override fun observeCompletedHabits(today: LocalDate, spaceId: String): Flow<List<Habit>> {
        return habitsFlow.map { list ->
            list.filter { it.deletedAt == null && it.spaceId == spaceId && it.isCompletedAt(today) }
                .sortedByDescending { it.endDate ?: it.startDate }
        }
    }

    override fun observeAllHabitLogs(): Flow<List<HabitLog>> {
        return logsFlow.map { list -> list.filter { it.deletedAt == null } }
    }

    override fun observeHabitLogs(
        habitIds: List<String>,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<HabitLog>> {
        val idSet = habitIds.toSet()
        return logsFlow.map { list ->
            list.filter { log ->
                log.deletedAt == null &&
                    log.habitId in idSet &&
                    !log.logDate.isBefore(startDate) &&
                    !log.logDate.isAfter(endDate)
            }
        }
    }

    override suspend fun getHabitById(id: String): Habit? {
        return habitsFlow.value.firstOrNull { it.id == id && it.deletedAt == null }
    }

    override suspend fun upsertHabit(habit: Habit) {
        val now = System.currentTimeMillis()
        habitsFlow.update { current ->
            val exists = current.any { it.id == habit.id }
            if (exists) {
                current.map { if (it.id == habit.id) habit.copy(updatedAt = now) else it }
            } else {
                current + habit.copy(sortOrder = current.size, createdAt = now, updatedAt = now)
            }
        }
    }

    override suspend fun archiveHabit(id: String, archived: Boolean) {
        val now = System.currentTimeMillis()
        habitsFlow.update { current ->
            current.map {
                if (it.id == id) it.copy(isArchived = archived, updatedAt = now) else it
            }
        }
    }

    override suspend fun softDeleteHabit(id: String) {
        val now = System.currentTimeMillis()
        habitsFlow.update { current ->
            current.map {
                if (it.id == id) it.copy(deletedAt = now, updatedAt = now) else it
            }
        }
    }

    override suspend fun upsertHabitLog(
        habitId: String,
        date: LocalDate,
        value: Double,
        note: String?
    ) {
        if (value <= 0.0) {
            deleteHabitLog(habitId, date)
            return
        }
        val now = System.currentTimeMillis()
        logsFlow.update { current ->
            val existing = current.firstOrNull { it.habitId == habitId && it.logDate == date }
            if (existing != null) {
                current.map {
                    if (it.id == existing.id) {
                        it.copy(value = value, note = note, deletedAt = null, updatedAt = now)
                    } else {
                        it
                    }
                }
            } else {
                current + HabitLog(
                    habitId = habitId,
                    logDate = date,
                    value = value,
                    note = note,
                    createdAt = now,
                    updatedAt = now
                )
            }
        }
    }

    override suspend fun deleteHabitLog(habitId: String, date: LocalDate) {
        val now = System.currentTimeMillis()
        logsFlow.update { current ->
            current.map {
                if (it.habitId == habitId && it.logDate == date) {
                    it.copy(value = 0.0, deletedAt = now, updatedAt = now)
                } else {
                    it
                }
            }
        }
    }

    internal fun currentHabitsCount(spaceId: String? = null): Int =
        habitsFlow.value.count { it.deletedAt == null && (spaceId == null || it.spaceId == spaceId) }

    internal fun currentLogsCount(spaceId: String? = null): Int {
        if (spaceId == null) return logsFlow.value.count { it.deletedAt == null && it.value > 0.0 }
        val spaceHabitIds = habitsFlow.value.filter { it.deletedAt == null && it.spaceId == spaceId }.map { it.id }.toSet()
        return logsFlow.value.count { it.deletedAt == null && it.value > 0.0 && it.habitId in spaceHabitIds }
    }

    companion object {
        const val HABIT_PRODUKTIF_ID = "seed-habit-produktif"
        const val HABIT_TAHAJJUD_ID = "seed-habit-tahajjud"
        const val HABIT_BACA_BUKU_ID = "seed-habit-baca-buku"
        const val HABIT_OLAHRAGA_DAILY_ID = "seed-habit-olahraga-daily"
        const val HABIT_COMPLETED_ID = "seed-habit-completed-sprint"
        const val HABIT_WORK_DEEP_ID = "seed-habit-work-deep"

        private fun seedHabits(): List<Habit> {
            val today = LocalDate.now()
            val thisMonday = PaceCalculator.startOfWeek(today)
            val start6WeeksAgo = thisMonday.minusWeeks(5)
            val end26Weeks = start6WeeksAgo.plusWeeks(26).minusDays(1)

            return listOf(
                Habit(
                    id = HABIT_OLAHRAGA_DAILY_ID,
                    spaceId = DEFAULT_SPACE_ID,
                    name = "Olahraga Pagi",
                    description = "Setiap hari kecuali Rabu (rest day)",
                    inputType = HabitInputType.CHECKLIST,
                    unitLabel = "kali",
                    periodType = HabitPeriodType.DAILY,
                    activeDays = setOf(1, 2, 4, 5, 6, 7), // Wednesday greyed out
                    targetPerPeriod = 1.0,
                    startDate = start6WeeksAgo,
                    endDate = null,
                    colorHex = "#7C74FF",
                    iconName = "fitness_center",
                    sortOrder = 0
                ),
                Habit(
                    id = HABIT_PRODUKTIF_ID,
                    spaceId = DEFAULT_SPACE_ID,
                    name = "Produktif Deep Work",
                    description = "Target 10 jam per pekan selama 6 bulan (26 pekan)",
                    inputType = HabitInputType.DURATION,
                    unitLabel = "jam.menit",
                    periodType = HabitPeriodType.WEEKLY,
                    targetPerPeriod = 600.0, // 10 hours in minutes
                    dailyMinTarget = 90.0,
                    startDate = start6WeeksAgo,
                    endDate = end26Weeks,
                    colorHex = "#16A34A",
                    iconName = "timer",
                    sortOrder = 1
                ),
                Habit(
                    id = HABIT_TAHAJJUD_ID,
                    spaceId = DEFAULT_SPACE_ID,
                    name = "Sholat Tahajjud",
                    description = "Minimal 3x per pekan, ongoing tanpa batas akhir",
                    inputType = HabitInputType.CHECKLIST,
                    unitLabel = "kali",
                    periodType = HabitPeriodType.WEEKLY,
                    targetPerPeriod = 3.0,
                    dailyMinTarget = null,
                    startDate = start6WeeksAgo,
                    endDate = null,
                    colorHex = "#3B82F6",
                    iconName = "nights_stay",
                    sortOrder = 2
                ),
                Habit(
                    id = HABIT_BACA_BUKU_ID,
                    spaceId = DEFAULT_SPACE_ID,
                    name = "Baca Buku",
                    description = "Target 100 halaman per bulan",
                    inputType = HabitInputType.NUMERIC,
                    unitLabel = "halaman",
                    periodType = HabitPeriodType.MONTHLY,
                    targetPerPeriod = 100.0,
                    dailyMinTarget = 10.0,
                    startDate = today.withDayOfMonth(1).minusMonths(1),
                    endDate = today.withDayOfMonth(1).plusMonths(5).minusDays(1),
                    colorHex = "#D97706",
                    iconName = "menu_book",
                    sortOrder = 3
                ),
                Habit(
                    id = HABIT_COMPLETED_ID,
                    spaceId = DEFAULT_SPACE_ID,
                    name = "Challenge Lari 4 Pekan",
                    description = "Target selesai bulan lalu — 15 km per pekan",
                    inputType = HabitInputType.NUMERIC,
                    unitLabel = "km",
                    periodType = HabitPeriodType.WEEKLY,
                    targetPerPeriod = 15.0,
                    dailyMinTarget = 3.0,
                    startDate = thisMonday.minusWeeks(10),
                    endDate = thisMonday.minusWeeks(6).minusDays(1),
                    colorHex = "#7C3AED",
                    iconName = "directions_run",
                    sortOrder = 4,
                    isArchived = false
                ),
                Habit(
                    id = HABIT_WORK_DEEP_ID,
                    spaceId = WORK_SPACE_ID,
                    name = "Coding Focus Sprint",
                    description = "15 jam/pekan khusus proyek kerja",
                    inputType = HabitInputType.DURATION,
                    unitLabel = "jam.menit",
                    periodType = HabitPeriodType.WEEKLY,
                    targetPerPeriod = 900.0,
                    dailyMinTarget = 120.0,
                    startDate = start6WeeksAgo,
                    endDate = null,
                    colorHex = "#0EA5E9",
                    iconName = "code",
                    sortOrder = 0
                )
            )
        }

        private fun seedHabitLogs(): List<HabitLog> {
            val today = LocalDate.now()
            val thisMonday = PaceCalculator.startOfWeek(today)
            val start6WeeksAgo = thisMonday.minusWeeks(5)
            val logs = mutableListOf<HabitLog>()

            // Olahraga Pagi (DAILY except Wed)
            for (week in 0..5) {
                val weekMon = start6WeeksAgo.plusWeeks(week.toLong())
                listOf(0, 1, 3, 4, 5).forEach { offset ->
                    val d = weekMon.plusDays(offset.toLong())
                    if (!d.isAfter(today)) {
                        logs += HabitLog(habitId = HABIT_OLAHRAGA_DAILY_ID, logDate = d, value = 1.0)
                    }
                }
            }

            // Produktif Deep Work: ~96% pace (Green) across 6 weeks
            val weeklyDurations = listOf(150.0, 107.0, 120.0, 135.0, 95.0)
            for (week in 0..4) {
                val weekMon = start6WeeksAgo.plusWeeks(week.toLong())
                weeklyDurations.forEachIndexed { dayIdx, mins ->
                    logs += HabitLog(
                        habitId = HABIT_PRODUKTIF_ID,
                        logDate = weekMon.plusDays(dayIdx.toLong()),
                        value = mins
                    )
                }
            }
            if (!thisMonday.isAfter(today)) {
                logs += HabitLog(habitId = HABIT_PRODUKTIF_ID, logDate = thisMonday, value = 150.0)
            }
            if (!thisMonday.plusDays(1).isAfter(today)) {
                logs += HabitLog(habitId = HABIT_PRODUKTIF_ID, logDate = thisMonday.plusDays(1), value = 107.0)
            }
            if (!thisMonday.plusDays(2).isAfter(today)) {
                logs += HabitLog(habitId = HABIT_PRODUKTIF_ID, logDate = thisMonday.plusDays(2), value = 120.0)
            }

            // Tahajjud: ~83% pace (Amber)
            for (week in 0..4) {
                val weekMon = start6WeeksAgo.plusWeeks(week.toLong())
                logs += HabitLog(habitId = HABIT_TAHAJJUD_ID, logDate = weekMon, value = 1.0)
                logs += HabitLog(habitId = HABIT_TAHAJJUD_ID, logDate = weekMon.plusDays(2), value = 1.0)
                if (week % 2 == 0) {
                    logs += HabitLog(habitId = HABIT_TAHAJJUD_ID, logDate = weekMon.plusDays(4), value = 1.0)
                }
            }
            if (!thisMonday.plusDays(1).isAfter(today)) {
                logs += HabitLog(habitId = HABIT_TAHAJJUD_ID, logDate = thisMonday.plusDays(1), value = 1.0)
            }

            // Baca Buku: ~62% pace (Red)
            val prevMonthStart = today.withDayOfMonth(1).minusMonths(1)
            for (day in listOf(1, 5, 12, 20)) {
                logs += HabitLog(
                    habitId = HABIT_BACA_BUKU_ID,
                    logDate = prevMonthStart.plusDays(day.toLong()),
                    value = 15.0
                )
            }
            if (!thisMonday.isAfter(today)) {
                logs += HabitLog(habitId = HABIT_BACA_BUKU_ID, logDate = thisMonday, value = 20.0)
            }

            // Completed sprint logs
            val sprintStart = thisMonday.minusWeeks(10)
            for (week in 0..3) {
                val weekMon = sprintStart.plusWeeks(week.toLong())
                logs += HabitLog(habitId = HABIT_COMPLETED_ID, logDate = weekMon, value = 5.0)
                logs += HabitLog(habitId = HABIT_COMPLETED_ID, logDate = weekMon.plusDays(2), value = 5.0)
                logs += HabitLog(habitId = HABIT_COMPLETED_ID, logDate = weekMon.plusDays(5), value = 6.0)
            }

            // Work Space habit logs
            for (week in 0..4) {
                val weekMon = start6WeeksAgo.plusWeeks(week.toLong())
                listOf(180.0, 210.0, 150.0, 180.0, 180.0).forEachIndexed { idx, mins ->
                    logs += HabitLog(
                        habitId = HABIT_WORK_DEEP_ID,
                        logDate = weekMon.plusDays(idx.toLong()),
                        value = mins
                    )
                }
            }
            if (!thisMonday.isAfter(today)) {
                logs += HabitLog(habitId = HABIT_WORK_DEEP_ID, logDate = thisMonday, value = 180.0)
            }

            return logs
        }
    }
}
