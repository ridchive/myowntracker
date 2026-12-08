package com.ridchive.myowntracker.data.fake

import com.ridchive.myowntracker.domain.model.DEFAULT_SPACE_ID
import com.ridchive.myowntracker.domain.model.SPACE_TRASH_RETENTION_DAYS
import com.ridchive.myowntracker.domain.model.Space
import com.ridchive.myowntracker.domain.model.WORK_SPACE_ID
import com.ridchive.myowntracker.domain.repository.SpaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeSpaceRepository @Inject constructor() : SpaceRepository {

    private val spacesFlow = MutableStateFlow(seedSpaces())
    private val activeSpaceIdFlow = MutableStateFlow(DEFAULT_SPACE_ID)

    override fun observeActiveSpaces(): Flow<List<Space>> {
        return spacesFlow.map { list ->
            list.filter { it.isActive() }.sortedBy { it.sortOrder }
        }
    }

    override fun observeArchivedSpaces(): Flow<List<Space>> {
        return spacesFlow.map { list ->
            list.filter { it.deletedAt == null && it.isArchived && !it.isTrashed }
                .sortedByDescending { it.archivedAt ?: it.updatedAt }
        }
    }

    override fun observeTrashedSpaces(): Flow<List<Space>> {
        return spacesFlow.map { list ->
            list.filter { it.deletedAt == null && it.isTrashed }
                .sortedByDescending { it.trashedAt ?: it.updatedAt }
        }
    }

    override fun observeActiveSpaceId(): Flow<String> = activeSpaceIdFlow.asStateFlow()

    override suspend fun getSpaceById(id: String): Space? {
        return spacesFlow.value.firstOrNull { it.id == id && it.deletedAt == null }
    }

    override suspend fun setActiveSpace(spaceId: String) {
        val target = spacesFlow.value.firstOrNull { it.id == spaceId && it.isActive() }
        if (target != null) {
            activeSpaceIdFlow.value = target.id
        }
    }

    override suspend fun upsertSpace(space: Space) {
        val now = System.currentTimeMillis()
        spacesFlow.update { current ->
            val exists = current.any { it.id == space.id }
            if (exists) {
                current.map { if (it.id == space.id) space.copy(updatedAt = now) else it }
            } else {
                current + space.copy(sortOrder = current.size, createdAt = now, updatedAt = now)
            }
        }
    }

    override suspend fun archiveSpace(spaceId: String, archived: Boolean): Boolean {
        val activeSpaces = spacesFlow.value.filter { it.isActive() }
        if (archived && activeSpaces.size <= 1 && activeSpaces.any { it.id == spaceId }) {
            return false
        }
        val now = System.currentTimeMillis()
        spacesFlow.update { current ->
            current.map {
                if (it.id == spaceId) {
                    it.copy(
                        isArchived = archived,
                        archivedAt = if (archived) now else null,
                        isTrashed = false,
                        trashedAt = null,
                        updatedAt = now
                    )
                } else {
                    it
                }
            }
        }
        ensureValidActiveSpace()
        return true
    }

    override suspend fun moveSpaceToTrash(spaceId: String): Boolean {
        val activeSpaces = spacesFlow.value.filter { it.isActive() }
        if (activeSpaces.size <= 1 && activeSpaces.any { it.id == spaceId }) {
            return false
        }
        val now = System.currentTimeMillis()
        spacesFlow.update { current ->
            current.map {
                if (it.id == spaceId) {
                    it.copy(
                        isTrashed = true,
                        trashedAt = now,
                        isArchived = false,
                        archivedAt = null,
                        updatedAt = now
                    )
                } else {
                    it
                }
            }
        }
        ensureValidActiveSpace()
        return true
    }

    override suspend fun restoreSpaceFromTrash(spaceId: String) {
        val now = System.currentTimeMillis()
        spacesFlow.update { current ->
            current.map {
                if (it.id == spaceId) {
                    it.copy(isTrashed = false, trashedAt = null, updatedAt = now)
                } else {
                    it
                }
            }
        }
    }

    override suspend fun permanentlyDeleteSpace(spaceId: String) {
        val now = System.currentTimeMillis()
        spacesFlow.update { current ->
            current.map {
                if (it.id == spaceId) it.copy(deletedAt = now, updatedAt = now) else it
            }
        }
        ensureValidActiveSpace()
    }

    override suspend fun purgeExpiredTrashedSpaces(
        nowMillis: Long,
        retentionDays: Int
    ): Int {
        var purged = 0
        spacesFlow.update { current ->
            current.map { space ->
                if (space.deletedAt == null && space.isTrashExpired(nowMillis, retentionDays)) {
                    purged++
                    space.copy(deletedAt = nowMillis, updatedAt = nowMillis)
                } else {
                    space
                }
            }
        }
        ensureValidActiveSpace()
        return purged
    }

    internal fun currentSpacesCount(): Int = spacesFlow.value.count { it.deletedAt == null && !it.isTrashed }

    private fun ensureValidActiveSpace() {
        val active = spacesFlow.value.filter { it.isActive() }.sortedBy { it.sortOrder }
        if (active.none { it.id == activeSpaceIdFlow.value }) {
            active.firstOrNull()?.let { activeSpaceIdFlow.value = it.id }
        }
    }

    companion object {
        private fun seedSpaces(): List<Space> = listOf(
            Space(
                id = DEFAULT_SPACE_ID,
                name = "Pribadi",
                description = "Kebiasaan harian, ibadah, bacaan, dan tugas pribadi",
                colorHex = "#7C74FF",
                iconName = "home",
                sortOrder = 0
            ),
            Space(
                id = WORK_SPACE_ID,
                name = "Kerja & Proyek",
                description = "Target deep work, sprint engineering, dan daftar proyek",
                colorHex = "#0EA5E9",
                iconName = "work",
                sortOrder = 1
            )
        )
    }
}
