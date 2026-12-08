package com.ridchive.myowntracker.domain.model

import java.time.LocalDate
import java.util.UUID

enum class HabitInputType {
    CHECKLIST,
    NUMERIC,
    DURATION
}

enum class HabitPeriodType {
    DAILY,
    WEEKLY,
    MONTHLY,
    TOTAL_ONLY
}

enum class PaceStatus {
    GREEN,
    AMBER,
    RED,
    NOT_STARTED
}

val ALL_DAYS_OF_WEEK: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)

data class Habit(
    val id: String = UUID.randomUUID().toString(),
    val spaceId: String = DEFAULT_SPACE_ID,
    val name: String,
    val description: String = "",
    val inputType: HabitInputType,
    val unitLabel: String? = null,
    val periodType: HabitPeriodType,
    /**
     * ISO day-of-week integers (1 = Monday .. 7 = Sunday) used when [periodType] == [HabitPeriodType.DAILY].
     * Days NOT in this set are greyed-out (off-days) and excluded from running target calculation.
     */
    val activeDays: Set<Int> = ALL_DAYS_OF_WEEK,
    /**
     * For DAILY CHECKLIST: typically 1.0 per active day.
     * For CHECKLIST WEEKLY/MONTHLY: count per period (e.g., 3.0 for 3x/week).
     * For NUMERIC: numeric target in [unitLabel] (e.g., 100.0 pages/month).
     * For DURATION: ALWAYS stored in whole minutes (e.g., 600.0 for 10h/week).
     */
    val targetPerPeriod: Double,
    val dailyMinTarget: Double? = null,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val colorHex: String = "#7C74FF",
    val iconName: String = "check_circle",
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
) {
    fun isCompletedAt(today: LocalDate): Boolean {
        return isArchived || (endDate != null && today.isAfter(endDate))
    }

    fun isScheduledOn(date: LocalDate): Boolean {
        if (periodType != HabitPeriodType.DAILY) return true
        return date.dayOfWeek.value in activeDays
    }
}

data class HabitLog(
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val logDate: LocalDate,
    /**
     * For CHECKLIST: 1.0 (done) or 0.0 (not done).
     * For NUMERIC: logged numeric amount.
     * For DURATION: total minutes (e.g., 150.0 for 2j 30m).
     */
    val value: Double,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class HabitPaceSnapshot(
    val totalAchieved: Double,
    val runningTarget: Double,
    val fullTarget: Double?,
    val pacePercentage: Double,
    val status: PaceStatus,
    val elapsedPeriods: Int,
    val totalPeriods: Int?
)
