package com.ridchive.myowntracker.domain.model

import java.time.LocalDate
import java.util.UUID

enum class HabitInputType {
    CHECKLIST,
    NUMERIC,
    DURATION
}

enum class HabitPeriodType {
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

data class Habit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val inputType: HabitInputType,
    val unitLabel: String? = null,
    val periodType: HabitPeriodType,
    /**
     * For CHECKLIST: count per period (e.g., 3.0 for 3x/week).
     * For NUMERIC: numeric target in [unitLabel] (e.g., 300.0 pages/month).
     * For DURATION: ALWAYS stored in whole minutes (e.g., 600.0 for 10h/week).
     */
    val targetPerPeriod: Double,
    val dailyMinTarget: Double? = null,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val colorHex: String = "#16A34A",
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
