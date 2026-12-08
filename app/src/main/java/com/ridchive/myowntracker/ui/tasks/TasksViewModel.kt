package com.ridchive.myowntracker.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ridchive.myowntracker.domain.model.DEFAULT_SPACE_ID
import com.ridchive.myowntracker.domain.model.FolderWithLists
import com.ridchive.myowntracker.domain.model.SmartListType
import com.ridchive.myowntracker.domain.model.Subtask
import com.ridchive.myowntracker.domain.model.Tag
import com.ridchive.myowntracker.domain.model.Task
import com.ridchive.myowntracker.domain.model.TaskFolder
import com.ridchive.myowntracker.domain.model.TaskList
import com.ridchive.myowntracker.domain.model.TaskSection
import com.ridchive.myowntracker.domain.model.TaskWithDetails
import com.ridchive.myowntracker.domain.repository.SpaceRepository
import com.ridchive.myowntracker.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

sealed interface TaskFilterDestination {
    data class Smart(val type: SmartListType) : TaskFilterDestination
    data class CustomList(val listId: String) : TaskFilterDestination
    data class TagFilter(val tagId: String) : TaskFilterDestination
}

enum class TaskSortOption(val label: String) {
    MANUAL("Manual"),
    DUE_DATE("Tanggal Jatuh Tempo"),
    PRIORITY("Prioritas"),
    TITLE("Judul (A–Z)")
}

enum class OrgDialogType {
    CREATE_FOLDER,
    CREATE_LIST,
    CREATE_SECTION,
    CREATE_TAG
}

data class TasksUiState(
    val activeSpaceId: String = DEFAULT_SPACE_ID,
    val today: LocalDate = LocalDate.now(),
    val destination: TaskFilterDestination = TaskFilterDestination.Smart(SmartListType.TODAY),
    val title: String = "Today",
    val tasks: List<TaskWithDetails> = emptyList(),
    val sections: List<TaskSection> = emptyList(),
    val foldersWithLists: List<FolderWithLists> = emptyList(),
    val ungroupedLists: List<TaskList> = emptyList(),
    val allLists: List<TaskList> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val smartListCounts: Map<SmartListType, Int> = emptyMap(),
    val sortOption: TaskSortOption = TaskSortOption.MANUAL,
    val showCompleted: Boolean = false,
    val showQuickAdd: Boolean = false,
    val selectedTaskId: String? = null,
    val activeOrgDialog: OrgDialogType? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val spaceRepository: SpaceRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private data class ControlState(
        val destination: TaskFilterDestination = TaskFilterDestination.Smart(SmartListType.TODAY),
        val sortOption: TaskSortOption = TaskSortOption.MANUAL,
        val showCompleted: Boolean = false,
        val showQuickAdd: Boolean = false,
        val selectedTaskId: String? = null,
        val activeOrgDialog: OrgDialogType? = null
    )

    private val controls = MutableStateFlow(ControlState())
    private val today: LocalDate = LocalDate.now()
    private val activeSpaceIdFlow = spaceRepository.observeActiveSpaceId()

    private val destinationTasksFlow = combine(activeSpaceIdFlow, controls) { spaceId, ctrl ->
        spaceId to ctrl.destination
    }.flatMapLatest { (spaceId, dest) ->
        when (dest) {
            is TaskFilterDestination.Smart -> taskRepository.observeTasksBySmartList(dest.type, today, spaceId)
            is TaskFilterDestination.CustomList -> taskRepository.observeTasksByList(dest.listId, spaceId)
            is TaskFilterDestination.TagFilter -> taskRepository.observeTasksByTag(dest.tagId, spaceId)
        }
    }

    private val sectionsFlow = controls.flatMapLatest { ctrl ->
        when (val dest = ctrl.destination) {
            is TaskFilterDestination.CustomList -> taskRepository.observeSections(dest.listId)
            else -> flowOf(emptyList())
        }
    }

    private val smartCountsFlow = activeSpaceIdFlow.flatMapLatest { spaceId ->
        combine(
            taskRepository.observeTasksBySmartList(SmartListType.TODAY, today, spaceId),
            taskRepository.observeTasksBySmartList(SmartListType.NEXT_7_DAYS, today, spaceId),
            taskRepository.observeTasksBySmartList(SmartListType.INBOX, today, spaceId),
            taskRepository.observeTasksBySmartList(SmartListType.NOTES, today, spaceId),
            combine(
                taskRepository.observeTasksBySmartList(SmartListType.ALL, today, spaceId),
                taskRepository.observeTasksBySmartList(SmartListType.TRASH, today, spaceId)
            ) { all, trash -> all to trash }
        ) { todayList, next7, inbox, notes, (all, trash) ->
            mapOf(
                SmartListType.TODAY to todayList.count { !it.task.isCompleted },
                SmartListType.NEXT_7_DAYS to next7.count { !it.task.isCompleted },
                SmartListType.INBOX to inbox.count { !it.task.isCompleted },
                SmartListType.NOTES to notes.size,
                SmartListType.ALL to all.count { !it.task.isCompleted },
                SmartListType.TRASH to trash.size
            )
        }
    }

    private val orgDataFlow = activeSpaceIdFlow.flatMapLatest { spaceId ->
        combine(
            taskRepository.observeFoldersWithLists(spaceId),
            taskRepository.observeUngroupedLists(spaceId),
            taskRepository.observeTags(spaceId),
            smartCountsFlow
        ) { folders, ungrouped, tags, counts ->
            OrgSnapshot(spaceId, folders, ungrouped, tags, counts)
        }
    }

    private data class OrgSnapshot(
        val spaceId: String,
        val folders: List<FolderWithLists>,
        val ungrouped: List<TaskList>,
        val tags: List<Tag>,
        val counts: Map<SmartListType, Int>
    )

    val uiState: StateFlow<TasksUiState> = combine(
        controls,
        destinationTasksFlow,
        sectionsFlow,
        orgDataFlow
    ) { ctrl, rawTasks, sections, org ->
        val allLists = org.folders.flatMap { it.lists } + org.ungrouped
        val isCompletedOrTrashView = ctrl.destination == TaskFilterDestination.Smart(SmartListType.COMPLETED) ||
            ctrl.destination == TaskFilterDestination.Smart(SmartListType.TRASH) ||
            ctrl.destination == TaskFilterDestination.Smart(SmartListType.NOTES)

        val visibleTasks = if (isCompletedOrTrashView || ctrl.showCompleted) {
            rawTasks
        } else {
            rawTasks.filter { !it.task.isCompleted }
        }

        val sortedTasks = when (ctrl.sortOption) {
            TaskSortOption.MANUAL -> visibleTasks.sortedWith(
                compareBy<TaskWithDetails> { it.task.isCompleted }.thenBy { it.task.sortOrder }
            )
            TaskSortOption.DUE_DATE -> visibleTasks.sortedWith(
                compareBy<TaskWithDetails> { it.task.isCompleted }
                    .thenBy { it.task.dueDate ?: LocalDate.MAX }
                    .thenByDescending { it.task.priority.rank }
            )
            TaskSortOption.PRIORITY -> visibleTasks.sortedWith(
                compareBy<TaskWithDetails> { it.task.isCompleted }
                    .thenByDescending { it.task.priority.rank }
                    .thenBy { it.task.dueDate ?: LocalDate.MAX }
            )
            TaskSortOption.TITLE -> visibleTasks.sortedWith(
                compareBy<TaskWithDetails> { it.task.isCompleted }
                    .thenBy { it.task.title.lowercase() }
            )
        }

        val title = when (val dest = ctrl.destination) {
            is TaskFilterDestination.Smart -> when (dest.type) {
                SmartListType.TODAY -> "Today"
                SmartListType.NEXT_7_DAYS -> "Next 7 Days"
                SmartListType.INBOX -> "Inbox"
                SmartListType.NOTES -> "Notes"
                SmartListType.ALL -> "All"
                SmartListType.COMPLETED -> "Completed"
                SmartListType.TRASH -> "Trash"
            }
            is TaskFilterDestination.CustomList ->
                allLists.firstOrNull { it.id == dest.listId }?.name ?: "List"
            is TaskFilterDestination.TagFilter ->
                org.tags.firstOrNull { it.id == dest.tagId }?.let { "#${it.name}" } ?: "Tag"
        }

        TasksUiState(
            activeSpaceId = org.spaceId,
            today = today,
            destination = ctrl.destination,
            title = title,
            tasks = sortedTasks,
            sections = sections,
            foldersWithLists = org.folders,
            ungroupedLists = org.ungrouped,
            allLists = allLists,
            tags = org.tags,
            smartListCounts = org.counts,
            sortOption = ctrl.sortOption,
            showCompleted = ctrl.showCompleted,
            showQuickAdd = ctrl.showQuickAdd,
            selectedTaskId = ctrl.selectedTaskId,
            activeOrgDialog = ctrl.activeOrgDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(today = today)
    )

    fun selectDestination(destination: TaskFilterDestination) {
        controls.update { it.copy(destination = destination) }
    }

    fun selectSort(option: TaskSortOption) {
        controls.update { it.copy(sortOption = option) }
    }

    fun toggleShowCompleted() {
        controls.update { it.copy(showCompleted = !it.showCompleted) }
    }

    fun openQuickAdd() {
        controls.update { it.copy(showQuickAdd = true) }
    }

    fun dismissQuickAdd() {
        controls.update { it.copy(showQuickAdd = false) }
    }

    fun openTaskDetail(taskId: String) {
        controls.update { it.copy(selectedTaskId = taskId) }
    }

    fun dismissTaskDetail() {
        controls.update { it.copy(selectedTaskId = null) }
    }

    fun openOrgDialog(type: OrgDialogType) {
        controls.update { it.copy(activeOrgDialog = type) }
    }

    fun dismissOrgDialog() {
        controls.update { it.copy(activeOrgDialog = null) }
    }

    fun toggleTaskCompletion(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompletion(taskId, completed)
        }
    }

    fun convertTaskNoteMode(taskId: String, isNote: Boolean) {
        viewModelScope.launch {
            taskRepository.convertTaskNoteMode(taskId, isNote)
        }
    }

    fun toggleTaskPin(taskId: String, pinned: Boolean) {
        viewModelScope.launch {
            taskRepository.toggleTaskPin(taskId, pinned)
        }
    }

    fun saveTask(task: Task, tagIds: List<String>) {
        val scoped = task.copy(spaceId = uiState.value.activeSpaceId)
        viewModelScope.launch {
            taskRepository.upsertTask(scoped, tagIds)
            controls.update { it.copy(showQuickAdd = false) }
        }
    }

    fun rescheduleTask(task: Task, newDueDate: LocalDate?, tagIds: List<String>) {
        viewModelScope.launch {
            taskRepository.upsertTask(task.copy(dueDate = newDueDate), tagIds)
        }
    }

    fun moveTaskToTrash(taskId: String) {
        viewModelScope.launch {
            taskRepository.moveTaskToTrash(taskId)
            controls.update {
                if (it.selectedTaskId == taskId) it.copy(selectedTaskId = null) else it
            }
        }
    }

    fun restoreTaskFromTrash(taskId: String) {
        viewModelScope.launch { taskRepository.restoreTaskFromTrash(taskId) }
    }

    fun permanentlyDeleteTask(taskId: String) {
        viewModelScope.launch { taskRepository.permanentlyDeleteTask(taskId) }
    }

    fun emptyTrash() {
        val spaceId = uiState.value.activeSpaceId
        viewModelScope.launch { taskRepository.emptyTrash(spaceId) }
    }

    fun moveTaskOrder(taskId: String, moveUp: Boolean) {
        val current = uiState.value.tasks.map { it.task.id }.toMutableList()
        val idx = current.indexOf(taskId)
        if (idx == -1) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in current.indices) return
        val tmp = current[idx]
        current[idx] = current[swapIdx]
        current[swapIdx] = tmp
        viewModelScope.launch {
            taskRepository.reorderTasks(current)
        }
    }

    fun addSubtask(taskId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            taskRepository.upsertSubtask(
                Subtask(
                    id = UUID.randomUUID().toString(),
                    taskId = taskId,
                    title = trimmed,
                    isCompleted = false
                )
            )
        }
    }

    fun toggleSubtask(subtaskId: String, completed: Boolean) {
        viewModelScope.launch { taskRepository.toggleSubtask(subtaskId, completed) }
    }

    fun deleteSubtask(subtaskId: String) {
        viewModelScope.launch { taskRepository.deleteSubtask(subtaskId) }
    }

    fun toggleFolderExpanded(folderId: String, expanded: Boolean) {
        viewModelScope.launch { taskRepository.toggleFolderExpanded(folderId, expanded) }
    }

    fun createFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val spaceId = uiState.value.activeSpaceId
        viewModelScope.launch {
            taskRepository.upsertFolder(TaskFolder(spaceId = spaceId, name = trimmed))
            dismissOrgDialog()
        }
    }

    fun createList(name: String, folderId: String?, colorHex: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val spaceId = uiState.value.activeSpaceId
        viewModelScope.launch {
            val newList = TaskList(
                spaceId = spaceId,
                name = trimmed,
                folderId = folderId,
                colorHex = colorHex
            )
            taskRepository.upsertList(newList)
            dismissOrgDialog()
        }
    }

    fun createSection(listId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            taskRepository.upsertSection(TaskSection(listId = listId, name = trimmed))
            dismissOrgDialog()
        }
    }

    fun createTag(name: String, colorHex: String) {
        val trimmed = name.trim().removePrefix("#")
        if (trimmed.isEmpty()) return
        val spaceId = uiState.value.activeSpaceId
        viewModelScope.launch {
            taskRepository.upsertTag(Tag(spaceId = spaceId, name = trimmed, colorHex = colorHex))
            dismissOrgDialog()
        }
    }
}
