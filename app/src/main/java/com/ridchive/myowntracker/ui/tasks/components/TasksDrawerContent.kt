package com.ridchive.myowntracker.ui.tasks.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.AllInbox
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inbox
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
import com.ridchive.myowntracker.domain.model.Space
import com.ridchive.myowntracker.ui.space.SpaceSwitcherSection
import com.ridchive.myowntracker.ui.space.SpaceUiState
import com.ridchive.myowntracker.ui.tasks.OrgDialogType
import com.ridchive.myowntracker.ui.tasks.TaskFilterDestination
import com.ridchive.myowntracker.ui.tasks.TasksUiState

@Composable
fun TasksDrawerContent(
    spaceState: SpaceUiState,
    state: TasksUiState,
    onSelectSpace: (String) -> Unit,
    onOpenCreateSpace: () -> Unit,
    onEditSpace: (Space) -> Unit,
    onArchiveSpace: (String) -> Unit,
    onTrashSpace: (String) -> Unit,
    onOpenArchivedSpaces: () -> Unit,
    onOpenTrashSpaces: () -> Unit,
    onSelectDestination: (TaskFilterDestination) -> Unit,
    onToggleFolderExpanded: (String, Boolean) -> Unit,
    onOpenOrgDialog: (OrgDialogType) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier.fillMaxWidth(0.84f),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            // Integrated Space Switcher at top of TickTick Sidebar
            SpaceSwitcherSection(
                state = spaceState,
                onSelectSpace = onSelectSpace,
                onOpenCreateSpace = onOpenCreateSpace,
                onEditSpace = onEditSpace,
                onArchiveSpace = onArchiveSpace,
                onTrashSpace = onTrashSpace,
                onOpenArchived = onOpenArchivedSpaces,
                onOpenTrash = onOpenTrashSpaces
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp))

            // Smart Lists (including Notes)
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
                label = "Notes",
                icon = Icons.Outlined.Description,
                count = state.smartListCounts[SmartListType.NOTES],
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.NOTES),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.NOTES)) }
            )
            SmartListItem(
                label = "All",
                icon = Icons.Outlined.AllInbox,
                count = state.smartListCounts[SmartListType.ALL],
                selected = state.destination == TaskFilterDestination.Smart(SmartListType.ALL),
                onClick = { onSelectDestination(TaskFilterDestination.Smart(SmartListType.ALL)) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

            // Folders & Lists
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
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = if (folder.isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (folder.isExpanded) {
                    folderWithLists.lists.forEach { list ->
                        SmartListItem(
                            label = list.name,
                            icon = Icons.AutoMirrored.Outlined.List,
                            count = null,
                            selected = state.destination == TaskFilterDestination.CustomList(list.id),
                            onClick = { onSelectDestination(TaskFilterDestination.CustomList(list.id)) },
                            indented = true
                        )
                    }
                }
            }

            state.ungroupedLists.forEach { list ->
                SmartListItem(
                    label = list.name,
                    icon = Icons.AutoMirrored.Outlined.List,
                    count = null,
                    selected = state.destination == TaskFilterDestination.CustomList(list.id),
                    onClick = { onSelectDestination(TaskFilterDestination.CustomList(list.id)) }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

            // Tags
            DrawerSectionHeader(
                title = "Tags",
                onAddClick = { onOpenOrgDialog(OrgDialogType.CREATE_TAG) }
            )
            state.tags.forEach { tag ->
                SmartListItem(
                    label = "#${tag.name}",
                    icon = Icons.Outlined.Tag,
                    count = null,
                    selected = state.destination == TaskFilterDestination.TagFilter(tag.id),
                    onClick = { onSelectDestination(TaskFilterDestination.TagFilter(tag.id)) }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

            // Bottom Smart Lists: Completed & Trash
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
        }
    }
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
            .padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (secondaryActionLabel != null && onSecondaryClick != null) {
                Text(
                    text = secondaryActionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = onSecondaryClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            IconButton(onClick = onAddClick, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Tambah $title",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SmartListItem(
    label: String,
    icon: ImageVector,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    indented: Boolean = false
) {
    NavigationDrawerItem(
        modifier = Modifier.padding(start = if (indented) 24.dp else 12.dp, end = 12.dp, top = 1.dp, bottom = 1.dp),
        selected = selected,
        onClick = onClick,
        icon = { Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(19.dp)) },
        label = { Text(text = label, style = MaterialTheme.typography.bodyMedium) },
        badge = {
            if (count != null && count > 0) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
    )
}
