package com.ridchive.myowntracker.domain.model

import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

const val DEFAULT_SPACE_ID = "space-personal"
const val WORK_SPACE_ID = "space-work"
const val SPACE_TRASH_RETENTION_DAYS = 7

data class Space(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val colorHex: String = "#7C74FF",
    val iconName: String = "home",
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
) {
    fun isActive(): Boolean = deletedAt == null && !isArchived && !isTrashed

    fun isTrashExpired(
        nowMillis: Long = System.currentTimeMillis(),
        retentionDays: Int = SPACE_TRASH_RETENTION_DAYS
    ): Boolean {
        val trashed = trashedAt ?: return false
        if (!isTrashed) return false
        val retentionMillis = TimeUnit.DAYS.toMillis(retentionDays.toLong())
        return (nowMillis - trashed) >= retentionMillis
    }

    fun daysUntilAutoPurge(
        nowMillis: Long = System.currentTimeMillis(),
        retentionDays: Int = SPACE_TRASH_RETENTION_DAYS
    ): Int {
        val trashed = trashedAt ?: return retentionDays
        val retentionMillis = TimeUnit.DAYS.toMillis(retentionDays.toLong())
        val remainingMillis = (trashed + retentionMillis) - nowMillis
        if (remainingMillis <= 0L) return 0
        val dayMillis = TimeUnit.DAYS.toMillis(1).toDouble()
        return ceil(remainingMillis / dayMillis).toInt().coerceIn(0, retentionDays)
    }
}
