package com.ridchive.myowntracker.data.fake

import com.ridchive.myowntracker.domain.model.BackupPreview
import com.ridchive.myowntracker.domain.model.BackupScope
import com.ridchive.myowntracker.domain.model.ImportMode
import com.ridchive.myowntracker.domain.model.Space
import com.ridchive.myowntracker.domain.repository.BackupRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeBackupRepository @Inject constructor(
    private val spaceRepository: FakeSpaceRepository,
    private val habitRepository: FakeHabitRepository,
    private val taskRepository: FakeTaskRepository
) : BackupRepository {

    override suspend fun exportSpaceToJson(spaceId: String): String {
        val now = System.currentTimeMillis()
        val spaceName = spaceRepository.getSpaceById(spaceId)?.name ?: "Space"
        return """
            {
              "schemaVersion": 2,
              "scope": "SINGLE_SPACE",
              "spaceName": "$spaceName",
              "exportedAt": $now,
              "mock": true,
              "summary": {
                "spaces": 1,
                "habits": ${habitRepository.currentHabitsCount(spaceId)},
                "habitLogs": ${habitRepository.currentLogsCount(spaceId)},
                "tasks": ${taskRepository.currentTasksCount(spaceId)}
              }
            }
        """.trimIndent()
    }

    override suspend fun exportAllToJson(): String {
        val now = System.currentTimeMillis()
        return """
            {
              "schemaVersion": 2,
              "scope": "ALL_SPACES",
              "exportedAt": $now,
              "mock": true,
              "summary": {
                "spaces": ${spaceRepository.currentSpacesCount()},
                "habits": ${habitRepository.currentHabitsCount()},
                "habitLogs": ${habitRepository.currentLogsCount()},
                "tasks": ${taskRepository.currentTasksCount()}
              }
            }
        """.trimIndent()
    }

    override suspend fun validateBackupJson(json: String): Result<BackupPreview> {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{")) {
            return Result.failure(IllegalArgumentException("File backup JSON tidak valid"))
        }
        val isSingleSpace = trimmed.contains("\"SINGLE_SPACE\"")
        val spaceName = Regex("\"spaceName\"\\s*:\\s*\"([^\"]+)\"")
            .find(trimmed)?.groupValues?.getOrNull(1)
        return Result.success(
            BackupPreview(
                schemaVersion = 2,
                exportedAt = System.currentTimeMillis(),
                scope = if (isSingleSpace) BackupScope.SINGLE_SPACE else BackupScope.ALL_SPACES,
                spaceCount = if (isSingleSpace) 1 else spaceRepository.currentSpacesCount(),
                spaceName = spaceName ?: if (isSingleSpace) "Imported Space" else null,
                habitCount = habitRepository.currentHabitsCount(),
                habitLogCount = habitRepository.currentLogsCount(),
                folderCount = taskRepository.currentFoldersCount(),
                listCount = taskRepository.currentListsCount(),
                taskCount = taskRepository.currentTasksCount(),
                subtaskCount = taskRepository.currentSubtasksCount(),
                tagCount = taskRepository.currentTagsCount()
            )
        )
    }

    override suspend fun importFromJson(
        json: String,
        mode: ImportMode,
        targetSpaceId: String?
    ): Result<BackupPreview> {
        val validated = validateBackupJson(json)
        if (validated.isSuccess && mode == ImportMode.CREATE_NEW_SPACE) {
            val preview = validated.getOrThrow()
            val newSpace = Space(
                name = "${preview.spaceName ?: "Imported"} (Import)",
                description = "Space hasil import backup JSON",
                colorHex = "#7C74FF"
            )
            spaceRepository.upsertSpace(newSpace)
            spaceRepository.setActiveSpace(newSpace.id)
        }
        return validated
    }
}
