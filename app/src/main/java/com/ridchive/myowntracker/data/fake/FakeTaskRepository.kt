package com.ridchive.myowntracker.data.fake

import com.ridchive.myowntracker.domain.calculator.RecurrenceEngine
import com.ridchive.myowntracker.domain.model.FolderWithLists
import com.ridchive.myowntracker.domain.model.RecurrenceFrequency
import com.ridchive.myowntracker.domain.model.RecurrenceRule
import com.ridchive.myowntracker.domain.model.SmartListType
import com.ridchive.myowntracker.domain.model.Subtask
import com.ridchive.myowntracker.domain.model.Tag
import com.ridchive.myowntracker.domain.model.Task
import com.ridchive.myowntracker.domain.model.TaskFolder
import com.ridchive.myowntracker.domain.model.TaskList
import com.ridchive.myowntracker.domain.model.TaskPriority
import com.ridchive.myowntracker.domain.model.TaskSection
import com.ridchive.myowntracker.domain.model.TaskWithDetails
import com.ridchive.myowntracker.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeTaskRepository @Inject constructor() : TaskRepository {

    private val foldersFlow = MutableStateFlow(seedFolders())
    private val listsFlow = MutableStateFlow(seedLists())
    private val sectionsFlow = MutableStateFlow(seedSections())
    private val tasksFlow = MutableStateFlow(seedTasks())
    private val subtasksFlow = MutableStateFlow(seedSubtasks())
    private val tagsFlow = MutableStateFlow(seedTags())
    private val taskTagsFlow = MutableStateFlow(seedTaskTags())

    private val allDetailsFlow: Flow<List<TaskWithDetails>> = combine(
        tasksFlow,
        listsFlow,
        sectionsFlow,
        subtasksFlow,
        combine(tagsFlow, taskTagsFlow) { tags, links -> tags to links }
    ) { tasks, lists, sections, subtasks, (tags, links) ->
        val listMap = lists.filter { it.deletedAt == null }.associateBy { it.id }
        val sectionMap = sections.filter { it.deletedAt == null }.associateBy { it.id }
        val tagMap = tags.filter { it.deletedAt == null }.associateBy { it.id }

        tasks.filter { it.deletedAt == null }.map { task ->
            val taskSubtasks = subtasks
                .filter { it.taskId == task.id && it.deletedAt == null }
                .sortedBy { it.sortOrder }
            val taskTagIds = links[task.id].orEmpty()
            val resolvedTags = taskTagIds.mapNotNull { tagMap[it] }
            TaskWithDetails(
                task = task,
                list = task.listId?.let { listMap[it] },
                section = task.sectionId?.let { sectionMap[it] },
                subtasks = taskSubtasks,
                tags = resolvedTags
            )
        }.sortedBy { it.task.sortOrder }
    }

    override fun observeTasksBySmartList(
        smartList: SmartListType,
        today: LocalDate
    ): Flow<List<TaskWithDetails>> {
        val next7End = today.plusDays(6)
        return allDetailsFlow.map { details ->
            when (smartList) {
                SmartListType.TODAY -> details.filter { item ->
                    val t = item.task
                    !t.isTrashed && t.dueDate != null && !t.dueDate.isAfter(today)
                }
                SmartListType.NEXT_7_DAYS -> details.filter { item ->
                    val t = item.task
                    !t.isTrashed && t.dueDate != null && !t.dueDate.isAfter(next7End)
                }
                SmartListType.INBOX -> details.filter { item ->
                    val t = item.task
                    !t.isTrashed && t.listId == null
                }
                SmartListType.ALL -> details.filter { item ->
                    !item.task.isTrashed
                }
                SmartListType.COMPLETED -> details.filter { item ->
                    !item.task.isTrashed && item.task.isCompleted
                }.sortedByDescending { it.task.completedAt ?: 0L }
                SmartListType.TRASH -> details.filter { item ->
                    item.task.isTrashed
                }.sortedByDescending { it.task.trashedAt ?: 0L }
            }
        }
    }

    override fun observeTasksByList(listId: String): Flow<List<TaskWithDetails>> {
        return allDetailsFlow.map { details ->
            details.filter { !it.task.isTrashed && it.task.listId == listId }
        }
    }

    override fun observeTasksByTag(tagId: String): Flow<List<TaskWithDetails>> {
        return allDetailsFlow.map { details ->
            details.filter { item ->
                !item.task.isTrashed && item.tags.any { it.id == tagId }
            }
        }
    }

    override fun observeFoldersWithLists(): Flow<List<FolderWithLists>> {
        return combine(foldersFlow, listsFlow) { folders, lists ->
            val activeLists = lists.filter { it.deletedAt == null }.sortedBy { it.sortOrder }
            folders.filter { it.deletedAt == null }
                .sortedBy { it.sortOrder }
                .map { folder ->
                    FolderWithLists(
                        folder = folder,
                        lists = activeLists.filter { it.folderId == folder.id }
                    )
                }
        }
    }

    override fun observeUngroupedLists(): Flow<List<TaskList>> {
        return listsFlow.map { lists ->
            lists.filter { it.deletedAt == null && it.folderId == null }
                .sortedBy { it.sortOrder }
        }
    }

    override fun observeSections(listId: String): Flow<List<TaskSection>> {
        return sectionsFlow.map { sections ->
            sections.filter { it.deletedAt == null && it.listId == listId }
                .sortedBy { it.sortOrder }
        }
    }

    override fun observeTags(): Flow<List<Tag>> {
        return tagsFlow.map { tags ->
            tags.filter { it.deletedAt == null }.sortedBy { it.name.lowercase() }
        }
    }

    override suspend fun getTaskWithDetails(taskId: String): TaskWithDetails? {
        val task = tasksFlow.value.firstOrNull { it.id == taskId && it.deletedAt == null }
            ?: return null
        val list = task.listId?.let { id -> listsFlow.value.firstOrNull { it.id == id } }
        val section = task.sectionId?.let { id -> sectionsFlow.value.firstOrNull { it.id == id } }
        val subtasks = subtasksFlow.value
            .filter { it.taskId == task.id && it.deletedAt == null }
            .sortedBy { it.sortOrder }
        val tagIds = taskTagsFlow.value[task.id].orEmpty()
        val tags = tagsFlow.value.filter { it.id in tagIds && it.deletedAt == null }
        return TaskWithDetails(task, list, section, subtasks, tags)
    }

    override suspend fun upsertTask(task: Task, tagIds: List<String>) {
        val now = System.currentTimeMillis()
        tasksFlow.update { current ->
            val exists = current.any { it.id == task.id }
            if (exists) {
                current.map { if (it.id == task.id) task.copy(updatedAt = now) else it }
            } else {
                current + task.copy(sortOrder = current.size, createdAt = now, updatedAt = now)
            }
        }
        taskTagsFlow.update { current ->
            current + (task.id to tagIds.distinct())
        }
    }

    override suspend fun toggleTaskCompletion(taskId: String, completed: Boolean) {
        val now = System.currentTimeMillis()
        var nextRecurringTask: Task? = null
        var recurringTagIds: List<String> = emptyList()

        tasksFlow.update { current ->
            val target = current.firstOrNull { it.id == taskId } ?: return@update current
            if (completed && !target.isCompleted && target.recurrenceRule != null) {
                val baseDate = target.dueDate ?: LocalDate.now()
                val nextDate = RecurrenceEngine.nextDueDate(baseDate, target.recurrenceRule)
                if (nextDate != null) {
                    nextRecurringTask = target.copy(
                        id = UUID.randomUUID().toString(),
                        dueDate = nextDate,
                        isCompleted = false,
                        completedAt = null,
                        createdAt = now,
                        updatedAt = now
                    )
                    recurringTagIds = taskTagsFlow.value[target.id].orEmpty()
                }
            }

            val updated = current.map {
                if (it.id == taskId) {
                    it.copy(
                        isCompleted = completed,
                        completedAt = if (completed) now else null,
                        updatedAt = now
                    )
                } else {
                    it
                }
            }
            if (nextRecurringTask != null) updated + nextRecurringTask!! else updated
        }

        nextRecurringTask?.let { nextTask ->
            if (recurringTagIds.isNotEmpty()) {
                taskTagsFlow.update { it + (nextTask.id to recurringTagIds) }
            }
        }
    }

    override suspend fun moveTaskToTrash(taskId: String) {
        val now = System.currentTimeMillis()
        tasksFlow.update { current ->
            current.map {
                if (it.id == taskId) it.copy(isTrashed = true, trashedAt = now, updatedAt = now) else it
            }
        }
    }

    override suspend fun restoreTaskFromTrash(taskId: String) {
        val now = System.currentTimeMillis()
        tasksFlow.update { current ->
            current.map {
                if (it.id == taskId) it.copy(isTrashed = false, trashedAt = null, updatedAt = now) else it
            }
        }
    }

    override suspend fun permanentlyDeleteTask(taskId: String) {
        val now = System.currentTimeMillis()
        tasksFlow.update { current ->
            current.map {
                if (it.id == taskId) it.copy(deletedAt = now, updatedAt = now) else it
            }
        }
    }

    override suspend fun emptyTrash() {
        val now = System.currentTimeMillis()
        tasksFlow.update { current ->
            current.map {
                if (it.isTrashed && it.deletedAt == null) it.copy(deletedAt = now, updatedAt = now) else it
            }
        }
    }

    override suspend fun reorderTasks(orderedIds: List<String>) {
        val indexMap = orderedIds.withIndex().associate { it.value to it.index }
        val now = System.currentTimeMillis()
        tasksFlow.update { current ->
            current.map { task ->
                val newOrder = indexMap[task.id]
                if (newOrder != null) task.copy(sortOrder = newOrder, updatedAt = now) else task
            }
        }
    }

    override suspend fun upsertSubtask(subtask: Subtask) {
        val now = System.currentTimeMillis()
        subtasksFlow.update { current ->
            val exists = current.any { it.id == subtask.id }
            if (exists) {
                current.map { if (it.id == subtask.id) subtask.copy(updatedAt = now) else it }
            } else {
                current + subtask.copy(createdAt = now, updatedAt = now)
            }
        }
    }

    override suspend fun toggleSubtask(subtaskId: String, completed: Boolean) {
        val now = System.currentTimeMillis()
        subtasksFlow.update { current ->
            current.map {
                if (it.id == subtaskId) it.copy(isCompleted = completed, updatedAt = now) else it
            }
        }
    }

    override suspend fun deleteSubtask(subtaskId: String) {
        val now = System.currentTimeMillis()
        subtasksFlow.update { current ->
            current.map {
                if (it.id == subtaskId) it.copy(deletedAt = now, updatedAt = now) else it
            }
        }
    }

    override suspend fun upsertFolder(folder: TaskFolder) {
        val now = System.currentTimeMillis()
        foldersFlow.update { current ->
            val exists = current.any { it.id == folder.id }
            if (exists) {
                current.map { if (it.id == folder.id) folder.copy(updatedAt = now) else it }
            } else {
                current + folder.copy(sortOrder = current.size, createdAt = now, updatedAt = now)
            }
        }
    }

    override suspend fun toggleFolderExpanded(folderId: String, expanded: Boolean) {
        val now = System.currentTimeMillis()
        foldersFlow.update { current ->
            current.map {
                if (it.id == folderId) it.copy(isExpanded = expanded, updatedAt = now) else it
            }
        }
    }

    override suspend fun deleteFolder(folderId: String) {
        val now = System.currentTimeMillis()
        foldersFlow.update { current ->
            current.map { if (it.id == folderId) it.copy(deletedAt = now, updatedAt = now) else it }
        }
        listsFlow.update { current ->
            current.map { if (it.folderId == folderId) it.copy(folderId = null, updatedAt = now) else it }
        }
    }

    override suspend fun upsertList(list: TaskList) {
        val now = System.currentTimeMillis()
        listsFlow.update { current ->
            val exists = current.any { it.id == list.id }
            if (exists) {
                current.map { if (it.id == list.id) list.copy(updatedAt = now) else it }
            } else {
                current + list.copy(sortOrder = current.size, createdAt = now, updatedAt = now)
            }
        }
    }

    override suspend fun deleteList(listId: String) {
        val now = System.currentTimeMillis()
        listsFlow.update { current ->
            current.map { if (it.id == listId) it.copy(deletedAt = now, updatedAt = now) else it }
        }
        tasksFlow.update { current ->
            current.map {
                if (it.listId == listId) it.copy(listId = null, sectionId = null, updatedAt = now) else it
            }
        }
    }

    override suspend fun upsertSection(section: TaskSection) {
        val now = System.currentTimeMillis()
        sectionsFlow.update { current ->
            val exists = current.any { it.id == section.id }
            if (exists) {
                current.map { if (it.id == section.id) section.copy(updatedAt = now) else it }
            } else {
                current + section.copy(sortOrder = current.size, createdAt = now, updatedAt = now)
            }
        }
    }

    override suspend fun deleteSection(sectionId: String) {
        val now = System.currentTimeMillis()
        sectionsFlow.update { current ->
            current.map { if (it.id == sectionId) it.copy(deletedAt = now, updatedAt = now) else it }
        }
        tasksFlow.update { current ->
            current.map { if (it.sectionId == sectionId) it.copy(sectionId = null, updatedAt = now) else it }
        }
    }

    override suspend fun upsertTag(tag: Tag) {
        val now = System.currentTimeMillis()
        tagsFlow.update { current ->
            val exists = current.any { it.id == tag.id }
            if (exists) {
                current.map { if (it.id == tag.id) tag.copy(updatedAt = now) else it }
            } else {
                current + tag.copy(createdAt = now, updatedAt = now)
            }
        }
    }

    override suspend fun deleteTag(tagId: String) {
        val now = System.currentTimeMillis()
        tagsFlow.update { current ->
            current.map { if (it.id == tagId) it.copy(deletedAt = now, updatedAt = now) else it }
        }
    }

    internal fun currentFoldersCount(): Int = foldersFlow.value.count { it.deletedAt == null }
    internal fun currentListsCount(): Int = listsFlow.value.count { it.deletedAt == null }
    internal fun currentTasksCount(): Int = tasksFlow.value.count { it.deletedAt == null }
    internal fun currentSubtasksCount(): Int = subtasksFlow.value.count { it.deletedAt == null }
    internal fun currentTagsCount(): Int = tagsFlow.value.count { it.deletedAt == null }

    companion object {
        const val FOLDER_WORK_ID = "seed-folder-work"
        const val LIST_PROJECTS_ID = "seed-list-projects"
        const val LIST_LEARNING_ID = "seed-list-learning"
        const val LIST_PERSONAL_ID = "seed-list-personal"

        const val SECTION_BACKLOG_ID = "seed-sec-backlog"
        const val SECTION_IN_PROGRESS_ID = "seed-sec-in-progress"

        const val TAG_PENTING_ID = "seed-tag-penting"
        const val TAG_CEPAT_ID = "seed-tag-cepat"
        const val TAG_BELANJA_ID = "seed-tag-belanja"

        const val TASK_OVERDUE_ID = "seed-task-overdue"
        const val TASK_TODAY_HIGH_ID = "seed-task-today-high"
        const val TASK_TODAY_RECUR_ID = "seed-task-today-recur"
        const val TASK_NEXT_WEEK_ID = "seed-task-next-week"
        const val TASK_INBOX_ID = "seed-task-inbox"

        private fun seedFolders(): List<TaskFolder> = listOf(
            TaskFolder(id = FOLDER_WORK_ID, name = "Kerja & Proyek", sortOrder = 0)
        )

        private fun seedLists(): List<TaskList> = listOf(
            TaskList(
                id = LIST_PROJECTS_ID,
                folderId = FOLDER_WORK_ID,
                name = "MyOwnTracker App",
                colorHex = "#1E40AF",
                sortOrder = 0
            ),
            TaskList(
                id = LIST_LEARNING_ID,
                folderId = FOLDER_WORK_ID,
                name = "Belajar & Riset",
                colorHex = "#0D9488",
                sortOrder = 1
            ),
            TaskList(
                id = LIST_PERSONAL_ID,
                folderId = null,
                name = "Pribadi",
                colorHex = "#D97706",
                sortOrder = 2
            )
        )

        private fun seedSections(): List<TaskSection> = listOf(
            TaskSection(id = SECTION_IN_PROGRESS_ID, listId = LIST_PROJECTS_ID, name = "Sedang Dikerjakan", sortOrder = 0),
            TaskSection(id = SECTION_BACKLOG_ID, listId = LIST_PROJECTS_ID, name = "Backlog", sortOrder = 1)
        )

        private fun seedTags(): List<Tag> = listOf(
            Tag(id = TAG_PENTING_ID, name = "penting", colorHex = "#EF4444"),
            Tag(id = TAG_CEPAT_ID, name = "cepat", colorHex = "#3B82F6"),
            Tag(id = TAG_BELANJA_ID, name = "belanja", colorHex = "#16A34A")
        )

        private fun seedTasks(): List<Task> {
            val today = LocalDate.now()
            return listOf(
                Task(
                    id = TASK_OVERDUE_ID,
                    listId = LIST_PERSONAL_ID,
                    title = "Bayar tagihan internet bulan ini",
                    notes = "Cek mutasi sebelum jatuh tempo",
                    priority = TaskPriority.HIGH,
                    dueDate = today.minusDays(2),
                    sortOrder = 0
                ),
                Task(
                    id = TASK_TODAY_HIGH_ID,
                    listId = LIST_PROJECTS_ID,
                    sectionId = SECTION_IN_PROGRESS_ID,
                    title = "Review tampilan Habits Weekly Matrix",
                    notes = "Pastikan warna hijau >= 95% dan input jam.menit nyaman dipakai.",
                    priority = TaskPriority.HIGH,
                    dueDate = today,
                    sortOrder = 1
                ),
                Task(
                    id = TASK_TODAY_RECUR_ID,
                    listId = LIST_PERSONAL_ID,
                    title = "Evaluasi mingguan & rapikan Inbox",
                    priority = TaskPriority.MEDIUM,
                    dueDate = today,
                    recurrenceRule = RecurrenceRule(
                        frequency = RecurrenceFrequency.WEEKLY,
                        interval = 1,
                        daysOfWeek = setOf(7) // Every Sunday
                    ),
                    sortOrder = 2
                ),
                Task(
                    id = TASK_NEXT_WEEK_ID,
                    listId = LIST_LEARNING_ID,
                    title = "Pelajari Jetpack Glance widget configuration",
                    priority = TaskPriority.LOW,
                    dueDate = today.plusDays(3),
                    sortOrder = 3
                ),
                Task(
                    id = TASK_INBOX_ID,
                    listId = null,
                    title = "Beli kabel USB-C cadangan",
                    priority = TaskPriority.NONE,
                    dueDate = null,
                    sortOrder = 4
                )
            )
        }

        private fun seedSubtasks(): List<Subtask> = listOf(
            Subtask(taskId = TASK_TODAY_HIGH_ID, title = "Cek format 2.30 + 1.47 = 4j 17m", isCompleted = true, sortOrder = 0),
            Subtask(taskId = TASK_TODAY_HIGH_ID, title = "Cek tap hari kelewat di pekan sebelumnya", isCompleted = false, sortOrder = 1),
            Subtask(taskId = TASK_TODAY_HIGH_ID, title = "Verifikasi mode Bulan & Semester", isCompleted = false, sortOrder = 2)
        )

        private fun seedTaskTags(): Map<String, List<String>> = mapOf(
            TASK_OVERDUE_ID to listOf(TAG_PENTING_ID),
            TASK_TODAY_HIGH_ID to listOf(TAG_PENTING_ID),
            TASK_INBOX_ID to listOf(TAG_BELANJA_ID, TAG_CEPAT_ID)
        )
    }
}
