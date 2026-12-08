package com.ridchive.myowntracker.ui.tasks.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.model.RecurrenceFrequency
import com.ridchive.myowntracker.domain.model.RecurrenceRule
import com.ridchive.myowntracker.domain.model.SmartListType
import com.ridchive.myowntracker.domain.model.Tag
import com.ridchive.myowntracker.domain.model.Task
import com.ridchive.myowntracker.domain.model.TaskList
import com.ridchive.myowntracker.domain.model.TaskPriority
import com.ridchive.myowntracker.ui.tasks.TaskFilterDestination
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID

private val COMPACT_DATE_FMT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/**
 * TickTick-inspired Compact Quick Add Bar:
 * Clean title input + 1 horizontal icon toolbar (Date, Priority, Tag, List, More -> Convert to Note) + Send.
 */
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
    val defaultIsNote = currentDestination == TaskFilterDestination.Smart(SmartListType.NOTES)

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isNote by remember { mutableStateOf(defaultIsNote) }
    var dueDate by remember { mutableStateOf(defaultDate) }
    var priority by remember { mutableStateOf(TaskPriority.NONE) }
    var selectedListId by remember { mutableStateOf(defaultListId) }
    var selectedTagIds by remember { mutableStateOf(defaultTags) }
    var recurrenceFreq by remember { mutableStateOf(RecurrenceFrequency.NONE) }

    var showDateMenu by remember { mutableStateOf(false) }
    var showPriorityMenu by remember { mutableStateOf(false) }
    var showTagMenu by remember { mutableStateOf(false) }
    var showListMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val nextMonday = remember(today) { today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(if (isNote) "Judul catatan..." else "What would you like to do?")
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (isNote) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("Tulis isi catatan...") },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Show lightweight summary pills ONLY for chosen attributes
            val hasBadges = isNote || dueDate != null || priority != TaskPriority.NONE ||
                selectedListId != null || selectedTagIds.isNotEmpty() || recurrenceFreq != RecurrenceFrequency.NONE
            if (hasBadges) {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isNote) {
                        SummaryPill("Note", MaterialTheme.colorScheme.primary)
                    }
                    dueDate?.let { d ->
                        val label = when (d) {
                            today -> "Today"
                            today.plusDays(1) -> "Tomorrow"
                            else -> d.format(COMPACT_DATE_FMT)
                        }
                        SummaryPill(label, MaterialTheme.colorScheme.primary)
                    }
                    if (priority != TaskPriority.NONE) {
                        SummaryPill(priority.name.lowercase().replaceFirstChar { it.uppercase() }, priorityColor(priority))
                    }
                    if (recurrenceFreq != RecurrenceFrequency.NONE) {
                        SummaryPill(recurrenceFreq.name.lowercase(), MaterialTheme.colorScheme.secondary)
                    }
                    selectedListId?.let { lid ->
                        availableLists.firstOrNull { it.id == lid }?.let {
                            SummaryPill(it.name, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    selectedTagIds.forEach { tid ->
                        availableTags.firstOrNull { it.id == tid }?.let {
                            SummaryPill("#${it.name}", MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // TickTick 1-row icon toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Date + Repeat popover
                    if (!isNote) {
                        Box {
                            IconButton(onClick = { showDateMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Tanggal",
                                    tint = if (dueDate != null) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(expanded = showDateMenu, onDismissRequest = { showDateMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Today") },
                                    onClick = { dueDate = today; showDateMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Tomorrow") },
                                    onClick = { dueDate = today.plusDays(1); showDateMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Next Monday") },
                                    onClick = { dueDate = nextMonday; showDateMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("No Date") },
                                    onClick = { dueDate = null; showDateMenu = false }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Repeat: Daily") },
                                    onClick = { recurrenceFreq = RecurrenceFrequency.DAILY; showDateMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Repeat: Weekly") },
                                    onClick = { recurrenceFreq = RecurrenceFrequency.WEEKLY; showDateMenu = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("Repeat: None") },
                                    onClick = { recurrenceFreq = RecurrenceFrequency.NONE; showDateMenu = false }
                                )
                            }
                        }

                        // Priority popover
                        Box {
                            IconButton(onClick = { showPriorityMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Flag,
                                    contentDescription = "Prioritas",
                                    tint = if (priority != TaskPriority.NONE) priorityColor(priority)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(expanded = showPriorityMenu, onDismissRequest = { showPriorityMenu = false }) {
                                listOf(
                                    TaskPriority.HIGH to "High Priority",
                                    TaskPriority.MEDIUM to "Medium Priority",
                                    TaskPriority.LOW to "Low Priority",
                                    TaskPriority.NONE to "No Priority"
                                ).forEach { (p, lbl) ->
                                    DropdownMenuItem(
                                        text = { Text(lbl) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Flag,
                                                contentDescription = null,
                                                tint = priorityColor(p)
                                            )
                                        },
                                        onClick = { priority = p; showPriorityMenu = false }
                                    )
                                }
                            }
                        }
                    }

                    // Tag popover
                    Box {
                        IconButton(onClick = { showTagMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Label,
                                contentDescription = "Tag",
                                tint = if (selectedTagIds.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(expanded = showTagMenu, onDismissRequest = { showTagMenu = false }) {
                            if (availableTags.isEmpty()) {
                                DropdownMenuItem(text = { Text("Belum ada tag") }, onClick = { showTagMenu = false })
                            } else {
                                availableTags.forEach { tag ->
                                    val selected = tag.id in selectedTagIds
                                    DropdownMenuItem(
                                        text = { Text("${if (selected) "✓ " else ""}#${tag.name}") },
                                        onClick = {
                                            selectedTagIds = if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // List popover
                    Box {
                        IconButton(onClick = { showListMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Inbox,
                                contentDescription = "List",
                                tint = if (selectedListId != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(expanded = showListMenu, onDismissRequest = { showListMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("${if (selectedListId == null) "✓ " else ""}Inbox") },
                                onClick = { selectedListId = null; showListMenu = false }
                            )
                            availableLists.forEach { list ->
                                DropdownMenuItem(
                                    text = { Text("${if (selectedListId == list.id) "✓ " else ""}${list.name}") },
                                    onClick = { selectedListId = list.id; showListMenu = false }
                                )
                            }
                        }
                    }

                    // More (•••) -> Convert to Note / Task
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Lainnya",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isNote) "Convert to Task" else "Convert to Note") },
                                leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                                onClick = {
                                    isNote = !isNote
                                    showMoreMenu = false
                                }
                            )
                        }
                    }
                }

                // Send button
                FilledIconButton(
                    onClick = {
                        val trimmed = title.trim()
                        if (trimmed.isEmpty()) return@FilledIconButton
                        val rule = if (!isNote && recurrenceFreq != RecurrenceFrequency.NONE) {
                            RecurrenceRule(frequency = recurrenceFreq, interval = 1)
                        } else null
                        val newTask = Task(
                            id = UUID.randomUUID().toString(),
                            listId = selectedListId,
                            title = trimmed,
                            notes = notes.trim(),
                            isNote = isNote,
                            priority = if (isNote) TaskPriority.NONE else priority,
                            dueDate = if (isNote) null else dueDate,
                            recurrenceRule = rule
                        )
                        onSave(newTask, selectedTagIds.toList())
                    },
                    enabled = title.trim().isNotEmpty(),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Simpan",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
