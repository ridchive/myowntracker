package com.ridchive.myowntracker.domain.repository

import com.ridchive.myowntracker.domain.model.SPACE_TRASH_RETENTION_DAYS
import com.ridchive.myowntracker.domain.model.Space
import kotlinx.coroutines.flow.Flow

interface SpaceRepository {
    fun observeActiveSpaces(): Flow<List<Space>>
    fun observeArchivedSpaces(): Flow<List<Space>>
    fun observeTrashedSpaces(): Flow<List<Space>>
    fun observeActiveSpaceId(): Flow<String>
    suspend fun getSpaceById(id: String): Space?
    suspend fun setActiveSpace(spaceId: String)
    suspend fun upsertSpace(space: Space)
    /** Returns false if this is the last remaining active space (cannot be archived). */
    suspend fun archiveSpace(spaceId: String, archived: Boolean): Boolean
    /** Returns false if this is the last remaining active space (cannot be trashed). */
    suspend fun moveSpaceToTrash(spaceId: String): Boolean
    suspend fun restoreSpaceFromTrash(spaceId: String)
    suspend fun permanentlyDeleteSpace(spaceId: String)
    suspend fun purgeExpiredTrashedSpaces(
        nowMillis: Long = System.currentTimeMillis(),
        retentionDays: Int = SPACE_TRASH_RETENTION_DAYS
    ): Int
}
