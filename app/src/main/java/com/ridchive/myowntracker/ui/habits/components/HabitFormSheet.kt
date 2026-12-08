package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.calculator.DurationParser
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.ALL_DAYS_OF_WEEK
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.ui.space.parseHexColor
import java.time.LocalDate
import java.util.UUID

private val HABIT_DAY_CIRCLES = listOf(
    1 to "M",
    2 to "T",
    3 to "W",
    4 to "T",
    5 to "F",
    6 to "S",
    7 to "S"
)

private val HABIT_COLORS = listOf(
    "#7C74FF",
    "#16A34A",
    "#0EA5E9",
    "#F59E0B",
    "#EF4444",
    "#EC4899"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitFormSheet(
    existingHabit: Habit?,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onArchiveToggle: ((String, Boolean) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }

    var name by remember(existingHabit) { mutableStateOf(existingHabit?.name.orEmpty()) }
    var description by remember(existingHabit) { mutableStateOf(existingHabit?.description.orEmpty()) }
    var colorHex by remember(existingHabit) { mutableStateOf(existingHabit?.colorHex ?: HABIT_COLORS.first()) }
    var inputType by remember(existingHabit) {
        mutableStateOf(existingHabit?.inputType ?: HabitInputType.CHECKLIST)
    }
    var unitLabel by remember(existingHabit) {
        mutableStateOf(existingHabit?.unitLabel ?: "halaman")
    }
    var periodType by remember(existingHabit) {
        mutableStateOf(existingHabit?.periodType ?: HabitPeriodType.DAILY)
    }
    var activeDays by remember(existingHabit) {
        mutableStateOf(existingHabit?.activeDays ?: ALL_DAYS_OF_WEEK)
    }
    var targetText by remember(existingHabit) {
        val init = when {
            existingHabit == null -> "1"
            existingHabit.inputType == HabitInputType.DURATION ->
                DurationParser.formatCompact(existingHabit.targetPerPeriod)
            else -> HabitValueFormatter.formatNumber(existingHabit.targetPerPeriod)
        }
        mutableStateOf(init)
    }
    var hasDailyMin by remember(existingHabit) { mutableStateOf(existingHabit?.dailyMinTarget != null) }
    var dailyMinText by remember(existingHabit) {
        val init = existingHabit?.dailyMinTarget?.let {
            if (existingHabit.inputType == HabitInputType.DURATION) {
                DurationParser.formatCompact(it)
            } else {
                HabitValueFormatter.formatNumber(it)
            }
        }.orEmpty()
        mutableStateOf(init)
    }
    var startDateText by remember(existingHabit) {
        mutableStateOf((existingHabit?.startDate ?: PaceCalculator.startOfWeek(today)).toString())
    }
    var hasEndDate by remember(existingHabit) { mutableStateOf(existingHabit?.endDate != null) }
    var endDateText by remember(existingHabit) {
        mutableStateOf(
            (existingHabit?.endDate ?: PaceCalculator.startOfWeek(today).plusWeeks(26).minusDays(1)).toString()
        )
    }

    var expandGoalSection by remember { mutableStateOf(existingHabit != null) }
    var expandScheduleSection by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedStart = runCatching { LocalDate.parse(startDateText.trim()) }.getOrNull()
    val parsedEnd = if (hasEndDate) runCatching { LocalDate.parse(endDateText.trim()) }.getOrNull() else null
    val parsedTarget = when (inputType) {
        HabitInputType.DURATION -> DurationParser.parseToMinutes(targetText).getOrNull()?.toDouble()
        else -> targetText.trim().replace(',', '.').toDoubleOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingHabit == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Card 1: Name & Color
            FormCard {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Nama Habit") },
                    placeholder = { Text("mis. Olahraga, Produktif, Baca Buku") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HABIT_COLORS.forEach { hex ->
                        val c = parseHexColor(hex)
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }

            // Card 2: Frequency (TickTick-inspired: DAILY M T W T F S S | WEEKLY | MONTHLY | TOTAL)
            FormCard {
                Text(
                    text = "Frequency",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        HabitPeriodType.DAILY to "DAILY",
                        HabitPeriodType.WEEKLY to "WEEKLY",
                        HabitPeriodType.MONTHLY to "MONTHLY",
                        HabitPeriodType.TOTAL_ONLY to "TOTAL"
                    ).forEach { (type, label) ->
                        val selected = periodType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    periodType = type
                                    if (type == HabitPeriodType.DAILY && inputType == HabitInputType.CHECKLIST) {
                                        targetText = "1"
                                    } else if (type == HabitPeriodType.WEEKLY && inputType == HabitInputType.CHECKLIST && targetText == "1") {
                                        targetText = "3"
                                    }
                                    errorMessage = null
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (periodType == HabitPeriodType.DAILY) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HABIT_DAY_CIRCLES.forEach { (isoDay, letter) ->
                            val enabled = isoDay in activeDays
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (enabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable {
                                        activeDays = if (enabled) {
                                            if (activeDays.size > 1) activeDays - isoDay else activeDays
                                        } else {
                                            activeDays + isoDay
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (enabled) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (activeDays.size == 7) "Aktif setiap hari (tap hari untuk nonaktifkan)"
                        else "Aktif ${activeDays.size} hari/pekan • hari abu-abu = libur",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Inline Target input (always accessible cleanly)
                if (!(periodType == HabitPeriodType.DAILY && inputType == HabitInputType.CHECKLIST)) {
                    val targetLabel = when (inputType) {
                        HabitInputType.DURATION -> "Target (${periodTypeLabel(periodType)}, format jam.menit mis. 10.00)"
                        HabitInputType.NUMERIC -> "Target (${periodTypeLabel(periodType)}, ${unitLabel.ifBlank { "unit" }})"
                        HabitInputType.CHECKLIST -> "Target kali (${periodTypeLabel(periodType)})"
                    }
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it; errorMessage = null },
                        label = { Text(targetLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Card 3: Clean Key-Value Rows (Goal, Start Date, End Date)
            FormCard {
                val goalSummary = when (inputType) {
                    HabitInputType.CHECKLIST -> "Checklist"
                    HabitInputType.NUMERIC -> "Angka (${unitLabel.ifBlank { "unit" }})"
                    HabitInputType.DURATION -> "Durasi (jam.menit)"
                }
                FormKeyValueRow(
                    label = "Goal & Tipe Input",
                    value = goalSummary,
                    onClick = { expandGoalSection = !expandGoalSection }
                )

                if (expandGoalSection) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = inputType == HabitInputType.CHECKLIST,
                            onClick = {
                                inputType = HabitInputType.CHECKLIST
                                targetText = if (periodType == HabitPeriodType.DAILY) "1" else "3"
                            },
                            label = { Text("Checklist") }
                        )
                        FilterChip(
                            selected = inputType == HabitInputType.NUMERIC,
                            onClick = {
                                inputType = HabitInputType.NUMERIC
                                if (targetText == "1" || targetText == "3") targetText = "100"
                            },
                            label = { Text("Angka") }
                        )
                        FilterChip(
                            selected = inputType == HabitInputType.DURATION,
                            onClick = {
                                inputType = HabitInputType.DURATION
                                if (targetText == "1" || targetText == "3") targetText = "10.00"
                            },
                            label = { Text("Durasi jam.menit") }
                        )
                    }

                    if (inputType == HabitInputType.NUMERIC) {
                        OutlinedTextField(
                            value = unitLabel,
                            onValueChange = { unitLabel = it },
                            label = { Text("Satuan (mis. halaman, km, kali)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (inputType != HabitInputType.CHECKLIST) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Target Minimal Harian (opsional)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = hasDailyMin, onCheckedChange = { hasDailyMin = it })
                        }
                        if (hasDailyMin) {
                            OutlinedTextField(
                                value = dailyMinText,
                                onValueChange = { dailyMinText = it },
                                label = { Text("Minimal per hari") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                FormKeyValueRow(
                    label = "Start Date & Goal Days",
                    value = if (hasEndDate) "$startDateText → $endDateText" else "$startDateText • Forever",
                    onClick = { expandScheduleSection = !expandScheduleSection }
                )

                if (expandScheduleSection) {
                    OutlinedTextField(
                        value = startDateText,
                        onValueChange = { startDateText = it; errorMessage = null },
                        label = { Text("Tanggal Mulai (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Batas Tanggal Selesai", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = hasEndDate, onCheckedChange = { hasEndDate = it })
                    }
                    if (hasEndDate) {
                        OutlinedTextField(
                            value = endDateText,
                            onValueChange = { endDateText = it; errorMessage = null },
                            label = { Text("Tanggal Selesai (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("4 Pekan" to 4L, "3 Bulan" to 13L, "6 Bulan" to 26L).forEach { (lbl, wks) ->
                                AssistChip(
                                    onClick = {
                                        val base = parsedStart ?: PaceCalculator.startOfWeek(today)
                                        endDateText = base.plusWeeks(wks).minusDays(1).toString()
                                    },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Catatan (opsional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (parsedStart != null && parsedEnd != null && parsedTarget != null && parsedTarget > 0.0 && !parsedEnd.isBefore(parsedStart)) {
                val previewHabit = Habit(
                    name = name.ifBlank { "Habit" },
                    inputType = inputType,
                    unitLabel = if (inputType == HabitInputType.NUMERIC) unitLabel else null,
                    periodType = periodType,
                    activeDays = activeDays,
                    targetPerPeriod = parsedTarget,
                    startDate = parsedStart,
                    endDate = parsedEnd
                )
                val full = PaceCalculator.calculatePace(previewHabit, emptyList(), parsedStart).fullTarget
                if (full != null) {
                    Text(
                        text = "Preview Target Penuh: ${HabitValueFormatter.formatValue(previewHabit, full)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        errorMessage = "Nama habit wajib diisi."
                        return@Button
                    }
                    val targetVal = if (periodType == HabitPeriodType.DAILY && inputType == HabitInputType.CHECKLIST) {
                        1.0
                    } else {
                        parsedTarget
                    }
                    if (targetVal == null || targetVal <= 0.0) {
                        errorMessage = "Target tidak valid (harus > 0)."
                        return@Button
                    }
                    if (parsedStart == null) {
                        errorMessage = "Format tanggal mulai harus YYYY-MM-DD."
                        return@Button
                    }
                    if (hasEndDate && (parsedEnd == null || parsedEnd.isBefore(parsedStart))) {
                        errorMessage = "Tanggal selesai harus >= tanggal mulai."
                        return@Button
                    }
                    val dailyMinVal = if (hasDailyMin && dailyMinText.isNotBlank()) {
                        when (inputType) {
                            HabitInputType.DURATION -> DurationParser.parseToMinutes(dailyMinText).getOrNull()?.toDouble()
                            else -> dailyMinText.trim().replace(',', '.').toDoubleOrNull()
                        }
                    } else null

                    val saved = Habit(
                        id = existingHabit?.id ?: UUID.randomUUID().toString(),
                        name = trimmedName,
                        description = description.trim(),
                        inputType = inputType,
                        unitLabel = when (inputType) {
                            HabitInputType.NUMERIC -> unitLabel.trim().ifEmpty { "unit" }
                            HabitInputType.DURATION -> "jam.menit"
                            HabitInputType.CHECKLIST -> "kali"
                        },
                        periodType = periodType,
                        activeDays = activeDays,
                        targetPerPeriod = targetVal,
                        dailyMinTarget = dailyMinVal,
                        startDate = parsedStart,
                        endDate = if (hasEndDate) parsedEnd else null,
                        colorHex = colorHex,
                        iconName = existingHabit?.iconName ?: "check_circle",
                        sortOrder = existingHabit?.sortOrder ?: 0,
                        isArchived = existingHabit?.isArchived ?: false,
                        createdAt = existingHabit?.createdAt ?: System.currentTimeMillis()
                    )
                    onSave(saved)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text("Simpan", fontWeight = FontWeight.SemiBold)
            }

            if (existingHabit != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    onArchiveToggle?.let { toggle ->
                        TextButton(onClick = { toggle(existingHabit.id, !existingHabit.isArchived); onDismiss() }) {
                            Text(if (existingHabit.isArchived) "Aktifkan Kembali" else "Arsipkan")
                        }
                    }
                    onDelete?.let { del ->
                        TextButton(onClick = { del(existingHabit.id); onDismiss() }) {
                            Text("Hapus", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun FormKeyValueRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun periodTypeLabel(periodType: HabitPeriodType): String = when (periodType) {
    HabitPeriodType.DAILY -> "per hari aktif"
    HabitPeriodType.WEEKLY -> "per pekan"
    HabitPeriodType.MONTHLY -> "per bulan"
    HabitPeriodType.TOTAL_ONLY -> "total"
}
