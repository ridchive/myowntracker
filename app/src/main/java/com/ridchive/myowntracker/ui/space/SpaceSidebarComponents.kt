package com.ridchive.myowntracker.ui.space

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.model.Space

private val SPACE_COLOR_PALETTE = listOf(
    "#7C74FF",
    "#0EA5E9",
    "#16A34A",
    "#F59E0B",
    "#EF4444",
    "#EC4899"
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF7C74FF)): Color {
    return runCatching {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    }.getOrDefault(fallback)
}

@Composable
fun SpaceSidebarDrawerSheet(
    state: SpaceUiState,
    onSelectSpace: (String) -> Unit,
    onOpenCreateSpace: () -> Unit,
    onEditSpace: (Space) -> Unit,
    onArchiveSpace: (String) -> Unit,
    onTrashSpace: (String) -> Unit,
    onOpenArchived: () -> Unit,
    onOpenTrash: () -> Unit,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    ModalDrawerSheet(
        modifier = Modifier.fillMaxWidth(0.84f),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 14.dp)
        ) {
            SpaceSwitcherSection(
                state = state,
                onSelectSpace = onSelectSpace,
                onOpenCreateSpace = onOpenCreateSpace,
                onEditSpace = onEditSpace,
                onArchiveSpace = onArchiveSpace,
                onTrashSpace = onTrashSpace,
                onOpenArchived = onOpenArchived,
                onOpenTrash = onOpenTrash
            )
            if (extraContent != null) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                extraContent()
            }
        }
    }
}

@Composable
fun SpaceSwitcherSection(
    state: SpaceUiState,
    onSelectSpace: (String) -> Unit,
    onOpenCreateSpace: () -> Unit,
    onEditSpace: (Space) -> Unit,
    onArchiveSpace: (String) -> Unit,
    onTrashSpace: (String) -> Unit,
    onOpenArchived: () -> Unit,
    onOpenTrash: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Spaces",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onOpenCreateSpace) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(" Space Baru", style = MaterialTheme.typography.labelMedium)
        }
    }

    val canRemoveActive = state.activeSpaces.size > 1
    state.activeSpaces.forEach { space ->
        val isSelected = space.id == state.activeSpaceId
        val accent = parseHexColor(space.colorHex)
        var showMenu by remember(space.id) { mutableStateOf(false) }

        NavigationDrawerItem(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
            selected = isSelected,
            onClick = { onSelectSpace(space.id) },
            icon = {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = space.name.take(1).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            },
            label = {
                Column {
                    Text(
                        text = space.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                    if (space.description.isNotBlank()) {
                        Text(
                            text = space.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            badge = {
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Opsi Space",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Space") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onEditSpace(space)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Arsipkan Space") },
                            enabled = canRemoveActive,
                            leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onArchiveSpace(space.id)
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Pindah ke Trash",
                                    color = if (canRemoveActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            enabled = canRemoveActive,
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onTrashSpace(space.id)
                            }
                        )
                    }
                }
            },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            )
        )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SpaceMetaPill(
            modifier = Modifier.weight(1f),
            label = "Arsip (${state.archivedSpaces.size})",
            icon = { Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(16.dp)) },
            onClick = onOpenArchived
        )
        SpaceMetaPill(
            modifier = Modifier.weight(1f),
            label = "Trash (${state.trashedSpaces.size})",
            icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
            onClick = onOpenTrash
        )
    }
}

@Composable
private fun SpaceMetaPill(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icon()
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
fun SpaceDialogsHost(
    state: SpaceUiState,
    onDismissCreateEdit: () -> Unit,
    onSaveSpace: (name: String, description: String, colorHex: String) -> Unit,
    onDismissArchive: () -> Unit,
    onUnarchiveSpace: (String) -> Unit,
    onDismissTrash: () -> Unit,
    onRestoreSpace: (String) -> Unit,
    onPermanentlyDeleteSpace: (String) -> Unit
) {
    if (state.showCreateEditDialog) {
        SpaceCreateEditDialog(
            existing = state.editingSpace,
            onDismiss = onDismissCreateEdit,
            onSave = onSaveSpace
        )
    }

    if (state.showArchiveDialog) {
        AlertDialog(
            onDismissRequest = onDismissArchive,
            title = { Text("Archived Spaces") },
            text = {
                if (state.archivedSpaces.isEmpty()) {
                    Text(
                        text = "Belum ada Space yang diarsipkan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.archivedSpaces.forEach { space ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = space.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = { onUnarchiveSpace(space.id) }) {
                                    Icon(Icons.Outlined.Unarchive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Pulihkan")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissArchive) { Text("Tutup") }
            }
        )
    }

    if (state.showTrashDialog) {
        var confirmPermanentDeleteId by remember { mutableStateOf<Space?>(null) }
        AlertDialog(
            onDismissRequest = onDismissTrash,
            title = { Text("Trash Spaces") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Space di Trash akan otomatis terhapus permanen setelah 7 hari.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.trashedSpaces.isEmpty()) {
                        Text(
                            text = "Trash Space kosong.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        state.trashedSpaces.forEach { space ->
                            val daysLeft = space.daysUntilAutoPurge()
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(text = space.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Terhapus otomatis dalam $daysLeft hari",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onRestoreSpace(space.id) }) {
                                            Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(" Restore")
                                        }
                                        TextButton(
                                            onClick = { confirmPermanentDeleteId = space },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(" Buang Langsung")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissTrash) { Text("Tutup") }
            }
        )

        confirmPermanentDeleteId?.let { target ->
            AlertDialog(
                onDismissRequest = { confirmPermanentDeleteId = null },
                title = { Text("Buang Permanen?") },
                text = {
                    Text("Space \"${target.name}\" beserta seluruh Habit & Task di dalamnya akan dihapus permanen dan tidak bisa dikembalikan.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onPermanentlyDeleteSpace(target.id)
                            confirmPermanentDeleteId = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Hapus Permanen")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmPermanentDeleteId = null }) { Text("Batal") }
                }
            )
        }
    }
}

@Composable
private fun SpaceCreateEditDialog(
    existing: Space?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, colorHex: String) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var selectedColor by remember(existing) { mutableStateOf(existing?.colorHex ?: SPACE_COLOR_PALETTE.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Space Baru" else "Edit Space") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Space") },
                    placeholder = { Text("mis. Kuliah, Bisnis, Pribadi") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi (opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Warna Aksen", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SPACE_COLOR_PALETTE.forEach { hex ->
                        val color = parseHexColor(hex)
                        val selected = hex.equals(selectedColor, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description, selectedColor) },
                enabled = name.trim().isNotEmpty(),
                shape = RoundedCornerShape(50)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
