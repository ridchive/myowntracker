package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.ui.habits.HabitCardUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HEATMAP_DATE_FMT = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale("id", "ID"))

@Composable
fun PeriodRangeNavigationBar(
    title: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Periode sebelumnya")
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Periode berikutnya")
        }
    }
}

@Composable
fun HabitContributionHeatmapCard(
    cardState: HabitCardUiState,
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
    onEditDay: (Habit, LocalDate, HabitLog?) -> Unit,
    modifier: Modifier = Modifier
) {
    val habit = cardState.habit
    val (accentColor, _) = paceColorsFor(cardState.pace.status)
    var selectedDate by remember(habit.id, rangeStart, rangeEnd) { mutableStateOf<LocalDate?>(null) }

    val periodLogs = cardState.logsByDate.filterKeys { !it.isBefore(rangeStart) && !it.isAfter(rangeEnd) }
    val periodTotal = periodLogs.values.sumOf { it.value }
    val activeDaysCount = periodLogs.size
    val maxDayValue = (periodLogs.values.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)

    val gridStartMonday = PaceCalculator.startOfWeek(rangeStart)
    val gridEndSunday = PaceCalculator.endOfWeek(rangeEnd)
    val weekMondays = remember(gridStartMonday, gridEndSunday) {
        buildList {
            var cursor = gridStartMonday
            while (!cursor.isAfter(gridEndSunday)) {
                add(cursor)
                cursor = cursor.plusWeeks(1)
            }
        }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = habit.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Periode ini: ${HabitValueFormatter.formatValue(habit, periodTotal)} • $activeDaysCount hari aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HabitPaceBadge(habit = habit, pace = cardState.pace, showProgressBar = false)

            // GitHub-style contribution grid (7 rows = Mon..Sun, N columns = weeks)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                weekMondays.forEach { monday ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (dayIdx in 0..6) {
                            val date = monday.plusDays(dayIdx.toLong())
                            val inDisplayRange = !date.isBefore(rangeStart) && !date.isAfter(rangeEnd)
                            val log = cardState.logsByDate[date]
                            val value = log?.value ?: 0.0
                            val intensity = when {
                                !inDisplayRange -> -1f
                                value <= 0.0 -> 0f
                                habit.dailyMinTarget != null -> (value / habit.dailyMinTarget).toFloat().coerceIn(0.25f, 1f)
                                else -> (value / maxDayValue).toFloat().coerceIn(0.3f, 1f)
                            }
                            val cellColor = when {
                                intensity < 0f -> MaterialTheme.colorScheme.surface
                                intensity == 0f -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                else -> accentColor.copy(alpha = 0.25f + 0.75f * intensity)
                            }
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(cellColor)
                                    .clickable(enabled = inDisplayRange) {
                                        selectedDate = date
                                    }
                            )
                        }
                    }
                }
            }

            // Inline detail popup bar when a heatmap cell is tapped
            selectedDate?.let { date ->
                val log = cardState.logsByDate[date]
                val valText = if (log != null && log.value > 0.0) {
                    HabitValueFormatter.formatValue(habit, log.value)
                } else {
                    "Belum diisi"
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = date.format(HEATMAP_DATE_FMT),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = valText,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 12.sp,
                                color = accentColor
                            )
                        }
                        TextButton(onClick = { onEditDay(habit, date, log) }) {
                            Text("Edit")
                        }
                    }
                }
            }
        }
    }
}
