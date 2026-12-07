package com.ridchive.myowntracker.ui.habits.components

import com.ridchive.myowntracker.domain.calculator.DurationParser
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object HabitValueFormatter {

    fun formatValue(habit: Habit, value: Double, includeUnit: Boolean = true): String {
        return when (habit.inputType) {
            HabitInputType.DURATION -> DurationParser.formatHuman(value)
            HabitInputType.CHECKLIST -> {
                val count = value.roundToInt()
                if (includeUnit) "${count}x" else "$count"
            }
            HabitInputType.NUMERIC -> {
                val numberText = formatNumber(value)
                val unit = habit.unitLabel?.trim().orEmpty()
                if (includeUnit && unit.isNotEmpty()) "$numberText $unit" else numberText
            }
        }
    }

    fun formatCellCompact(habit: Habit, value: Double): String {
        if (value <= 0.0) return ""
        return when (habit.inputType) {
            HabitInputType.CHECKLIST -> "✓"
            HabitInputType.DURATION -> DurationParser.formatCompact(value)
            HabitInputType.NUMERIC -> formatNumber(value)
        }
    }

    fun formatNumber(value: Double): String {
        val rounded = value.roundToInt().toDouble()
        return if (abs(value - rounded) < 0.005) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun formatPercentage(percentage: Double): String {
        val rounded = percentage.roundToInt().toDouble()
        return if (abs(percentage - rounded) < 0.05) {
            "${rounded.toInt()}%"
        } else {
            String.format(Locale.US, "%.1f%%", percentage)
        }
    }
}
