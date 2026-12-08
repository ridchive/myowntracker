package com.ridchive.myowntracker.ui.space

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ridchive.myowntracker.domain.model.DEFAULT_SPACE_ID
import com.ridchive.myowntracker.domain.model.Space
import com.ridchive.myowntracker.domain.repository.SpaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SpaceUiState(
    val activeSpaceId: String = DEFAULT_SPACE_ID,
    val activeSpace: Space? = null,
    val activeSpaces: List<Space> = emptyList(),
    val archivedSpaces: List<Space> = emptyList(),
    val trashedSpaces: List<Space> = emptyList(),
    val editingSpace: Space? = null,
    val showCreateEditDialog: Boolean = false,
    val showArchiveDialog: Boolean = false,
    val showTrashDialog: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class SpaceViewModel @Inject constructor(
    private val spaceRepository: SpaceRepository
) : ViewModel() {

    private val editingSpaceFlow = MutableStateFlow<Space?>(null)
    private val showCreateEditFlow = MutableStateFlow(false)
    private val showArchiveFlow = MutableStateFlow(false)
    private val showTrashFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            spaceRepository.purgeExpiredTrashedSpaces()
        }
    }

    private val dialogsFlow = combine(
        editingSpaceFlow,
        showCreateEditFlow,
        showArchiveFlow,
        showTrashFlow,
        statusMessageFlow
    ) { editing, showCreate, showArchive, showTrash, msg ->
        DialogBundle(editing, showCreate, showArchive, showTrash, msg)
    }

    val uiState: StateFlow<SpaceUiState> = combine(
        spaceRepository.observeActiveSpaceId(),
        spaceRepository.observeActiveSpaces(),
        spaceRepository.observeArchivedSpaces(),
        spaceRepository.observeTrashedSpaces(),
        dialogsFlow
    ) { activeId, active, archived, trashed, dialogs ->
        SpaceUiState(
            activeSpaceId = activeId,
            activeSpace = active.firstOrNull { it.id == activeId } ?: active.firstOrNull(),
            activeSpaces = active,
            archivedSpaces = archived,
            trashedSpaces = trashed,
            editingSpace = dialogs.editing,
            showCreateEditDialog = dialogs.showCreate,
            showArchiveDialog = dialogs.showArchive,
            showTrashDialog = dialogs.showTrash,
            statusMessage = dialogs.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpaceUiState()
    )

    fun selectSpace(spaceId: String) {
        viewModelScope.launch { spaceRepository.setActiveSpace(spaceId) }
    }

    fun openCreateDialog() {
        editingSpaceFlow.value = null
        showCreateEditFlow.value = true
    }

    fun openEditDialog(space: Space) {
        editingSpaceFlow.value = space
        showCreateEditFlow.value = true
    }

    fun dismissCreateEditDialog() {
        showCreateEditFlow.value = false
        editingSpaceFlow.value = null
    }

    fun saveSpace(name: String, description: String, colorHex: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = editingSpaceFlow.value
        val space = existing?.copy(
            name = trimmed,
            description = description.trim(),
            colorHex = colorHex
        ) ?: Space(
            name = trimmed,
            description = description.trim(),
            colorHex = colorHex
        )
        viewModelScope.launch {
            spaceRepository.upsertSpace(space)
            if (existing == null) {
                spaceRepository.setActiveSpace(space.id)
            }
            dismissCreateEditDialog()
        }
    }

    fun archiveSpace(spaceId: String, archived: Boolean) {
        viewModelScope.launch {
            val ok = spaceRepository.archiveSpace(spaceId, archived)
            if (!ok) {
                statusMessageFlow.value = "Minimal harus ada 1 Space aktif."
            } else {
                statusMessageFlow.value = if (archived) "Space diarsipkan." else "Space dipulihkan dari Arsip."
            }
        }
    }

    fun moveSpaceToTrash(spaceId: String) {
        viewModelScope.launch {
            val ok = spaceRepository.moveSpaceToTrash(spaceId)
            if (!ok) {
                statusMessageFlow.value = "Minimal harus ada 1 Space aktif."
            } else {
                statusMessageFlow.value = "Space dipindah ke Trash (terhapus otomatis dalam 7 hari)."
            }
        }
    }

    fun restoreSpaceFromTrash(spaceId: String) {
        viewModelScope.launch {
            spaceRepository.restoreSpaceFromTrash(spaceId)
            statusMessageFlow.value = "Space dipulihkan dari Trash."
        }
    }

    fun permanentlyDeleteSpace(spaceId: String) {
        viewModelScope.launch {
            spaceRepository.permanentlyDeleteSpace(spaceId)
            statusMessageFlow.value = "Space dihapus permanen."
        }
    }

    fun openArchiveDialog() {
        showArchiveFlow.value = true
    }

    fun dismissArchiveDialog() {
        showArchiveFlow.value = false
    }

    fun openTrashDialog() {
        showTrashFlow.value = true
    }

    fun dismissTrashDialog() {
        showTrashFlow.value = false
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    private data class DialogBundle(
        val editing: Space?,
        val showCreate: Boolean,
        val showArchive: Boolean,
        val showTrash: Boolean,
        val statusMessage: String?
    )
}
