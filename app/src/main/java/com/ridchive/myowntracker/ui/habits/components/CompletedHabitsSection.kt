package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.ui.habits.HabitCardUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SUMMARY_DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))

@Composable
fun CompletedHabitSummaryCard(
    cardState: HabitCardUiState,
    onReopen: (Habit) -> Unit,
    onDuplicate: (Habit) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val habit = cardState.habit
    val endDate = habit.endDate ?: LocalDate.now()
    val validLogs = cardState.logsByDate.values.filter {
        !it.logDate.isBefore(habit.startDate) && !it.logDate.isAfter(endDate)
    }
    val activeDays = validLogs.size
    val totalWeeks = PaceCalculator.countWeeksInclusive(habit.startDate, endDate).coerceAtLeast(1)
    val avgPerWeek = cardState.pace.totalAchieved / totalWeeks
    val bestWeekTotal = validLogs
        .groupBy { PaceCalculator.startOfWeek(it.logDate) }
        .values
        .maxOfOrNull { weekLogs -> weekLogs.sumOf { it.value } } ?: 0.0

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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = habit.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${habit.startDate.format(SUMMARY_DATE_FMT)} – ${habit.endDate?.format(SUMMARY_DATE_FMT) ?: "Diarsipkan"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HabitPaceBadge(habit = habit, pace = cardState.pace)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryStat(label = "Hari Aktif", value = "$activeDays hari")
                SummaryStat(
                    label = "Rata-rata / Pekan",
                    value = HabitValueFormatter.formatValue(habit, avgPerWeek)
                )
                SummaryStat(
                    label = "Pekan Terbaik",
                    value = HabitValueFormatter.formatValue(habit, bestWeekTotal)
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (habit.isArchived) {
                    TextButton(onClick = { onReopen(habit) }) {
                        Text("Aktifkan")
                    }
                }
                TextButton(onClick = { onDuplicate(habit) }) {
                    Text("Duplikat")
                }
                TextButton(onClick = { onDelete(habit.id) }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}
