package com.ridchive.myowntracker.ui.tasks.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.model.RecurrenceFrequency
import com.ridchive.myowntracker.domain.model.RecurrenceRule
import com.ridchive.myowntracker.domain.model.Tag
import com.ridchive.myowntracker.domain.model.Task
import com.ridchive.myowntracker.domain.model.TaskList
import com.ridchive.myowntracker.domain.model.TaskPriority
import com.ridchive.myowntracker.domain.model.TaskSection
import com.ridchive.myowntracker.domain.model.TaskWithDetails
import java.time.LocalDate

private val ISO_DAY_LABELS = listOf(
    1 to "Sen",
    2 to "Sel",
    3 to "Rab",
    4 to "Kam",
    5 to "Jum",
    6 to "Sab",
    7 to "Min"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailSheet(
    item: TaskWithDetails,
    availableLists: List<TaskList>,
    availableSections: List<TaskSection>,
    availableTags: List<Tag>,
    onDismiss: () -> Unit,
    onSave: (Task, List<String>) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onConvertNoteMode: (String, Boolean) -> Unit,
    onDeleteToTrash: (String) -> Unit,
    onAddSubtask: (String, String) -> Unit,
    onToggleSubtask: (String, Boolean) -> Unit,
    onDeleteSubtask: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val task = item.task

    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var dueDateText by remember(task.id) { mutableStateOf(task.dueDate?.toString().orEmpty()) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var listId by remember(task.id) { mutableStateOf(task.listId) }
    var sectionId by remember(task.id) { mutableStateOf(task.sectionId) }
    var selectedTagIds by remember(task.id) { mutableStateOf(item.tags.map { it.id }.toSet()) }
    var recurrenceFreq by remember(task.id) {
        mutableStateOf(task.recurrenceRule?.frequency ?: RecurrenceFrequency.NONE)
    }
    var recurrenceDays by remember(task.id) {
        mutableStateOf(task.recurrenceRule?.daysOfWeek ?: emptySet())
    }
    var newSubtaskTitle by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (task.isNote) "Detail Note" else "Detail Task",
                    style = MaterialTheme.typography.titleLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = task.isPinned,
                        onClick = { onTogglePin(task.id, !task.isPinned) },
                        label = { Text(if (task.isPinned) "Pinned" else "Pin") }
                    )
                    FilterChip(
                        selected = task.isNote,
                        onClick = { onConvertNoteMode(task.id, !task.isNote) },
                        label = { Text(if (task.isNote) "→ Task" else "→ Note") }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorText = null },
                label = { Text("Judul Task") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan / Deskripsi") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = dueDateText,
                onValueChange = { dueDateText = it; errorText = null },
                label = { Text("Tanggal Jatuh Tempo (YYYY-MM-DD, kosong = tanpa tanggal)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Priority
            Text("Prioritas", style = MaterialTheme.typography.labelLarge)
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

            // Recurrence
            Text("Pengulangan (Recurring)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    RecurrenceFrequency.NONE to "Tidak",
                    RecurrenceFrequency.DAILY to "Harian",
                    RecurrenceFrequency.WEEKLY to "Mingguan",
                    RecurrenceFrequency.MONTHLY to "Bulanan",
                    RecurrenceFrequency.YEARLY to "Tahunan"
                ).forEach { (freq, label) ->
                    FilterChip(
                        selected = recurrenceFreq == freq,
                        onClick = { recurrenceFreq = freq },
                        label = { Text(label) }
                    )
                }
            }
            if (recurrenceFreq == RecurrenceFrequency.WEEKLY) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ISO_DAY_LABELS.forEach { (isoDay, label) ->
                        val selected = isoDay in recurrenceDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                recurrenceDays = if (selected) recurrenceDays - isoDay else recurrenceDays + isoDay
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // List & Section
            Text("List", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = listId == null,
                    onClick = { listId = null; sectionId = null },
                    label = { Text("Inbox") }
                )
                availableLists.forEach { list ->
                    FilterChip(
                        selected = listId == list.id,
                        onClick = { listId = list.id },
                        label = { Text(list.name) }
                    )
                }
            }

            if (availableSections.isNotEmpty() && listId != null) {
                Text("Section", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = sectionId == null,
                        onClick = { sectionId = null },
                        label = { Text("Tanpa Section") }
                    )
                    availableSections.filter { it.listId == listId }.forEach { sec ->
                        FilterChip(
                            selected = sectionId == sec.id,
                            onClick = { sectionId = sec.id },
                            label = { Text(sec.name) }
                        )
                    }
                }
            }

            // Tags
            if (availableTags.isNotEmpty()) {
                Text("Tags", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableTags.forEach { tag ->
                        val selected = tag.id in selectedTagIds
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedTagIds = if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                            },
                            label = { Text("#${tag.name}") }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Subtasks CRUD
            Text(
                text = "Subtasks (${item.subtasks.count { it.isCompleted }}/${item.subtasks.size})",
                style = MaterialTheme.typography.titleSmall
            )
            item.subtasks.forEach { sub ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = sub.isCompleted,
                        onCheckedChange = { onToggleSubtask(sub.id, it) }
                    )
                    Text(
                        text = sub.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    )
                    IconButton(onClick = { onDeleteSubtask(sub.id) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Hapus subtask")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    placeholder = { Text("Tambah subtask...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = newSubtaskTitle.isNotBlank(),
                    onClick = {
                        onAddSubtask(task.id, newSubtaskTitle)
                        newSubtaskTitle = ""
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah subtask")
                }
            }

            if (errorText != null) {
                Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { onDeleteToTrash(task.id) }) {
                    Text("Pindah ke Trash", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        if (trimmedTitle.isEmpty()) {
                            errorText = "Judul task wajib diisi"
                            return@Button
                        }
                        val parsedDue = if (dueDateText.isBlank()) {
                            null
                        } else {
                            runCatching { LocalDate.parse(dueDateText.trim()) }.getOrElse {
                                errorText = "Format tanggal harus YYYY-MM-DD"
                                return@Button
                            }
                        }
                        val rule = if (recurrenceFreq == RecurrenceFrequency.NONE) {
                            null
                        } else {
                            RecurrenceRule(
                                frequency = recurrenceFreq,
                                interval = 1,
                                daysOfWeek = if (recurrenceFreq == RecurrenceFrequency.WEEKLY) recurrenceDays else emptySet()
                            )
                        }
                        onSave(
                            task.copy(
                                title = trimmedTitle,
                                notes = notes.trim(),
                                dueDate = parsedDue,
                                priority = priority,
                                listId = listId,
                                sectionId = sectionId,
                                recurrenceRule = rule
                            ),
                            selectedTagIds.toList()
                        )
                        onDismiss()
                    }
                ) {
                    Text("Simpan Perubahan")
                }
            }
        }
    }
}
