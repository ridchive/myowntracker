package com.ridchive.myowntracker.domain.repository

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
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface TaskRepository {
    fun observeTasksBySmartList(
        smartList: SmartListType,
        today: LocalDate = LocalDate.now(),
        spaceId: String = DEFAULT_SPACE_ID
    ): Flow<List<TaskWithDetails>>
    fun observeTasksByList(
        listId: String,
        spaceId: String = DEFAULT_SPACE_ID
    ): Flow<List<TaskWithDetails>>
    fun observeTasksByTag(
        tagId: String,
        spaceId: String = DEFAULT_SPACE_ID
    ): Flow<List<TaskWithDetails>>
    fun observeFoldersWithLists(spaceId: String = DEFAULT_SPACE_ID): Flow<List<FolderWithLists>>
    fun observeUngroupedLists(spaceId: String = DEFAULT_SPACE_ID): Flow<List<TaskList>>
    fun observeSections(listId: String): Flow<List<TaskSection>>
    fun observeTags(spaceId: String = DEFAULT_SPACE_ID): Flow<List<Tag>>
    suspend fun getTaskWithDetails(taskId: String): TaskWithDetails?

    suspend fun upsertTask(task: Task, tagIds: List<String> = emptyList())
    suspend fun toggleTaskCompletion(taskId: String, completed: Boolean)
    suspend fun convertTaskNoteMode(taskId: String, isNote: Boolean)
    suspend fun toggleTaskPin(taskId: String, pinned: Boolean)
    suspend fun moveTaskToTrash(taskId: String)
    suspend fun restoreTaskFromTrash(taskId: String)
    suspend fun permanentlyDeleteTask(taskId: String)
    suspend fun emptyTrash(spaceId: String = DEFAULT_SPACE_ID)
    suspend fun reorderTasks(orderedIds: List<String>)

    suspend fun upsertSubtask(subtask: Subtask)
    suspend fun toggleSubtask(subtaskId: String, completed: Boolean)
    suspend fun deleteSubtask(subtaskId: String)

    suspend fun upsertFolder(folder: TaskFolder)
    suspend fun toggleFolderExpanded(folderId: String, expanded: Boolean)
    suspend fun deleteFolder(folderId: String)

    suspend fun upsertList(list: TaskList)
    suspend fun deleteList(listId: String)

    suspend fun upsertSection(section: TaskSection)
    suspend fun deleteSection(sectionId: String)

    suspend fun upsertTag(tag: Tag)
    suspend fun deleteTag(tagId: String)
}
