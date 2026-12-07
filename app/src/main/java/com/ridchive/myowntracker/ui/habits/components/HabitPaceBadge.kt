package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitPaceSnapshot
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.domain.model.PaceStatus
import com.ridchive.myowntracker.ui.theme.MyOwnTrackerTheme
import com.ridchive.myowntracker.ui.theme.TrackerTheme
import java.time.LocalDate

@Composable
fun paceColorsFor(status: PaceStatus): Pair<Color, Color> {
    val extended = TrackerTheme.colors
    return when (status) {
        PaceStatus.GREEN -> extended.paceGreen to extended.paceGreenContainer
        PaceStatus.AMBER -> extended.paceAmber to extended.paceAmberContainer
        PaceStatus.RED -> extended.paceRed to extended.paceRedContainer
        PaceStatus.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }
}

@Composable
fun HabitPaceBadge(
    habit: Habit,
    pace: HabitPaceSnapshot,
    modifier: Modifier = Modifier,
    showProgressBar: Boolean = true
) {
    val (accentColor, containerColor) = paceColorsFor(pace.status)
    val achievedText = HabitValueFormatter.formatValue(habit, pace.totalAchieved, includeUnit = true)
    val runningText = HabitValueFormatter.formatValue(habit, pace.runningTarget, includeUnit = true)
    val pctText = HabitValueFormatter.formatPercentage(pace.pacePercentage)
    val fullText = pace.fullTarget?.let { HabitValueFormatter.formatValue(habit, it, includeUnit = true) }

    val summaryText = if (pace.status == PaceStatus.NOT_STARTED) {
        if (fullText != null) "Belum dimulai | Target: $fullText" else "Belum dimulai"
    } else if (fullText != null) {
        "$achievedText / $runningText ($pctText) | $fullText"
    } else {
        "$achievedText / $runningText ($pctText)"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = summaryText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
            if (pace.status != PaceStatus.NOT_STARTED) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(containerColor)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }
        }

        if (showProgressBar) {
            val fillFraction = (pace.pacePercentage / 100.0).toFloat().coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(containerColor.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accentColor)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HabitPaceBadgePreview() {
    val sampleHabit = Habit(
        name = "Produktif Deep Work",
        inputType = HabitInputType.DURATION,
        unitLabel = "jam.menit",
        periodType = HabitPeriodType.WEEKLY,
        targetPerPeriod = 600.0,
        startDate = LocalDate.of(2026, 1, 5),
        endDate = LocalDate.of(2026, 7, 5)
    )
    MyOwnTrackerTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HabitPaceBadge(
                habit = sampleHabit,
                pace = HabitPaceSnapshot(
                    totalAchieved = 3960.0,
                    runningTarget = 3600.0,
                    fullTarget = 15600.0,
                    pacePercentage = 110.0,
                    status = PaceStatus.GREEN,
                    elapsedPeriods = 6,
                    totalPeriods = 26
                )
            )
            HabitPaceBadge(
                habit = sampleHabit.copy(endDate = null),
                pace = HabitPaceSnapshot(
                    totalAchieved = 3000.0,
                    runningTarget = 3600.0,
                    fullTarget = null,
                    pacePercentage = 83.3,
                    status = PaceStatus.AMBER,
                    elapsedPeriods = 6,
                    totalPeriods = null
                )
            )
            HabitPaceBadge(
                habit = sampleHabit,
                pace = HabitPaceSnapshot(
                    totalAchieved = 2100.0,
                    runningTarget = 3600.0,
                    fullTarget = 15600.0,
                    pacePercentage = 58.3,
                    status = PaceStatus.RED,
                    elapsedPeriods = 6,
                    totalPeriods = 26
                )
            )
        }
    }
}
