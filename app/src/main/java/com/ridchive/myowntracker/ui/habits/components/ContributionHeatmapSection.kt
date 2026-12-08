package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.ui.habits.HabitCardUiState
import com.ridchive.myowntracker.ui.space.parseHexColor
import java.time.LocalDate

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
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous period")
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next period")
        }
    }
}

/**
 * Simplified, strictly read-only Semester (26 weeks) & Year (52-53 weeks) contribution heatmap.
 * Uses a fit-to-width Canvas so the ENTIRE year fits cleanly on screen with ZERO horizontal scroll.
 */
@Composable
fun HabitContributionHeatmapCard(
    cardState: HabitCardUiState,
    periodLabel: String,
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
    modifier: Modifier = Modifier
) {
    val habit = cardState.habit
    val accent = parseHexColor(habit.colorHex)
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val offDayColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)

    val gridStart = PaceCalculator.startOfWeek(rangeStart)
    val gridEnd = PaceCalculator.endOfWeek(rangeEnd)
    val totalWeeks = PaceCalculator.countWeeksInclusive(gridStart, gridEnd).coerceAtLeast(1)

    // Keep aspect clean: taller cells for Semester (26 cols), compact fit-width cells for Year (52-53 cols)
    val canvasHeight = if (totalWeeks <= 30) 92.dp else 56.dp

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
            // Left [Title] — Right [Period e.g. "Sem 1 2026" or "2026"]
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
                    text = periodLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Fit-to-width Canvas Heatmap (no horizontal scroll, non-interactive)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
            ) {
                val gap = if (totalWeeks > 40) 1.5.dp.toPx() else 2.5.dp.toPx()
                val cellWidth = ((size.width - gap * (totalWeeks - 1)) / totalWeeks).coerceAtLeast(1.5f)
                val cellHeight = ((size.height - gap * 6) / 7f).coerceAtLeast(1.5f)
                val cellSize = minOf(cellWidth, cellHeight)
                val totalGridWidth = totalWeeks * cellSize + (totalWeeks - 1) * gap
                val startX = ((size.width - totalGridWidth) / 2f).coerceAtLeast(0f)
                val corner = (cellSize * 0.28f).coerceAtLeast(1f)

                for (weekIdx in 0 until totalWeeks) {
                    val weekMonday = gridStart.plusWeeks(weekIdx.toLong())
                    val x = startX + weekIdx * (cellSize + gap)
                    for (dayIdx in 0 until 7) {
                        val date = weekMonday.plusDays(dayIdx.toLong())
                        if (date.isBefore(rangeStart) || date.isAfter(rangeEnd)) continue
                        val y = dayIdx * (cellSize + gap)

                        val log = cardState.logsByDate[date]
                        val value = log?.value ?: 0.0
                        val color = when {
                            value > 0.0 -> {
                                val minTarget = habit.dailyMinTarget
                                val alpha = if (minTarget == null || minTarget <= 0.0) {
                                    0.94f
                                } else {
                                    val r = (value / minTarget).toFloat()
                                    when {
                                        r >= 1.0f -> 0.96f
                                        r >= 0.6f -> 0.72f
                                        else -> 0.46f
                                    }
                                }
                                accent.copy(alpha = alpha)
                            }
                            !habit.isScheduledOn(date) -> offDayColor
                            else -> emptyColor
                        }

                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, y),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(corner, corner)
                        )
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
