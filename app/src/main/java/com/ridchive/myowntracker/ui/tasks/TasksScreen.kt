package com.ridchive.myowntracker.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateMapOf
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
import com.ridchive.myowntracker.ui.space.SpaceUiState
import com.ridchive.myowntracker.ui.space.SpaceViewModel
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

private val GROUP_DATE_FMT = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    spaceState: SpaceUiState = SpaceUiState(),
    spaceViewModel: SpaceViewModel? = null,
    viewModel: TasksViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showOverflowMenu by remember { mutableStateOf(false) }
    val collapsedSections = remember { mutableStateMapOf<String, Boolean>() }

    val isTrashView = state.destination == TaskFilterDestination.Smart(SmartListType.TRASH)
    val isCompletedView = state.destination == TaskFilterDestination.Smart(SmartListType.COMPLETED)
    val activeCustomListId = (state.destination as? TaskFilterDestination.CustomList)?.listId

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            TasksDrawerContent(
                spaceState = spaceState,
                state = state,
                onSelectSpace = { id ->
                    spaceViewModel?.selectSpace(id)
                    viewModel.selectDestination(TaskFilterDestination.Smart(SmartListType.TODAY))
                    scope.launch { drawerState.close() }
                },
                onOpenCreateSpace = {
                    scope.launch { drawerState.close() }
                    spaceViewModel?.openCreateDialog()
                },
                onEditSpace = { sp ->
                    scope.launch { drawerState.close() }
                    spaceViewModel?.openEditDialog(sp)
                },
                onArchiveSpace = { id -> spaceViewModel?.archiveSpace(id, true) },
                onTrashSpace = { id -> spaceViewModel?.moveSpaceToTrash(id) },
                onOpenArchivedSpaces = {
                    scope.launch { drawerState.close() }
                    spaceViewModel?.openArchiveDialog()
                },
                onOpenTrashSpaces = {
                    scope.launch { drawerState.close() }
                    spaceViewModel?.openTrashDialog()
                },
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
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = spaceState.activeSpace?.name ?: "Space",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Buka menu Tasks & Spaces")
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
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                if (!isTrashView && !isCompletedView) {
                    FloatingActionButton(
                        onClick = viewModel::openQuickAdd,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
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
                        text = if (isTrashView) "Trash kosong." else "Belum ada item di ${state.title}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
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

                val pinnedItems = if (!isTrashView && !isCompletedView) {
                    state.tasks.filter { it.task.isPinned }
                } else emptyList()
                val regularItems = if (pinnedItems.isNotEmpty()) {
                    state.tasks.filterNot { it.task.isPinned }
                } else state.tasks

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pinnedItems.isNotEmpty()) {
                        item(key = "card-pinned") {
                            TaskSectionCard(
                                title = "Pinned",
                                count = pinnedItems.size,
                                isPinnedHeader = true,
                                collapsed = collapsedSections["pinned"] == true,
                                onToggleCollapse = { collapsedSections["pinned"] = !(collapsedSections["pinned"] == true) },
                                items = pinnedItems,
                                today = state.today,
                                isTrashView = false,
                                viewModel = viewModel,
                                onTrashWithUndo = ::handleTrashWithUndo
                            )
                        }
                    }

                    when (state.destination) {
                        TaskFilterDestination.Smart(SmartListType.TODAY) -> {
                            val overdue = regularItems.filter {
                                !it.task.isCompleted && it.task.dueDate != null && it.task.dueDate.isBefore(state.today)
                            }
                            val todayItems = regularItems.filterNot { it in overdue }

                            if (overdue.isNotEmpty()) {
                                item(key = "card-overdue") {
                                    TaskSectionCard(
                                        title = "Overdue",
                                        count = overdue.size,
                                        titleColor = TrackerTheme.colors.overdueRed,
                                        collapsed = collapsedSections["overdue"] == true,
                                        onToggleCollapse = { collapsedSections["overdue"] = !(collapsedSections["overdue"] == true) },
                                        items = overdue,
                                        today = state.today,
                                        isTrashView = false,
                                        viewModel = viewModel,
                                        onTrashWithUndo = ::handleTrashWithUndo
                                    )
                                }
                            }
                            if (todayItems.isNotEmpty()) {
                                item(key = "card-today") {
                                    TaskSectionCard(
                                        title = "Today",
                                        count = todayItems.size,
                                        collapsed = collapsedSections["today"] == true,
                                        onToggleCollapse = { collapsedSections["today"] = !(collapsedSections["today"] == true) },
                                        items = todayItems,
                                        today = state.today,
                                        isTrashView = false,
                                        viewModel = viewModel,
                                        onTrashWithUndo = ::handleTrashWithUndo
                                    )
                                }
                            }
                        }

                        TaskFilterDestination.Smart(SmartListType.NEXT_7_DAYS) -> {
                            val grouped = regularItems.groupBy { it.task.dueDate }
                                .toSortedMap(compareBy { it ?: LocalDate.MAX })
                            grouped.forEach { (date, groupItems) ->
                                val key = "day-${date ?: "none"}"
                                val label = when {
                                    date == null -> "No Date"
                                    date.isBefore(state.today) -> "Overdue • ${date.format(GROUP_DATE_FMT)}"
                                    date == state.today -> "Today • ${date.format(GROUP_DATE_FMT)}"
                                    date == state.today.plusDays(1) -> "Tomorrow • ${date.format(GROUP_DATE_FMT)}"
                                    else -> date.format(GROUP_DATE_FMT)
                                }
                                item(key = key) {
                                    TaskSectionCard(
                                        title = label,
                                        count = groupItems.size,
                                        titleColor = if (date != null && date.isBefore(state.today)) {
                                            TrackerTheme.colors.overdueRed
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        collapsed = collapsedSections[key] == true,
                                        onToggleCollapse = { collapsedSections[key] = !(collapsedSections[key] == true) },
                                        items = groupItems,
                                        today = state.today,
                                        isTrashView = false,
                                        viewModel = viewModel,
                                        onTrashWithUndo = ::handleTrashWithUndo
                                    )
                                }
                            }
                        }

                        is TaskFilterDestination.CustomList -> {
                            val unsectioned = regularItems.filter { it.task.sectionId == null }
                            if (unsectioned.isNotEmpty()) {
                                item(key = "card-unsectioned") {
                                    TaskSectionCard(
                                        title = "General",
                                        count = unsectioned.size,
                                        collapsed = collapsedSections["unsec"] == true,
                                        onToggleCollapse = { collapsedSections["unsec"] = !(collapsedSections["unsec"] == true) },
                                        items = unsectioned,
                                        today = state.today,
                                        isTrashView = false,
                                        viewModel = viewModel,
                                        onTrashWithUndo = ::handleTrashWithUndo
                                    )
                                }
                            }
                            state.sections.forEach { section ->
                                val secTasks = regularItems.filter { it.task.sectionId == section.id }
                                val secKey = "sec-${section.id}"
                                item(key = secKey) {
                                    TaskSectionCard(
                                        title = section.name,
                                        count = secTasks.size,
                                        collapsed = collapsedSections[secKey] == true,
                                        onToggleCollapse = { collapsedSections[secKey] = !(collapsedSections[secKey] == true) },
                                        items = secTasks,
                                        today = state.today,
                                        isTrashView = false,
                                        viewModel = viewModel,
                                        onTrashWithUndo = ::handleTrashWithUndo
                                    )
                                }
                            }
                        }

                        else -> {
                            if (regularItems.isNotEmpty()) {
                                item(key = "card-flat") {
                                    TaskSectionCard(
                                        title = state.title,
                                        count = regularItems.size,
                                        collapsed = false,
                                        onToggleCollapse = {},
                                        items = regularItems,
                                        today = state.today,
                                        isTrashView = isTrashView,
                                        viewModel = viewModel,
                                        onTrashWithUndo = ::handleTrashWithUndo
                                    )
                                }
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
            onTogglePin = viewModel::toggleTaskPin,
            onConvertNoteMode = viewModel::convertTaskNoteMode,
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
private fun TaskSectionCard(
    title: String,
    count: Int,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    items: List<TaskWithDetails>,
    today: LocalDate,
    isTrashView: Boolean,
    viewModel: TasksViewModel,
    onTrashWithUndo: (String, String) -> Unit,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    isPinnedHeader: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCollapse)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isPinnedHeader) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (collapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (!collapsed && items.isNotEmpty()) {
                items.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                    TaskRowItem(
                        item = item,
                        today = today,
                        isTrashView = isTrashView,
                        onToggleComplete = {
                            viewModel.toggleTaskCompletion(item.task.id, !item.task.isCompleted)
                        },
                        onToggleSubtask = viewModel::toggleSubtask,
                        onClick = { viewModel.openTaskDetail(item.task.id) },
                        onSwipeRescheduleTomorrow = {
                            viewModel.rescheduleTask(
                                task = item.task,
                                newDueDate = today.plusDays(1),
                                tagIds = item.tags.map { it.id }
                            )
                        },
                        onSwipeTrash = { onTrashWithUndo(item.task.id, item.task.title) },
                        onRestore = { viewModel.restoreTaskFromTrash(item.task.id) },
                        onDeleteForever = { viewModel.permanentlyDeleteTask(item.task.id) }
                    )
                }
            }
        }
    }
}
