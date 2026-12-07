package com.ridchive.myowntracker.ui.tasks.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.model.TaskFolder
import com.ridchive.myowntracker.ui.tasks.OrgDialogType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskOrgDialog(
    dialogType: OrgDialogType,
    folders: List<TaskFolder>,
    activeListIdForSection: String?,
    onDismiss: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateList: (name: String, folderId: String?, colorHex: String) -> Unit,
    onCreateSection: (listId: String, name: String) -> Unit,
    onCreateTag: (name: String, colorHex: String) -> Unit
) {
    var name by remember(dialogType) { mutableStateOf("") }
    var selectedFolderId by remember(dialogType) { mutableStateOf<String?>(null) }

    val dialogTitle = when (dialogType) {
        OrgDialogType.CREATE_FOLDER -> "Buat Folder Baru"
        OrgDialogType.CREATE_LIST -> "Buat List Baru"
        OrgDialogType.CREATE_SECTION -> "Buat Section di List"
        OrgDialogType.CREATE_TAG -> "Buat Tag Baru"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        Text(
                            when (dialogType) {
                                OrgDialogType.CREATE_TAG -> "Nama Tag (tanpa #)"
                                else -> "Nama"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (dialogType == OrgDialogType.CREATE_LIST && folders.isNotEmpty()) {
                    Text("Masukkan ke Folder (opsional)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedFolderId == null,
                            onClick = { selectedFolderId = null },
                            label = { Text("Tanpa Folder") }
                        )
                        folders.forEach { folder ->
                            FilterChip(
                                selected = selectedFolderId == folder.id,
                                onClick = { selectedFolderId = folder.id },
                                label = { Text(folder.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    when (dialogType) {
                        OrgDialogType.CREATE_FOLDER -> onCreateFolder(name)
                        OrgDialogType.CREATE_LIST -> onCreateList(name, selectedFolderId, "#1E40AF")
                        OrgDialogType.CREATE_SECTION -> {
                            activeListIdForSection?.let { onCreateSection(it, name) }
                        }
                        OrgDialogType.CREATE_TAG -> onCreateTag(name, "#475569")
                    }
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
