package com.ridchive.myowntracker.ui.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridchive.myowntracker.ui.habits.components.CompletedHabitSummaryCard
import com.ridchive.myowntracker.ui.habits.components.HabitContributionHeatmapCard
import com.ridchive.myowntracker.ui.habits.components.HabitFormSheet
import com.ridchive.myowntracker.ui.habits.components.HabitMonthlyCalendarCard
import com.ridchive.myowntracker.ui.habits.components.HabitQuickInputDialog
import com.ridchive.myowntracker.ui.habits.components.HabitWeeklyMatrixCard
import com.ridchive.myowntracker.ui.habits.components.MonthNavigationBar
import com.ridchive.myowntracker.ui.habits.components.PeriodRangeNavigationBar
import com.ridchive.myowntracker.ui.habits.components.WeekNavigationBar
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    activeSpaceName: String = "My Space",
    onOpenSpaceSidebar: () -> Unit = {},
    viewModel: HabitsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onOpenSpaceSidebar) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Buka Space Sidebar")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Overview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = activeSpaceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = state.subTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                HabitsSubTab.entries.forEach { tab ->
                    val count = if (tab == HabitsSubTab.ACTIVE) state.activeHabits.size else state.completedHabits.size
                    Tab(
                        selected = state.subTab == tab,
                        onClick = { viewModel.selectSubTab(tab) },
                        text = { Text("${tab.label} ($count)") }
                    )
                }
            }

            if (state.subTab == HabitsSubTab.ACTIVE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        HabitZoomMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.zoomMode == mode,
                                onClick = { viewModel.selectZoomMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = HabitZoomMode.entries.size
                                ),
                                label = { Text(mode.label, maxLines = 1) }
                            )
                        }
                    }
                }

                when (state.zoomMode) {
                    HabitZoomMode.WEEK -> WeekNavigationBar(
                        weekStart = state.selectedWeekStart,
                        today = state.today,
                        onPreviousWeek = { viewModel.shiftWeek(-1) },
                        onNextWeek = { viewModel.shiftWeek(1) },
                        onJumpToday = viewModel::jumpToToday
                    )
                    HabitZoomMode.MONTH -> MonthNavigationBar(
                        month = state.selectedMonth,
                        onPreviousMonth = { viewModel.shiftMonth(-1) },
                        onNextMonth = { viewModel.shiftMonth(1) }
                    )
                    HabitZoomMode.SEMESTER -> {
                        val rangeLabel = if (state.selectedSemester == 1) "Jan – Jun" else "Jul – Dec"
                        PeriodRangeNavigationBar(
                            title = "Sem ${state.selectedSemester} ${state.selectedYear} ($rangeLabel)",
                            onPrevious = { viewModel.shiftSemester(-1) },
                            onNext = { viewModel.shiftSemester(1) }
                        )
                    }
                    HabitZoomMode.YEAR -> PeriodRangeNavigationBar(
                        title = "${state.selectedYear}",
                        onPrevious = { viewModel.shiftYear(-1) },
                        onNext = { viewModel.shiftYear(1) }
                    )
                }

                if (state.activeHabits.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada habit aktif di Space ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.activeHabits, key = { it.habit.id }) { cardState ->
                            when (state.zoomMode) {
                                HabitZoomMode.WEEK -> HabitWeeklyMatrixCard(
                                    cardState = cardState,
                                    weekStart = state.selectedWeekStart,
                                    today = state.today,
                                    onDayClick = viewModel::onDayCellClick,
                                    onEditHabit = viewModel::openEditHabitForm
                                )
                                HabitZoomMode.MONTH -> HabitMonthlyCalendarCard(
                                    cardState = cardState,
                                    month = state.selectedMonth,
                                    today = state.today
                                )
                                HabitZoomMode.SEMESTER -> {
                                    val startMonth = if (state.selectedSemester == 1) 1 else 7
                                    val start = LocalDate.of(state.selectedYear, startMonth, 1)
                                    val end = start.plusMonths(6).minusDays(1)
                                    HabitContributionHeatmapCard(
                                        cardState = cardState,
                                        periodLabel = "Sem ${state.selectedSemester} ${state.selectedYear}",
                                        rangeStart = start,
                                        rangeEnd = end
                                    )
                                }
                                HabitZoomMode.YEAR -> {
                                    val start = LocalDate.of(state.selectedYear, 1, 1)
                                    val end = LocalDate.of(state.selectedYear, 12, 31)
                                    HabitContributionHeatmapCard(
                                        cardState = cardState,
                                        periodLabel = "${state.selectedYear}",
                                        rangeStart = start,
                                        rangeEnd = end
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (state.completedHabits.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada habit yang selesai atau diarsipkan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.completedHabits, key = { it.habit.id }) { cardState ->
                            CompletedHabitSummaryCard(
                                cardState = cardState,
                                onReopen = { viewModel.archiveHabit(it.id, false) },
                                onDuplicate = viewModel::duplicateHabit,
                                onDelete = viewModel::deleteHabit
                            )
                        }
                    }
                }
            }
        }
    }

    state.quickInputTarget?.let { target ->
        HabitQuickInputDialog(
            target = target,
            onDismiss = viewModel::dismissQuickInput,
            onSave = { value, note ->
                viewModel.saveQuickInput(target.habit.id, target.date, value, note)
            }
        )
    }

    if (state.showHabitForm) {
        HabitFormSheet(
            existingHabit = state.editingHabit,
            onDismiss = viewModel::dismissHabitForm,
            onSave = viewModel::saveHabit,
            onArchiveToggle = viewModel::archiveHabit,
            onDelete = viewModel::deleteHabit
        )
    }
}
