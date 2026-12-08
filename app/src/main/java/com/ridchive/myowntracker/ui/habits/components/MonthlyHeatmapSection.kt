package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.ui.habits.HabitCardUiState
import com.ridchive.myowntracker.ui.space.parseHexColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH_NAV_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val MONTH_SHORT_FMT = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
private val EN_WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun MonthNavigationBar(
    month: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPreviousMonth) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
        }
        Text(
            text = month.format(MONTH_NAV_FMT),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onNextMonth) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
        }
    }
}

/**
 * Simplified, strictly read-only Monthly Heatmap Card:
 * - Left: Habit title, Right: short month label (e.g. "Sept" / "Dec")
 * - English weekday headers: Mon Tue Wed Thu Fri Sat Sun
 * - CHECKLIST: colored rounded square when logged, empty surfaceVariant when not (NO checkmark icon)
 * - NUMERIC / DURATION: colored square + compact value
 * - Footer below heatmap: HabitPaceBadge (tercapai / target | total target)
 */
@Composable
fun HabitMonthlyCalendarCard(
    cardState: HabitCardUiState,
    month: YearMonth,
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val habit = cardState.habit
    val accent = parseHexColor(habit.colorHex)
    val firstDay = month.atDay(1)
    val leadingEmpty = firstDay.dayOfWeek.value - 1 // Monday = 1 -> 0
    val daysInMonth = month.lengthOfMonth()
    val totalCells = leadingEmpty + daysInMonth
    val rows = (totalCells + 6) / 7
    val shortMonthLabel = if (month.monthValue == 9) "Sept" else month.format(MONTH_SHORT_FMT)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left [Title] — Right [Month e.g. "Sept"]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = shortMonthLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Weekday header (Mon..Sun)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                EN_WEEKDAYS.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Calendar Grid (read-only, non-interactive)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - leadingEmpty + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val date = month.atDay(dayNum)
                                val log = cardState.logsByDate[date]
                                val value = log?.value ?: 0.0
                                val hasValue = value > 0.0
                                val isOffDay = !habit.isScheduledOn(date)

                                val cellBg = when {
                                    hasValue -> {
                                        val intensity = computeCellIntensity(habit.dailyMinTarget, value)
                                        accent.copy(alpha = intensity)
                                    }
                                    isOffDay -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(cellBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (hasValue && habit.inputType != HabitInputType.CHECKLIST) {
                                        Text(
                                            text = HabitValueFormatter.formatCellCompact(habit, value),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Footer below heatmap: tercapai / target berjalan (%) | total target
            HabitPaceBadge(
                habit = habit,
                pace = cardState.pace
            )
        }
    }
}

private fun computeCellIntensity(dailyMinTarget: Double?, value: Double): Float {
    if (dailyMinTarget == null || dailyMinTarget <= 0.0) return 0.92f
    val ratio = (value / dailyMinTarget).toFloat()
    return when {
        ratio >= 1.0f -> 0.95f
        ratio >= 0.6f -> 0.72f
        else -> 0.48f
    }
}
