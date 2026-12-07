package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.ui.habits.HabitCardUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

private val ID_LOCALE = Locale("id", "ID")
private val SHORT_DATE_FMT = DateTimeFormatter.ofPattern("d MMM", ID_LOCALE)
private val DAY_LABELS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

@Composable
fun WeekNavigationBar(
    weekStart: LocalDate,
    today: LocalDate,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weekEnd = weekStart.plusDays(6)
    val isoWeekNum = weekStart.get(WeekFields.ISO.weekOfWeekBasedYear())
    val isCurrentWeek = weekStart == PaceCalculator.startOfWeek(today)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPreviousWeek) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Pekan sebelumnya")
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Pekan $isoWeekNum • ${weekStart.format(SHORT_DATE_FMT)} – ${weekEnd.format(SHORT_DATE_FMT)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!isCurrentWeek) {
                TextButton(onClick = onJumpToday) {
                    Text(
                        text = "Kembali ke Pekan Ini",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        IconButton(onClick = onNextWeek) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Pekan berikutnya")
        }
    }
}

@Composable
fun HabitWeeklyMatrixCard(
    cardState: HabitCardUiState,
    weekStart: LocalDate,
    today: LocalDate,
    onDayClick: (Habit, LocalDate, HabitLog?) -> Unit,
    onEditHabit: (Habit) -> Unit,
    modifier: Modifier = Modifier
) {
    val habit = cardState.habit
    val (accentColor, containerColor) = paceColorsFor(cardState.pace.status)
    val weekTotalText = HabitValueFormatter.formatValue(habit, cardState.selectedWeekTotal)
    val periodTargetText = if (habit.periodType == HabitPeriodType.WEEKLY) {
        " / ${HabitValueFormatter.formatValue(habit, habit.targetPerPeriod)}"
    } else {
        ""
    }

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
            // Header row: Habit name + week summary + edit icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pekan terpilih: $weekTotalText$periodTargetText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onEditHabit(habit) }) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit Habit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Running Pace Indicator Badge + Bar
            HabitPaceBadge(
                habit = habit,
                pace = cardState.pace
            )

            // 7-day Monday-Sunday Matrix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (dayIndex in 0..6) {
                    val date = weekStart.plusDays(dayIndex.toLong())
                    val log = cardState.logsByDate[date]
                    val value = log?.value ?: 0.0
                    val hasValue = value > 0.0
                    val meetsDailyMin = habit.dailyMinTarget == null || value >= habit.dailyMinTarget
                    val isToday = date == today
                    val isOutOfRange = date.isBefore(habit.startDate) ||
                        (habit.endDate != null && date.isAfter(habit.endDate))

                    val cellBg = when {
                        isOutOfRange -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        hasValue && meetsDailyMin -> containerColor
                        hasValue -> containerColor.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    }
                    val cellBorder = when {
                        isToday -> MaterialTheme.colorScheme.primary
                        hasValue -> accentColor.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cellBg)
                            .border(
                                width = if (isToday) 1.5.dp else 1.dp,
                                color = cellBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = !isOutOfRange) {
                                onDayClick(habit, date, log)
                            }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = DAY_LABELS[dayIndex],
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                        Box(
                            modifier = Modifier.height(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val cellText = HabitValueFormatter.formatCellCompact(habit, value)
                            Text(
                                text = if (cellText.isEmpty()) "·" else cellText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (hasValue) FontWeight.Bold else FontWeight.Normal,
                                color = if (hasValue) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
