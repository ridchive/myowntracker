package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.ui.habits.HabitCardUiState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH_HEADER_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("id", "ID"))
private val CAL_DAY_HEADERS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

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
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan sebelumnya")
        }
        Text(
            text = month.atDay(1).format(MONTH_HEADER_FMT),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onNextMonth) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan berikutnya")
        }
    }
}

@Composable
fun HabitMonthlyCalendarCard(
    cardState: HabitCardUiState,
    month: YearMonth,
    today: LocalDate,
    onDayClick: (Habit, LocalDate, HabitLog?) -> Unit,
    modifier: Modifier = Modifier
) {
    val habit = cardState.habit
    val (accentColor, _) = paceColorsFor(cardState.pace.status)
    val firstDay = month.atDay(1)
    val daysInMonth = month.lengthOfMonth()
    // Monday = 1 -> leading blanks = 0; Sunday = 7 -> leading blanks = 6
    val leadingBlanks = firstDay.dayOfWeek.value - 1
    val totalCells = leadingBlanks + daysInMonth
    val rows = (totalCells + 6) / 7

    val monthLogs = cardState.logsByDate.filterKeys { YearMonth.from(it) == month }
    val monthTotal = monthLogs.values.sumOf { it.value }
    val maxDayValue = (monthLogs.values.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Bulan ini: ${HabitValueFormatter.formatValue(habit, monthTotal)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
            }

            HabitPaceBadge(habit = habit, pace = cardState.pace, showProgressBar = false)

            // Day of week header
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CAL_DAY_HEADERS.forEach { dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Calendar grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0..6) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - leadingBlanks + 1
                            if (dayNum !in 1..daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val date = month.atDay(dayNum)
                                val log = cardState.logsByDate[date]
                                val value = log?.value ?: 0.0
                                val isOutOfRange = date.isBefore(habit.startDate) ||
                                    (habit.endDate != null && date.isAfter(habit.endDate))
                                val intensity = when {
                                    value <= 0.0 -> 0f
                                    habit.dailyMinTarget != null -> (value / habit.dailyMinTarget).toFloat().coerceIn(0.25f, 1f)
                                    else -> (value / maxDayValue).toFloat().coerceIn(0.3f, 1f)
                                }
                                val cellColor = when {
                                    isOutOfRange -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    intensity > 0f -> accentColor.copy(alpha = 0.18f + 0.62f * intensity)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                }
                                val isToday = date == today

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cellColor)
                                        .border(
                                            width = if (isToday) 1.5.dp else 0.dp,
                                            color = if (isToday) MaterialTheme.colorScheme.primary else cellColor,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable(enabled = !isOutOfRange) {
                                            onDayClick(habit, date, log)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = if (isToday || value > 0.0) FontWeight.Bold else FontWeight.Normal,
                                            color = if (intensity > 0.65f) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (value > 0.0) {
                                            Text(
                                                text = HabitValueFormatter.formatCellCompact(habit, value),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 8.sp,
                                                maxLines = 1,
                                                color = if (intensity > 0.65f) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    accentColor
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
