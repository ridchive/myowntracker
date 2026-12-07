package com.ridchive.myowntracker.domain.model

enum class ImportMode {
    REPLACE_ALL,
    MERGE
}

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAt: Long,
    val habitCount: Int,
    val habitLogCount: Int,
    val folderCount: Int,
    val listCount: Int,
    val taskCount: Int,
    val subtaskCount: Int,
    val tagCount: Int
)
