package com.ridchive.myowntracker.ui.habits.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.calculator.DurationParser
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.ui.habits.HabitQuickInputTarget
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val DIALOG_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale("id", "ID"))

@Composable
fun HabitQuickInputDialog(
    target: HabitQuickInputTarget,
    onDismiss: () -> Unit,
    onSave: (value: Double, note: String?) -> Unit
) {
    val habit = target.habit
    val initialText = remember(target) {
        if (target.existingValue <= 0.0) {
            ""
        } else {
            when (habit.inputType) {
                HabitInputType.DURATION -> DurationParser.formatCompact(target.existingValue)
                HabitInputType.NUMERIC -> HabitValueFormatter.formatNumber(target.existingValue)
                HabitInputType.CHECKLIST -> if (target.existingValue > 0.0) "1" else "0"
            }
        }
    }

    var inputText by remember(target) { mutableStateOf(initialText) }
    var noteText by remember(target) { mutableStateOf(target.existingNote.orEmpty()) }
    var errorMessage by remember(target) { mutableStateOf<String?>(null) }

    fun parseCurrentValue(): Result<Double> {
        val trimmed = inputText.trim()
        if (trimmed.isEmpty() || trimmed == "0") return Result.success(0.0)
        return when (habit.inputType) {
            HabitInputType.DURATION -> DurationParser.parseToMinutes(trimmed).map { it.toDouble() }
            HabitInputType.NUMERIC -> {
                val parsed = trimmed.replace(',', '.').toDoubleOrNull()
                if (parsed == null || parsed < 0.0) {
                    Result.failure(IllegalArgumentException("Masukkan angka yang valid (>= 0)"))
                } else {
                    Result.success(parsed)
                }
            }
            HabitInputType.CHECKLIST -> Result.success(if (trimmed == "1") 1.0 else 0.0)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = target.date.format(DIALOG_DATE_FMT),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val fieldLabel = when (habit.inputType) {
                    HabitInputType.DURATION -> "Durasi (jam.menit, mis. 2.30)"
                    HabitInputType.NUMERIC -> "Jumlah (${habit.unitLabel ?: "unit"})"
                    HabitInputType.CHECKLIST -> "Status"
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        errorMessage = null
                    },
                    label = { Text(fieldLabel) },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = {
                        when {
                            errorMessage != null -> Text(errorMessage!!)
                            habit.inputType == HabitInputType.DURATION && inputText.isNotBlank() -> {
                                val parsed = DurationParser.parseToMinutes(inputText)
                                parsed.onSuccess { mins ->
                                    Text("= ${DurationParser.formatHuman(mins)} ($mins menit)")
                                }.onFailure { err ->
                                    Text(
                                        text = err.message ?: "Format tidak valid",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick add helper chips
                if (habit.inputType == HabitInputType.DURATION) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("+30m" to 30, "+1j" to 60, "+2j" to 120).forEach { (label, addMin) ->
                            AssistChip(
                                onClick = {
                                    val base = parseCurrentValue().getOrDefault(0.0).roundToInt()
                                    inputText = DurationParser.formatCompact(base + addMin)
                                    errorMessage = null
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                } else if (habit.inputType == HabitInputType.NUMERIC) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("+5" to 5.0, "+10" to 10.0, "+25" to 25.0).forEach { (label, addVal) ->
                            AssistChip(
                                onClick = {
                                    val base = parseCurrentValue().getOrDefault(0.0)
                                    inputText = HabitValueFormatter.formatNumber(base + addVal)
                                    errorMessage = null
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Catatan (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (target.existingValue > 0.0) {
                    TextButton(onClick = { onSave(0.0, null) }) {
                        Text("Hapus", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        parseCurrentValue()
                            .onSuccess { value -> onSave(value, noteText) }
                            .onFailure { err -> errorMessage = err.message }
                    }
                ) {
                    Text("Simpan")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
