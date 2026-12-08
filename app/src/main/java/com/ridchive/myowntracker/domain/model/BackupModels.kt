package com.ridchive.myowntracker.domain.model

enum class BackupScope {
    SINGLE_SPACE,
    ALL_SPACES
}

enum class ImportMode {
    CREATE_NEW_SPACE,
    REPLACE_ACTIVE_SPACE,
    REPLACE_ALL
}

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAt: Long,
    val scope: BackupScope = BackupScope.ALL_SPACES,
    val spaceCount: Int = 1,
    val spaceName: String? = null,
    val habitCount: Int,
    val habitLogCount: Int,
    val folderCount: Int,
    val listCount: Int,
    val taskCount: Int,
    val subtaskCount: Int,
    val tagCount: Int
)
