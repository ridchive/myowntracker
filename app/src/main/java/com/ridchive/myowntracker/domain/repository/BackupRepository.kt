package com.ridchive.myowntracker.domain.repository

import com.ridchive.myowntracker.domain.model.BackupPreview
import com.ridchive.myowntracker.domain.model.ImportMode

interface BackupRepository {
    suspend fun exportAllToJson(): String
    suspend fun validateBackupJson(json: String): Result<BackupPreview>
    suspend fun importFromJson(json: String, mode: ImportMode): Result<BackupPreview>
}
