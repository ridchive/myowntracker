package com.ridchive.myowntracker.ui.tasks.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.model.RecurrenceFrequency
import com.ridchive.myowntracker.domain.model.RecurrenceRule
import com.ridchive.myowntracker.domain.model.SmartListType
import com.ridchive.myowntracker.domain.model.Tag
import com.ridchive.myowntracker.domain.model.Task
import com.ridchive.myowntracker.domain.model.TaskList
import com.ridchive.myowntracker.domain.model.TaskPriority
import com.ridchive.myowntracker.ui.tasks.TaskFilterDestination
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskQuickAddSheet(
    today: LocalDate,
    currentDestination: TaskFilterDestination,
    availableLists: List<TaskList>,
    availableTags: List<Tag>,
    onDismiss: () -> Unit,
    onSave: (Task, List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultDate = when (currentDestination) {
        is TaskFilterDestination.Smart -> when (currentDestination.type) {
            SmartListType.TODAY, SmartListType.NEXT_7_DAYS -> today
            else -> null
        }
        else -> null
    }
    val defaultListId = (currentDestination as? TaskFilterDestination.CustomList)?.listId
    val defaultTags = (currentDestination as? TaskFilterDestination.TagFilter)?.let { setOf(it.tagId) } ?: emptySet()

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(defaultDate) }
    var priority by remember { mutableStateOf(TaskPriority.NONE) }
    var selectedListId by remember { mutableStateOf(defaultListId) }
    var selectedTagIds by remember { mutableStateOf(defaultTags) }
    var recurrenceFreq by remember { mutableStateOf(RecurrenceFrequency.NONE) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Tambah Task Baru", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Apa yang ingin dikerjakan?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = { Text("Catatan (opsional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Date quick chips
            Text("Tanggal", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = dueDate == null,
                    onClick = { dueDate = null },
                    label = { Text("Tanpa Tanggal") }
                )
                FilterChip(
                    selected = dueDate == today,
                    onClick = { dueDate = today },
                    label = { Text("Hari Ini") }
                )
                FilterChip(
                    selected = dueDate == today.plusDays(1),
                    onClick = { dueDate = today.plusDays(1) },
                    label = { Text("Besok") }
                )
                FilterChip(
                    selected = dueDate == today.plusWeeks(1),
                    onClick = { dueDate = today.plusWeeks(1) },
                    label = { Text("+1 Pekan") }
                )
            }

            // Priority chips
            Text("Prioritas", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    TaskPriority.NONE to "None",
                    TaskPriority.LOW to "Low",
                    TaskPriority.MEDIUM to "Medium",
                    TaskPriority.HIGH to "High"
                ).forEach { (p, label) ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(label, color = if (p == TaskPriority.NONE) MaterialTheme.colorScheme.onSurface else priorityColor(p)) }
                    )
                }
            }

            // Recurrence chips
            Text("Ulangi", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    RecurrenceFrequency.NONE to "Tidak",
                    RecurrenceFrequency.DAILY to "Harian",
                    RecurrenceFrequency.WEEKLY to "Mingguan",
                    RecurrenceFrequency.MONTHLY to "Bulanan"
                ).forEach { (freq, label) ->
                    FilterChip(
                        selected = recurrenceFreq == freq,
                        onClick = { recurrenceFreq = freq },
                        label = { Text(label) }
                    )
                }
            }

            // List picker
            if (availableLists.isNotEmpty()) {
                Text("List", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedListId == null,
                        onClick = { selectedListId = null },
                        label = { Text("Inbox") }
                    )
                    availableLists.forEach { list ->
                        FilterChip(
                            selected = selectedListId == list.id,
                            onClick = { selectedListId = list.id },
                            label = { Text(list.name) }
                        )
                    }
                }
            }

            // Tags picker
            if (availableTags.isNotEmpty()) {
                Text("Tags", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableTags.forEach { tag ->
                        val isSelected = tag.id in selectedTagIds
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTagIds = if (isSelected) selectedTagIds - tag.id else selectedTagIds + tag.id
                            },
                            label = { Text("#${tag.name}") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        val rule = if (recurrenceFreq == RecurrenceFrequency.NONE) {
                            null
                        } else {
                            RecurrenceRule(frequency = recurrenceFreq, interval = 1)
                        }
                        val task = Task(
                            id = UUID.randomUUID().toString(),
                            listId = selectedListId,
                            title = title.trim(),
                            notes = notes.trim(),
                            priority = priority,
                            dueDate = dueDate ?: if (rule != null) today else null,
                            recurrenceRule = rule
                        )
                        onSave(task, selectedTagIds.toList())
                    }
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null)
                    Text("  Simpan")
                }
            }
        }
    }
}
