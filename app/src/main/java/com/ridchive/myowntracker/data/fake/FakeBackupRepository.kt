package com.ridchive.myowntracker.data.fake

import com.ridchive.myowntracker.domain.model.BackupPreview
import com.ridchive.myowntracker.domain.model.ImportMode
import com.ridchive.myowntracker.domain.repository.BackupRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeBackupRepository @Inject constructor(
    private val habitRepository: FakeHabitRepository,
    private val taskRepository: FakeTaskRepository
) : BackupRepository {

    override suspend fun exportAllToJson(): String {
        val now = System.currentTimeMillis()
        return """
            {
              "schemaVersion": 1,
              "exportedAt": $now,
              "mock": true,
              "summary": {
                "habits": ${habitRepository.currentHabitsCount()},
                "habitLogs": ${habitRepository.currentLogsCount()},
                "tasks": ${taskRepository.currentTasksCount()}
              }
            }
        """.trimIndent()
    }

    override suspend fun validateBackupJson(json: String): Result<BackupPreview> {
        if (!json.trim().startsWith("{")) {
            return Result.failure(IllegalArgumentException("File backup JSON tidak valid"))
        }
        return Result.success(currentPreview())
    }

    override suspend fun importFromJson(json: String, mode: ImportMode): Result<BackupPreview> {
        return validateBackupJson(json)
    }

    private fun currentPreview(): BackupPreview = BackupPreview(
        schemaVersion = 1,
        exportedAt = System.currentTimeMillis(),
        habitCount = habitRepository.currentHabitsCount(),
        habitLogCount = habitRepository.currentLogsCount(),
        folderCount = taskRepository.currentFoldersCount(),
        listCount = taskRepository.currentListsCount(),
        taskCount = taskRepository.currentTasksCount(),
        subtaskCount = taskRepository.currentSubtasksCount(),
        tagCount = taskRepository.currentTagsCount()
    )
}
