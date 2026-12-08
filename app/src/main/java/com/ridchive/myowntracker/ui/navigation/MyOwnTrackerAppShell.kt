package com.ridchive.myowntracker.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ridchive.myowntracker.ui.space.SpaceDialogsHost
import com.ridchive.myowntracker.ui.space.SpaceSidebarDrawerSheet
import com.ridchive.myowntracker.ui.space.SpaceUiState
import com.ridchive.myowntracker.ui.space.SpaceViewModel
import kotlinx.coroutines.launch

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HABITS(
        route = "habits",
        label = "Habits",
        selectedIcon = Icons.Rounded.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle
    ),
    OVERVIEW(
        route = "overview",
        label = "Overview",
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView
    ),
    TASKS(
        route = "tasks",
        label = "Tasks",
        selectedIcon = Icons.Rounded.CheckBox,
        unselectedIcon = Icons.Outlined.CheckBox
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
}

@Composable
fun MyOwnTrackerAppShell(
    spaceViewModel: SpaceViewModel = hiltViewModel(),
    habitsContent: @Composable (activeSpaceName: String, onOpenSpaceSidebar: () -> Unit) -> Unit = { _, _ -> PlaceholderTab("Habits") },
    overviewContent: @Composable (activeSpaceName: String, onOpenSpaceSidebar: () -> Unit) -> Unit = { _, _ -> PlaceholderTab("Overview") },
    tasksContent: @Composable (spaceState: SpaceUiState, spaceViewModel: SpaceViewModel) -> Unit = { _, _ -> PlaceholderTab("Tasks") },
    settingsContent: @Composable () -> Unit = { PlaceholderTab("Settings") }
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val spaceState by spaceViewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(spaceState.statusMessage) {
        spaceState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            spaceViewModel.clearStatusMessage()
        }
    }

    val activeSpaceName = spaceState.activeSpace?.name ?: "My Space"
    val gesturesEnabled = currentRoute == TopLevelDestination.HABITS.route ||
        currentRoute == TopLevelDestination.OVERVIEW.route

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            SpaceSidebarDrawerSheet(
                state = spaceState,
                onSelectSpace = { id ->
                    spaceViewModel.selectSpace(id)
                    scope.launch { drawerState.close() }
                },
                onOpenCreateSpace = {
                    scope.launch { drawerState.close() }
                    spaceViewModel.openCreateDialog()
                },
                onEditSpace = { space ->
                    scope.launch { drawerState.close() }
                    spaceViewModel.openEditDialog(space)
                },
                onArchiveSpace = spaceViewModel::archiveSpace.let { fn -> { id -> fn(id, true) } },
                onTrashSpace = spaceViewModel::moveSpaceToTrash,
                onOpenArchived = {
                    scope.launch { drawerState.close() }
                    spaceViewModel.openArchiveDialog()
                },
                onOpenTrash = {
                    scope.launch { drawerState.close() }
                    spaceViewModel.openTrashDialog()
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = currentRoute == destination.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(text = destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.HABITS.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(TopLevelDestination.HABITS.route) {
                    habitsContent(activeSpaceName) {
                        scope.launch { drawerState.open() }
                    }
                }
                composable(TopLevelDestination.OVERVIEW.route) {
                    overviewContent(activeSpaceName) {
                        scope.launch { drawerState.open() }
                    }
                }
                composable(TopLevelDestination.TASKS.route) {
                    tasksContent(spaceState, spaceViewModel)
                }
                composable(TopLevelDestination.SETTINGS.route) {
                    settingsContent()
                }
            }
        }
    }

    SpaceDialogsHost(
        state = spaceState,
        onDismissCreateEdit = spaceViewModel::dismissCreateEditDialog,
        onSaveSpace = spaceViewModel::saveSpace,
        onDismissArchive = spaceViewModel::dismissArchiveDialog,
        onUnarchiveSpace = { spaceViewModel.archiveSpace(it, false) },
        onDismissTrash = spaceViewModel::dismissTrashDialog,
        onRestoreSpace = spaceViewModel::restoreSpaceFromTrash,
        onPermanentlyDeleteSpace = spaceViewModel::permanentlyDeleteSpace
    )
}

@Composable
private fun PlaceholderTab(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
    }
}
