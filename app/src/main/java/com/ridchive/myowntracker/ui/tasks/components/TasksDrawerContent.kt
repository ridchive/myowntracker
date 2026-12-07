package com.ridchive.myowntracker.ui.tasks.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AllInbox
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ridchive.myowntracker.domain.model.SmartListType
import com.ridchive.myowntracker.ui.tasks.OrgDialogType
import com.ridchive.myowntracker.ui.tasks.TaskFilterDestination
import com.ridchive.myowntracker.ui.tasks.TasksUiState

@Composable
fun TasksDrawerContent(
    state: TasksUiState,
    onSelectDestination: (TaskFilterDestination) -> Unit,
    onToggleFolderExpanded: (String, Boolean) -> Unit,
    onOpenOrgDialog: (OrgDialogType) -> Unit
) {
    ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.82f)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = "Tasks",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            // Smart Lists
            SmartListItem(
                label = "Today",
                icon = Icons.Outlined.Today,
                count = state.smartListCounts[SmartListType.TODAY],
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.TODAY),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.TODAY)) }
            )
            SmartListItem(
                label = "Next 7 Days",
                icon = Icons.Outlined.CalendarMonth,
                count = state.smartListCounts[SmartListType.NEXT_7_DAYS],
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.NEXT_7_DAYS),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.NEXT_7_DAYS)) }
            )
            SmartListItem(
                label = "Inbox",
                icon = Icons.Outlined.Inbox,
                count = state.smartListCounts[SmartListType.INBOX],
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.INBOX),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.INBOX)) }
            )
            SmartListItem(
                label = "All",
                icon = Icons.Outlined.AllInbox,
                count = state.smartListCounts[SmartListType.ALL],
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.ALL),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.ALL)) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

            // Folders & Lists Header
            DrawerSectionHeader(
                title = "Lists & Folders",
                onAddClick = { onOpenOrgDialog(OrgDialogType.CREATE_LIST) },
                secondaryActionLabel = "+ Folder",
                onSecondaryClick = { onOpenOrgDialog(OrgDialogType.CREATE_FOLDER) }
            )

            state.foldersWithLists.forEach { folderWithLists ->
                val folder = folderWithLists.folder
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleFolderExpanded(folder.id, !folder.isExpanded) }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (folder.isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (folder.isExpanded) {
                    folderWithLists.lists.forEach { list ->
                        NavigationDrawerItem(
                            label = { Text(list.name) },
                            icon = { Icon(Icons.Outlined.List, contentDescription = null) },
                            selected = state.destination == TaskFilterDestination.CustomList(list.id),
                            onClick = { onSelectDestination(TaskFilterDestination.CustomList(list.id)) },
                            modifier = Modifier.padding(start = 24.dp, end = 12.dp)
                        )
                    }
                }
            }

            state.ungroupedLists.forEach { list ->
                NavigationDrawerItem(
                    label = { Text(list.name) },
                    icon = { Icon(Icons.Outlined.List, contentDescription = null) },
                    selected = state.destination == TaskFilterDestination.CustomList(list.id),
                    onClick = { onSelectDestination(TaskFilterDestination.CustomList(list.id)) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

            // Tags Section
            DrawerSectionHeader(
                title = "Tags",
                onAddClick = { onOpenOrgDialog(OrgDialogType.CREATE_TAG) }
            )

            state.tags.forEach { tag ->
                NavigationDrawerItem(
                    label = { Text("#${tag.name}") },
                    icon = { Icon(Icons.Outlined.Tag, contentDescription = null) },
                    selected = state.destination == TaskFilterDestination.TagFilter(tag.id),
                    onClick = { onSelectDestination(TaskFilterDestination.TagFilter(tag.id)) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

            // Completed & Trash
            SmartListItem(
                label = "Completed",
                icon = Icons.Outlined.CheckCircle,
                count = null,
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.COMPLETED),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.COMPLETED)) }
            )
            SmartListItem(
                label = "Trash",
                icon = Icons.Outlined.DeleteOutline,
                count = state.smartListCounts[SmartListType.TRASH],
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.TRASH),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.TRASH)) }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SmartListItem(
    label: String,
    icon: ImageVector,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(label) },
        icon = { Icon(icon, contentDescription = null) },
        badge = {
            if (count != null && count > 0) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )
}

@Composable
private fun DrawerSectionHeader(
    title: String,
    onAddClick: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (secondaryActionLabel != null && onSecondaryClick != null) {
                Text(
                    text = secondaryActionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = onSecondaryClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            IconButton(onClick = onAddClick, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah $title", modifier = Modifier.size(18.dp))
            }
        }
    }
}
