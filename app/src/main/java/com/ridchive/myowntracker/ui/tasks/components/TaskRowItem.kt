package com.ridchive.myowntracker.ui.tasks.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ridchive.myowntracker.domain.model.RecurrenceFrequency
import com.ridchive.myowntracker.domain.model.TaskPriority
import com.ridchive.myowntracker.domain.model.TaskWithDetails
import com.ridchive.myowntracker.ui.theme.TrackerTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TASK_DATE_FMT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

@Composable
fun priorityColor(priority: TaskPriority): Color {
    val extended = TrackerTheme.colors
    return when (priority) {
        TaskPriority.HIGH -> extended.priorityHigh
        TaskPriority.MEDIUM -> extended.priorityMedium
        TaskPriority.LOW -> extended.priorityLow
        TaskPriority.NONE -> extended.priorityNone
    }
}

@Composable
fun TickTickPriorityCheckbox(
    priority: TaskPriority,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ringColor = priorityColor(priority)
    Box(
        modifier = modifier
            .size(20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) ringColor else Color.Transparent)
            .border(width = 1.8.dp, color = ringColor, shape = RoundedCornerShape(6.dp))
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selesai",
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskRowItem(
    item: TaskWithDetails,
    today: LocalDate,
    isTrashView: Boolean,
    onToggleComplete: () -> Unit,
    onToggleSubtask: (String, Boolean) -> Unit,
    onClick: () -> Unit,
    onSwipeRescheduleTomorrow: () -> Unit,
    onSwipeTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subtasksExpanded by remember(item.task.id) { mutableStateOf(false) }

    val rowContent: @Composable () -> Unit = {
        val task = item.task
        val isOverdue = !task.isNote && !task.isCompleted && task.dueDate != null && task.dueDate.isBefore(today)
        val completedSubtasks = item.subtasks.count { it.isCompleted }
        val hasRecurring = !task.isNote && task.recurrenceRule != null &&
            task.recurrenceRule.frequency != RecurrenceFrequency.NONE

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: Note icon or Priority Checkbox (hidden in Trash)
                if (!isTrashView) {
                    Box(modifier = Modifier.padding(top = 2.dp)) {
                        if (task.isNote) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = "Note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            TickTickPriorityCheckbox(
                                priority = task.priority,
                                checked = task.isCompleted,
                                onToggle = onToggleComplete
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (task.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (task.isNote) {
                        val createdDate = remember(task.createdAt) {
                            Instant.ofEpochMilli(task.createdAt)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                                .format(TASK_DATE_FMT)
                        }
                        val preview = task.notes.ifBlank { "" }
                        Text(
                            text = if (preview.isNotEmpty()) "Created $createdDate  $preview" else "Created $createdDate",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        val hasMeta = task.dueDate != null || hasRecurring || item.subtasks.isNotEmpty() || item.tags.isNotEmpty()
                        if (hasMeta) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                task.dueDate?.let { d ->
                                    val dateText = when (d) {
                                        today -> "Today"
                                        today.plusDays(1) -> "Tomorrow"
                                        else -> d.format(TASK_DATE_FMT)
                                    }
                                    Text(
                                        text = dateText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOverdue) TrackerTheme.colors.overdueRed
                                        else MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (hasRecurring) {
                                    Icon(
                                        imageVector = Icons.Rounded.Repeat,
                                        contentDescription = "Berulang",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                if (item.subtasks.isNotEmpty()) {
                                    Text(
                                        text = "$completedSubtasks/${item.subtasks.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                item.tags.forEach { tag ->
                                    Text(
                                        text = "#${tag.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline subtask expand chevron (clean, no cluttered up/down arrows)
                if (!isTrashView && !task.isNote && item.subtasks.isNotEmpty()) {
                    IconButton(
                        onClick = { subtasksExpanded = !subtasksExpanded },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = if (subtasksExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Subtasks",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isTrashView) {
                    Row {
                        IconButton(onClick = onRestore, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.RestoreFromTrash,
                                contentDescription = "Pulihkan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onDeleteForever, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus permanen",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Inline expandable subtasks list
            if (!isTrashView && subtasksExpanded && item.subtasks.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp, top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.subtasks.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSubtask(sub.id, !sub.isCompleted) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TickTickPriorityCheckbox(
                                priority = TaskPriority.NONE,
                                checked = sub.isCompleted,
                                onToggle = { onToggleSubtask(sub.id, !sub.isCompleted) },
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sub.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }
                }
            }
        }
    }

    if (isTrashView) {
        Box(modifier = modifier) { rowContent() }
        return
    }

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (!item.task.isNote) onSwipeRescheduleTomorrow()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeTrash()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        backgroundContent = {
            val direction = swipeState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primary
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                else -> Color.Transparent
            }
            val align = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                Alignment.CenterStart
            } else {
                Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = align
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Icon(Icons.Rounded.Event, contentDescription = "Besok", tint = Color.White)
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Trash", tint = Color.White)
                }
            }
        },
        content = { rowContent() }
    )
}
