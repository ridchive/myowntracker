package com.ridchive.myowntracker.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.Habit
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitLog
import com.ridchive.myowntracker.domain.model.HabitPaceSnapshot
import com.ridchive.myowntracker.domain.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

enum class HabitZoomMode(val label: String) {
    WEEK("Pekan"),
    MONTH("Bulan"),
    SEMESTER("Semester"),
    YEAR("Tahun")
}

enum class HabitsSubTab(val label: String) {
    ACTIVE("Aktif"),
    COMPLETED("Selesai")
}

data class HabitQuickInputTarget(
    val habit: Habit,
    val date: LocalDate,
    val existingValue: Double,
    val existingNote: String?
)

data class HabitCardUiState(
    val habit: Habit,
    val pace: HabitPaceSnapshot,
    val logsByDate: Map<LocalDate, HabitLog>,
    val selectedWeekTotal: Double
)

data class HabitsUiState(
    val today: LocalDate = LocalDate.now(),
    val subTab: HabitsSubTab = HabitsSubTab.ACTIVE,
    val zoomMode: HabitZoomMode = HabitZoomMode.WEEK,
    val selectedWeekStart: LocalDate = PaceCalculator.startOfWeek(LocalDate.now()),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedYear: Int = LocalDate.now().year,
    val selectedSemester: Int = if (LocalDate.now().monthValue <= 6) 1 else 2,
    val activeHabits: List<HabitCardUiState> = emptyList(),
    val completedHabits: List<HabitCardUiState> = emptyList(),
    val quickInputTarget: HabitQuickInputTarget? = null,
    val editingHabit: Habit? = null,
    val showHabitForm: Boolean = false
)

@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val habitRepository: HabitRepository
) : ViewModel() {

    private data class NavigationState(
        val subTab: HabitsSubTab = HabitsSubTab.ACTIVE,
        val zoomMode: HabitZoomMode = HabitZoomMode.WEEK,
        val selectedWeekStart: LocalDate = PaceCalculator.startOfWeek(LocalDate.now()),
        val selectedMonth: YearMonth = YearMonth.now(),
        val selectedYear: Int = LocalDate.now().year,
        val selectedSemester: Int = if (LocalDate.now().monthValue <= 6) 1 else 2,
        val quickInputTarget: HabitQuickInputTarget? = null,
        val editingHabit: Habit? = null,
        val showHabitForm: Boolean = false
    )

    private val navState = MutableStateFlow(NavigationState())
    private val today: LocalDate = LocalDate.now()

    val uiState: StateFlow<HabitsUiState> = combine(
        habitRepository.observeActiveHabits(today),
        habitRepository.observeCompletedHabits(today),
        habitRepository.observeAllHabitLogs(),
        navState
    ) { active, completed, allLogs, nav ->
        val logsGrouped = allLogs.groupBy { it.habitId }
        val weekEnd = nav.selectedWeekStart.plusDays(6)

        fun buildCardState(habit: Habit): HabitCardUiState {
            val habitLogs = logsGrouped[habit.id].orEmpty()
            val pace = PaceCalculator.calculatePace(habit, habitLogs, today)
            val logsMap = habitLogs
                .filter { it.value > 0.0 }
                .associateBy { it.logDate }
            val weekTotal = habitLogs
                .filter { !it.logDate.isBefore(nav.selectedWeekStart) && !it.logDate.isAfter(weekEnd) }
                .sumOf { it.value }
            return HabitCardUiState(
                habit = habit,
                pace = pace,
                logsByDate = logsMap,
                selectedWeekTotal = weekTotal
            )
        }

        HabitsUiState(
            today = today,
            subTab = nav.subTab,
            zoomMode = nav.zoomMode,
            selectedWeekStart = nav.selectedWeekStart,
            selectedMonth = nav.selectedMonth,
            selectedYear = nav.selectedYear,
            selectedSemester = nav.selectedSemester,
            activeHabits = active.map(::buildCardState),
            completedHabits = completed.map(::buildCardState),
            quickInputTarget = nav.quickInputTarget,
            editingHabit = nav.editingHabit,
            showHabitForm = nav.showHabitForm
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitsUiState(today = today)
    )

    fun selectSubTab(tab: HabitsSubTab) {
        navState.update { it.copy(subTab = tab) }
    }

    fun selectZoomMode(mode: HabitZoomMode) {
        navState.update { it.copy(zoomMode = mode) }
    }

    fun shiftWeek(deltaWeeks: Long) {
        navState.update { it.copy(selectedWeekStart = it.selectedWeekStart.plusWeeks(deltaWeeks)) }
    }

    fun jumpToToday() {
        val now = LocalDate.now()
        navState.update {
            it.copy(
                selectedWeekStart = PaceCalculator.startOfWeek(now),
                selectedMonth = YearMonth.from(now),
                selectedYear = now.year,
                selectedSemester = if (now.monthValue <= 6) 1 else 2
            )
        }
    }

    fun shiftMonth(deltaMonths: Long) {
        navState.update { it.copy(selectedMonth = it.selectedMonth.plusMonths(deltaMonths)) }
    }

    fun shiftSemester(delta: Int) {
        navState.update { state ->
            var sem = state.selectedSemester + delta
            var year = state.selectedYear
            while (sem > 2) {
                sem -= 2
                year += 1
            }
            while (sem < 1) {
                sem += 2
                year -= 1
            }
            state.copy(selectedSemester = sem, selectedYear = year)
        }
    }

    fun shiftYear(deltaYears: Int) {
        navState.update { it.copy(selectedYear = it.selectedYear + deltaYears) }
    }

    fun onDayCellClick(habit: Habit, date: LocalDate, existingLog: HabitLog?) {
        if (habit.inputType == HabitInputType.CHECKLIST) {
            val isCurrentlyDone = (existingLog?.value ?: 0.0) > 0.0
            viewModelScope.launch {
                if (isCurrentlyDone) {
                    habitRepository.deleteHabitLog(habit.id, date)
                } else {
                    habitRepository.upsertHabitLog(habit.id, date, 1.0)
                }
            }
        } else {
            navState.update {
                it.copy(
                    quickInputTarget = HabitQuickInputTarget(
                        habit = habit,
                        date = date,
                        existingValue = existingLog?.value ?: 0.0,
                        existingNote = existingLog?.note
                    )
                )
            }
        }
    }

    fun dismissQuickInput() {
        navState.update { it.copy(quickInputTarget = null) }
    }

    fun saveQuickInput(habitId: String, date: LocalDate, value: Double, note: String?) {
        viewModelScope.launch {
            if (value <= 0.0) {
                habitRepository.deleteHabitLog(habitId, date)
            } else {
                habitRepository.upsertHabitLog(habitId, date, value, note?.takeIf { it.isNotBlank() })
            }
            navState.update { it.copy(quickInputTarget = null) }
        }
    }

    fun openCreateHabitForm() {
        navState.update { it.copy(editingHabit = null, showHabitForm = true) }
    }

    fun openEditHabitForm(habit: Habit) {
        navState.update { it.copy(editingHabit = habit, showHabitForm = true) }
    }

    fun dismissHabitForm() {
        navState.update { it.copy(editingHabit = null, showHabitForm = false) }
    }

    fun saveHabit(habit: Habit) {
        viewModelScope.launch {
            habitRepository.upsertHabit(habit)
            navState.update { it.copy(editingHabit = null, showHabitForm = false) }
        }
    }

    fun archiveHabit(habitId: String, archived: Boolean) {
        viewModelScope.launch {
            habitRepository.archiveHabit(habitId, archived)
        }
    }

    fun duplicateHabit(habit: Habit) {
        viewModelScope.launch {
            val now = LocalDate.now()
            val duplicated = habit.copy(
                id = UUID.randomUUID().toString(),
                name = "${habit.name} (Salinan)",
                startDate = PaceCalculator.startOfWeek(now),
                endDate = habit.endDate?.let {
                    val days = java.time.temporal.ChronoUnit.DAYS.between(habit.startDate, it)
                    PaceCalculator.startOfWeek(now).plusDays(days)
                },
                isArchived = false,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            habitRepository.upsertHabit(duplicated)
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            habitRepository.softDeleteHabit(habitId)
            navState.update { it.copy(editingHabit = null, showHabitForm = false) }
        }
    }
}
