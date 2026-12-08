package com.ridchive.myowntracker.domain.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID

enum class TaskPriority(val rank: Int) {
    HIGH(3),
    MEDIUM(2),
    LOW(1),
    NONE(0)
}

enum class SmartListType {
    TODAY,
    NEXT_7_DAYS,
    INBOX,
    NOTES,
    ALL,
    COMPLETED,
    TRASH
}

@Serializable
enum class RecurrenceFrequency {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY
}

@Serializable
data class RecurrenceRule(
    val frequency: RecurrenceFrequency = RecurrenceFrequency.NONE,
    val interval: Int = 1,
    /** ISO day-of-week integers: 1 = Monday .. 7 = Sunday */
    val daysOfWeek: Set<Int> = emptySet()
)

data class TaskFolder(
    val id: String = UUID.randomUUID().toString(),
    val spaceId: String = DEFAULT_SPACE_ID,
    val name: String,
    val sortOrder: Int = 0,
    val isExpanded: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class TaskList(
    val id: String = UUID.randomUUID().toString(),
    val spaceId: String = DEFAULT_SPACE_ID,
    val folderId: String? = null,
    val name: String,
    val colorHex: String = "#7C74FF",
    val iconName: String = "list",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class TaskSection(
    val id: String = UUID.randomUUID().toString(),
    val listId: String,
    val name: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val spaceId: String = DEFAULT_SPACE_ID,
    val listId: String? = null,
    val sectionId: String? = null,
    val title: String,
    val notes: String = "",
    val isNote: Boolean = false,
    val isPinned: Boolean = false,
    val priority: TaskPriority = TaskPriority.NONE,
    val dueDate: LocalDate? = null,
    val recurrenceRule: RecurrenceRule? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class Subtask(
    val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class Tag(
    val id: String = UUID.randomUUID().toString(),
    val spaceId: String = DEFAULT_SPACE_ID,
    val name: String,
    val colorHex: String = "#475569",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

data class TaskWithDetails(
    val task: Task,
    val list: TaskList? = null,
    val section: TaskSection? = null,
    val subtasks: List<Subtask> = emptyList(),
    val tags: List<Tag> = emptyList()
)

data class FolderWithLists(
    val folder: TaskFolder,
    val lists: List<TaskList>
)
