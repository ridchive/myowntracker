package com.ridchive.myowntracker.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridchive.myowntracker.domain.model.SmartListType
import com.ridchive.myowntracker.domain.model.TaskWithDetails
import com.ridchive.myowntracker.ui.tasks.components.TaskDetailSheet
import com.ridchive.myowntracker.ui.tasks.components.TaskOrgDialog
import com.ridchive.myowntracker.ui.tasks.components.TaskQuickAddSheet
import com.ridchive.myowntracker.ui.tasks.components.TaskRowItem
import com.ridchive.myowntracker.ui.tasks.components.TasksDrawerContent
import com.ridchive.myowntracker.ui.theme.TrackerTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GROUP_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale("id", "ID"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showOverflowMenu by remember { mutableStateOf(false) }

    val isTrashView = state.destination == TaskFilterDestination.Smart(SmartListType.TRASH)
    val isCompletedView = state.destination == TaskFilterDestination.Smart(SmartListType.COMPLETED)
    val activeCustomListId = (state.destination as? TaskFilterDestination.CustomList)?.listId

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            TasksDrawerContent(
                state = state,
                onSelectDestination = { dest ->
                    viewModel.selectDestination(dest)
                    scope.launch { drawerState.close() }
                },
                onToggleFolderExpanded = viewModel::toggleFolderExpanded,
                onOpenOrgDialog = { type ->
                    scope.launch { drawerState.close() }
                    viewModel.openOrgDialog(type)
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(state.title) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Buka menu Tasks")
                        }
                    },
                    actions = {
                        if (isTrashView && state.tasks.isNotEmpty()) {
                            TextButton(onClick = viewModel::emptyTrash) {
                                Text("Kosongkan", color = MaterialTheme.colorScheme.error)
                            }
                        } else if (!isTrashView) {
                            Box {
                                IconButton(onClick = { showOverflowMenu = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi")
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    TaskSortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                val prefix = if (state.sortOption == option) "✓ " else "   "
                                                Text("Urutkan: $prefix${option.label}")
                                            },
                                            onClick = {
                                                viewModel.selectSort(option)
                                                showOverflowMenu = false
                                            }
                                        )
                                    }
                                    HorizontalDivider()
                                    if (!isCompletedView) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (state.showCompleted) "Sembunyikan Selesai" else "Tampilkan Selesai"
                                                )
                                            },
                                            onClick = {
                                                viewModel.toggleShowCompleted()
                                                showOverflowMenu = false
                                            }
                                        )
                                    }
                                    if (activeCustomListId != null) {
                                        DropdownMenuItem(
                                            text = { Text("+ Tambah Section") },
                                            onClick = {
                                                showOverflowMenu = false
                                                viewModel.openOrgDialog(OrgDialogType.CREATE_SECTION)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            floatingActionButton = {
                if (!isTrashView && !isCompletedView) {
                    FloatingActionButton(onClick = viewModel::openQuickAdd) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah Task")
                    }
                }
            }
        ) { innerPadding ->
            if (state.tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isTrashView) "Trash kosong." else "Belum ada task di ${state.title}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val showReorder = state.sortOption == TaskSortOption.MANUAL && !isTrashView && !isCompletedView

                fun handleTrashWithUndo(taskId: String, title: String) {
                    viewModel.moveTaskToTrash(taskId)
                    scope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "\"$title\" dipindah ke Trash",
                            actionLabel = "Urungkan",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreTaskFromTrash(taskId)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    when (state.destination) {
                        TaskFilterDestination.Smart(SmartListType.TODAY) -> {
                            val overdue = state.tasks.filter {
                                !it.task.isCompleted && it.task.dueDate != null && it.task.dueDate.isBefore(state.today)
                            }
                            val todayItems = state.tasks.filterNot { it in overdue }

                            if (overdue.isNotEmpty()) {
                                item(key = "hdr-overdue") {
                                    SectionHeaderRow(
                                        title = "Overdue (${overdue.size})",
                                        color = TrackerTheme.colors.overdueRed
                                    )
                                }
                                items(overdue, key = { it.task.id }) { item ->
                                    RenderTaskRow(item, state.today, false, showReorder, viewModel, ::handleTrashWithUndo)
                                }
                            }
                            if (todayItems.isNotEmpty()) {
                                item(key = "hdr-today") {
                                    SectionHeaderRow(title = "Hari Ini (${todayItems.size})")
                                }
                                items(todayItems, key = { it.task.id }) { item ->
                                    RenderTaskRow(item, state.today, false, showReorder, viewModel, ::handleTrashWithUndo)
                                }
                            }
                        }

                        TaskFilterDestination.Smart(SmartListType.NEXT_7_DAYS) -> {
                            val grouped = state.tasks.groupBy { it.task.dueDate }
                                .toSortedMap(compareBy { it ?: LocalDate.MAX })
                            grouped.forEach { (date, groupItems) ->
                                val label = when {
                                    date == null -> "Tanpa Tanggal"
                                    date.isBefore(state.today) -> "Overdue • ${date.format(GROUP_DATE_FMT)}"
                                    date == state.today -> "Hari Ini • ${date.format(GROUP_DATE_FMT)}"
                                    date == state.today.plusDays(1) -> "Besok • ${date.format(GROUP_DATE_FMT)}"
                                    else -> date.format(GROUP_DATE_FMT)
                                }
                                item(key = "hdr-${date ?: "none"}") {
                                    SectionHeaderRow(
                                        title = label,
                                        color = if (date != null && date.isBefore(state.today)) {
                                            TrackerTheme.colors.overdueRed
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                items(groupItems, key = { it.task.id }) { item ->
                                    RenderTaskRow(item, state.today, false, showReorder, viewModel, ::handleTrashWithUndo)
                                }
                            }
                        }

                        is TaskFilterDestination.CustomList -> {
                            if (state.sections.isNotEmpty()) {
                                val unsectioned = state.tasks.filter { it.task.sectionId == null }
                                if (unsectioned.isNotEmpty()) {
                                    items(unsectioned, key = { it.task.id }) { item ->
                                        RenderTaskRow(item, state.today, false, showReorder, viewModel, ::handleTrashWithUndo)
                                    }
                                }
                                state.sections.forEach { section ->
                                    val secTasks = state.tasks.filter { it.task.sectionId == section.id }
                                    item(key = "sec-${section.id}") {
                                        SectionHeaderRow(title = "${section.name} (${secTasks.size})")
                                    }
                                    items(secTasks, key = { it.task.id }) { item ->
                                        RenderTaskRow(item, state.today, false, showReorder, viewModel, ::handleTrashWithUndo)
                                    }
                                }
                            } else {
                                items(state.tasks, key = { it.task.id }) { item ->
                                    RenderTaskRow(item, state.today, false, showReorder, viewModel, ::handleTrashWithUndo)
                                }
                            }
                        }

                        else -> {
                            items(state.tasks, key = { it.task.id }) { item ->
                                RenderTaskRow(item, state.today, isTrashView, showReorder, viewModel, ::handleTrashWithUndo)
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showQuickAdd) {
        TaskQuickAddSheet(
            today = state.today,
            currentDestination = state.destination,
            availableLists = state.allLists,
            availableTags = state.tags,
            onDismiss = viewModel::dismissQuickAdd,
            onSave = viewModel::saveTask
        )
    }

    val selectedDetail = state.selectedTaskId?.let { id ->
        state.tasks.firstOrNull { it.task.id == id }
    }
    if (selectedDetail != null) {
        TaskDetailSheet(
            item = selectedDetail,
            availableLists = state.allLists,
            availableSections = state.sections,
            availableTags = state.tags,
            onDismiss = viewModel::dismissTaskDetail,
            onSave = viewModel::saveTask,
            onDeleteToTrash = viewModel::moveTaskToTrash,
            onAddSubtask = viewModel::addSubtask,
            onToggleSubtask = viewModel::toggleSubtask,
            onDeleteSubtask = viewModel::deleteSubtask
        )
    }

    state.activeOrgDialog?.let { dialogType ->
        TaskOrgDialog(
            dialogType = dialogType,
            folders = state.foldersWithLists.map { it.folder },
            activeListIdForSection = activeCustomListId,
            onDismiss = viewModel::dismissOrgDialog,
            onCreateFolder = viewModel::createFolder,
            onCreateList = viewModel::createList,
            onCreateSection = viewModel::createSection,
            onCreateTag = viewModel::createTag
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun RenderTaskRow(
    item: TaskWithDetails,
    today: LocalDate,
    isTrashView: Boolean,
    showReorder: Boolean,
    viewModel: TasksViewModel,
    onTrashWithUndo: (String, String) -> Unit
) {
    TaskRowItem(
        item = item,
        today = today,
        isTrashView = isTrashView,
        showReorderControls = showReorder,
        onToggleComplete = {
            viewModel.toggleTaskCompletion(item.task.id, !item.task.isCompleted)
        },
        onClick = { viewModel.openTaskDetail(item.task.id) },
        onSwipeRescheduleTomorrow = {
            viewModel.rescheduleTask(
                task = item.task,
                newDueDate = today.plusDays(1),
                tagIds = item.tags.map { it.id }
            )
        },
        onSwipeTrash = { onTrashWithUndo(item.task.id, item.task.title) },
        onMoveUp = { viewModel.moveTaskOrder(item.task.id, moveUp = true) },
        onMoveDown = { viewModel.moveTaskOrder(item.task.id, moveUp = false) },
        onRestore = { viewModel.restoreTaskFromTrash(item.task.id) },
        onDeleteForever = { viewModel.permanentlyDeleteTask(item.task.id) }
    )
}
