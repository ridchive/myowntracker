package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.calculator.DurationParser
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import java.time.LocalDate
import java.util.UUID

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
    var inputType by remember(existingHabit) {
        mutableStateOf(existingHabit?.inputType ?: HabitInputType.CHECKLIST)
    }
    var unitLabel by remember(existingHabit) {
        mutableStateOf(existingHabit?.unitLabel ?: "halaman")
    }
    var periodType by remember(existingHabit) {
        mutableStateOf(existingHabit?.periodType ?: HabitPeriodType.WEEKLY)
    }
    var targetText by remember(existingHabit) {
        val init = when {
            existingHabit == null -> "3"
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
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedStart = runCatching { LocalDate.parse(startDateText.trim()) }.getOrNull()
    val parsedEnd = if (hasEndDate) runCatching { LocalDate.parse(endDateText.trim()) }.getOrNull() else null
    val parsedTarget = when (inputType) {
        HabitInputType.DURATION -> DurationParser.parseToMinutes(targetText).getOrNull()?.toDouble()
        else -> targetText.trim().replace(',', '.').toDoubleOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingHabit == null) "Buat Habit / Target Baru" else "Edit Habit",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Nama Habit / Target") },
                placeholder = { Text("Contoh: Produktif Deep Work, Tahajjud, Baca Buku") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Catatan / Deskripsi (opsional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Tipe Input", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = inputType == HabitInputType.CHECKLIST,
                    onClick = { inputType = HabitInputType.CHECKLIST },
                    label = { Text("Checklist") }
                )
                FilterChip(
                    selected = inputType == HabitInputType.NUMERIC,
                    onClick = { inputType = HabitInputType.NUMERIC },
                    label = { Text("Angka + Satuan") }
                )
                FilterChip(
                    selected = inputType == HabitInputType.DURATION,
                    onClick = { inputType = HabitInputType.DURATION },
                    label = { Text("Durasi (jam.menit)") }
                )
            }

            if (inputType == HabitInputType.NUMERIC) {
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text("Satuan Custom") },
                    placeholder = { Text("halaman, km, gelas, sesi...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("halaman", "jam", "km", "kali", "sesi").forEach { preset ->
                        AssistChip(
                            onClick = { unitLabel = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            Text("Periode Target", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = periodType == HabitPeriodType.WEEKLY,
                    onClick = { periodType = HabitPeriodType.WEEKLY },
                    label = { Text("Per Pekan (Sen–Min)") }
                )
                FilterChip(
                    selected = periodType == HabitPeriodType.MONTHLY,
                    onClick = { periodType = HabitPeriodType.MONTHLY },
                    label = { Text("Per Bulan") }
                )
                FilterChip(
                    selected = periodType == HabitPeriodType.TOTAL_ONLY,
                    onClick = { periodType = HabitPeriodType.TOTAL_ONLY },
                    label = { Text("Total Saja") }
                )
            }

            val targetFieldLabel = when (inputType) {
                HabitInputType.DURATION -> "Target (${periodTypeLabel(periodType)}, mis. 10 atau 10.30)"
                HabitInputType.CHECKLIST -> "Target (${periodTypeLabel(periodType)}, mis. 3)"
                HabitInputType.NUMERIC -> "Target (${periodTypeLabel(periodType)} dalam ${unitLabel.ifBlank { "unit" }})"
            }
            OutlinedTextField(
                value = targetText,
                onValueChange = {
                    targetText = it
                    errorMessage = null
                },
                label = { Text(targetFieldLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Optional daily min target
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
                        label = {
                            Text(
                                if (inputType == HabitInputType.DURATION) {
                                    "Min. harian (jam.menit, mis. 1.30)"
                                } else {
                                    "Min. harian (${unitLabel.ifBlank { "unit" }})"
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HorizontalDivider()

            // Start Date
            OutlinedTextField(
                value = startDateText,
                onValueChange = {
                    startDateText = it
                    errorMessage = null
                },
                label = { Text("Tanggal Mulai (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(
                    onClick = { startDateText = PaceCalculator.startOfWeek(today).toString() },
                    label = { Text("Senin Ini") }
                )
                AssistChip(
                    onClick = { startDateText = today.toString() },
                    label = { Text("Hari Ini") }
                )
                AssistChip(
                    onClick = { startDateText = today.withDayOfMonth(1).toString() },
                    label = { Text("Awal Bulan") }
                )
            }

            // Optional End Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Punya Tanggal Selesai (Target Penuh)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = hasEndDate, onCheckedChange = { hasEndDate = it })
            }
            if (hasEndDate) {
                OutlinedTextField(
                    value = endDateText,
                    onValueChange = {
                        endDateText = it
                        errorMessage = null
                    },
                    label = { Text("Tanggal Selesai (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (parsedStart != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = { endDateText = parsedStart.plusWeeks(4).minusDays(1).toString() },
                            label = { Text("+4 Pekan") }
                        )
                        AssistChip(
                            onClick = { endDateText = parsedStart.plusMonths(3).minusDays(1).toString() },
                            label = { Text("+3 Bulan") }
                        )
                        AssistChip(
                            onClick = { endDateText = parsedStart.plusWeeks(26).minusDays(1).toString() },
                            label = { Text("+26 Pekan (6 Bln)") }
                        )
                    }
                }
            }

            // Live Preview of Full Target
            if (parsedStart != null && parsedEnd != null && !parsedEnd.isBefore(parsedStart) && parsedTarget != null && parsedTarget > 0) {
                val previewHabit = Habit(
                    name = name.ifBlank { "Preview" },
                    inputType = inputType,
                    unitLabel = if (inputType == HabitInputType.DURATION) "jam.menit" else unitLabel,
                    periodType = periodType,
                    targetPerPeriod = parsedTarget,
                    startDate = parsedStart,
                    endDate = parsedEnd
                )
                val previewPace = PaceCalculator.calculatePace(previewHabit, emptyList(), parsedStart)
                val fullText = previewPace.fullTarget?.let {
                    HabitValueFormatter.formatValue(previewHabit, it)
                }
                if (fullText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Preview Target Penuh",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "$fullText (${previewPace.totalPeriods ?: 1} periode)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (existingHabit != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        onArchiveToggle?.let { toggle ->
                            TextButton(onClick = {
                                toggle(existingHabit.id, !existingHabit.isArchived)
                                onDismiss()
                            }) {
                                Text(if (existingHabit.isArchived) "Aktifkan" else "Arsipkan")
                            }
                        }
                        onDelete?.let { del ->
                            TextButton(onClick = { del(existingHabit.id) }) {
                                Text("Hapus", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                }

                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        if (trimmedName.isEmpty()) {
                            errorMessage = "Nama habit wajib diisi"
                            return@Button
                        }
                        if (parsedStart == null) {
                            errorMessage = "Format tanggal mulai harus YYYY-MM-DD"
                            return@Button
                        }
                        if (hasEndDate && (parsedEnd == null || parsedEnd.isBefore(parsedStart))) {
                            errorMessage = "Tanggal selesai harus valid dan tidak sebelum tanggal mulai"
                            return@Button
                        }
                        val validTarget = parsedTarget
                        if (validTarget == null || validTarget <= 0.0) {
                            errorMessage = if (inputType == HabitInputType.DURATION) {
                                "Target durasi tidak valid (gunakan format jam.menit, mis. 10 atau 10.30)"
                            } else {
                                "Nilai target harus lebih dari 0"
                            }
                            return@Button
                        }
                        val validDailyMin = if (hasDailyMin && inputType != HabitInputType.CHECKLIST && dailyMinText.isNotBlank()) {
                            val parsedMin = when (inputType) {
                                HabitInputType.DURATION -> DurationParser.parseToMinutes(dailyMinText).getOrNull()?.toDouble()
                                else -> dailyMinText.trim().replace(',', '.').toDoubleOrNull()
                            }
                            if (parsedMin == null || parsedMin <= 0.0) {
                                errorMessage = "Target minimal harian tidak valid"
                                return@Button
                            }
                            parsedMin
                        } else {
                            null
                        }

                        val saved = (existingHabit ?: Habit(
                            id = UUID.randomUUID().toString(),
                            name = trimmedName,
                            inputType = inputType,
                            periodType = periodType,
                            targetPerPeriod = validTarget,
                            startDate = parsedStart
                        )).copy(
                            name = trimmedName,
                            description = description.trim(),
                            inputType = inputType,
                            unitLabel = when (inputType) {
                                HabitInputType.DURATION -> "jam.menit"
                                HabitInputType.CHECKLIST -> "kali"
                                HabitInputType.NUMERIC -> unitLabel.trim().ifBlank { "unit" }
                            },
                            periodType = periodType,
                            targetPerPeriod = validTarget,
                            dailyMinTarget = validDailyMin,
                            startDate = parsedStart,
                            endDate = if (hasEndDate) parsedEnd else null
                        )
                        onSave(saved)
                    }
                ) {
                    Text("Simpan Habit")
                }
            }
        }
    }
}

private fun periodTypeLabel(periodType: HabitPeriodType): String = when (periodType) {
    HabitPeriodType.WEEKLY -> "per pekan"
    HabitPeriodType.MONTHLY -> "per bulan"
    HabitPeriodType.TOTAL_ONLY -> "total"
}
