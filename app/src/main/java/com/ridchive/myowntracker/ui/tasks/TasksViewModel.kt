package com.ridchive.myowntracker.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ridchive.myowntracker.domain.model.FolderWithLists
import com.ridchive.myowntracker.domain.model.SmartListType
import com.ridchive.myowntracker.domain.model.Subtask
import com.ridchive.myowntracker.domain.model.Tag
import com.ridchive.myowntracker.domain.model.Task
import com.ridchive.myowntracker.domain.model.TaskFolder
import com.ridchive.myowntracker.domain.model.TaskList
import com.ridchive.myowntracker.domain.model.TaskSection
import com.ridchive.myowntracker.domain.model.TaskWithDetails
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

    private val destinationTasksFlow = controls.flatMapLatest { ctrl ->
        when (val dest = ctrl.destination) {
            is TaskFilterDestination.Smart -> taskRepository.observeTasksBySmartList(dest.type, today)
            is TaskFilterDestination.CustomList -> taskRepository.observeTasksByList(dest.listId)
            is TaskFilterDestination.TagFilter -> taskRepository.observeTasksByTag(dest.tagId)
        }
    }

    private val sectionsFlow = controls.flatMapLatest { ctrl ->
        when (val dest = ctrl.destination) {
            is TaskFilterDestination.CustomList -> taskRepository.observeSections(dest.listId)
            else -> flowOf(emptyList())
        }
    }

    private val smartCountsFlow = combine(
        taskRepository.observeTasksBySmartList(SmartListType.TODAY, today),
        taskRepository.observeTasksBySmartList(SmartListType.NEXT_7_DAYS, today),
        taskRepository.observeTasksBySmartList(SmartListType.INBOX, today),
        taskRepository.observeTasksBySmartList(SmartListType.ALL, today),
        taskRepository.observeTasksBySmartList(SmartListType.TRASH, today)
    ) { todayList, next7, inbox, all, trash ->
        mapOf(
            SmartListType.TODAY to todayList.count { !it.task.isCompleted },
            SmartListType.NEXT_7_DAYS to next7.count { !it.task.isCompleted },
            SmartListType.INBOX to inbox.count { !it.task.isCompleted },
            SmartListType.ALL to all.count { !it.task.isCompleted },
            SmartListType.TRASH to trash.size
        )
    }

    private val orgDataFlow = combine(
        taskRepository.observeFoldersWithLists(),
        taskRepository.observeUngroupedLists(),
        taskRepository.observeTags(),
        smartCountsFlow
    ) { folders, ungrouped, tags, counts ->
        OrgSnapshot(folders, ungrouped, tags, counts)
    }

    private data class OrgSnapshot(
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
            ctrl.destination == TaskFilterDestination.Smart(SmartListType.TRASH)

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
                SmartListType.ALL -> "All Tasks"
                SmartListType.COMPLETED -> "Completed"
                SmartListType.TRASH -> "Trash"
            }
            is TaskFilterDestination.CustomList ->
                allLists.firstOrNull { it.id == dest.listId }?.name ?: "List"
            is TaskFilterDestination.TagFilter ->
                org.tags.firstOrNull { it.id == dest.tagId }?.let { "#${it.name}" } ?: "Tag"
        }

        TasksUiState(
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

    fun saveTask(task: Task, tagIds: List<String>) {
        viewModelScope.launch {
            taskRepository.upsertTask(task, tagIds)
            controls.update { it.copy(showQuickAdd = false) }
        }
    }

    fun toggleTaskCompletion(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompletion(taskId, completed)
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
        viewModelScope.launch {
            taskRepository.restoreTaskFromTrash(taskId)
        }
    }

    fun permanentlyDeleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.permanentlyDeleteTask(taskId)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            taskRepository.emptyTrash()
        }
    }

    fun moveTaskOrder(taskId: String, moveUp: Boolean) {
        val currentList = uiState.value.tasks.filter { !it.task.isCompleted }.map { it.task.id }.toMutableList()
        val idx = currentList.indexOf(taskId)
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in currentList.indices) return
        val moved = currentList.removeAt(idx)
        currentList.add(targetIdx, moved)
        viewModelScope.launch {
            taskRepository.reorderTasks(currentList)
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
                    title = trimmed
                )
            )
        }
    }

    fun toggleSubtask(subtaskId: String, completed: Boolean) {
        viewModelScope.launch {
            taskRepository.toggleSubtask(subtaskId, completed)
        }
    }

    fun deleteSubtask(subtaskId: String) {
        viewModelScope.launch {
            taskRepository.deleteSubtask(subtaskId)
        }
    }

    fun toggleFolderExpanded(folderId: String, expanded: Boolean) {
        viewModelScope.launch {
            taskRepository.toggleFolderExpanded(folderId, expanded)
        }
    }

    fun createFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            taskRepository.upsertFolder(TaskFolder(name = trimmed))
            controls.update { it.copy(activeOrgDialog = null) }
        }
    }

    fun createList(name: String, folderId: String?, colorHex: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            taskRepository.upsertList(
                TaskList(
                    folderId = folderId,
                    name = trimmed,
                    colorHex = colorHex
                )
            )
            controls.update { it.copy(activeOrgDialog = null) }
        }
    }

    fun createSection(listId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            taskRepository.upsertSection(TaskSection(listId = listId, name = trimmed))
            controls.update { it.copy(activeOrgDialog = null) }
        }
    }

    fun createTag(name: String, colorHex: String) {
        val trimmed = name.trim().removePrefix("#")
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            taskRepository.upsertTag(Tag(name = trimmed, colorHex = colorHex))
            controls.update { it.copy(activeOrgDialog = null) }
        }
    }
}
