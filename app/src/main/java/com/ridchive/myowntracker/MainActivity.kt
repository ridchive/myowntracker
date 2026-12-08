package com.ridchive.myowntracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridchive.myowntracker.ui.MainViewModel
import com.ridchive.myowntracker.ui.habits.DailyHabitsScreen
import com.ridchive.myowntracker.ui.habits.HabitsScreen
import com.ridchive.myowntracker.ui.navigation.MyOwnTrackerAppShell
import com.ridchive.myowntracker.ui.settings.SettingsScreen
import com.ridchive.myowntracker.ui.tasks.TasksScreen
import com.ridchive.myowntracker.ui.theme.MyOwnTrackerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()

            MyOwnTrackerTheme(themeMode = themeMode) {
                MyOwnTrackerAppShell(
                    habitsContent = { spaceName, openSidebar ->
                        DailyHabitsScreen(
                            activeSpaceName = spaceName,
                            onOpenSpaceSidebar = openSidebar
                        )
                    },
                    overviewContent = { spaceName, openSidebar ->
                        HabitsScreen(
                            activeSpaceName = spaceName,
                            onOpenSpaceSidebar = openSidebar
                        )
                    },
                    tasksContent = { spaceState, spaceVm ->
                        TasksScreen(
                            spaceState = spaceState,
                            spaceViewModel = spaceVm
                        )
                    },
                    settingsContent = { SettingsScreen() }
                )
            }
        }
    }
}
