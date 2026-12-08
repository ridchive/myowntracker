package com.ridchive.myowntracker.ui.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridchive.myowntracker.domain.calculator.PaceCalculator
import com.ridchive.myowntracker.domain.model.HabitInputType
import com.ridchive.myowntracker.domain.model.HabitPeriodType
import com.ridchive.myowntracker.ui.habits.components.HabitFormSheet
import com.ridchive.myowntracker.ui.habits.components.HabitQuickInputDialog
import com.ridchive.myowntracker.ui.habits.components.HabitValueFormatter
import com.ridchive.myowntracker.ui.habits.components.paceColorsFor
import com.ridchive.myowntracker.ui.space.parseHexColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_EN_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val HEADER_DATE_FMT = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyHabitsScreen(
    activeSpaceName: String,
    onOpenSpaceSidebar: () -> Unit,
    viewModel: HabitsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDate = state.selectedDailyDate
    val isToday = selectedDate == state.today
    var showOffDaysSection by remember { mutableStateOf(false) }

    val scheduledHabits = remember(state.activeHabits, selectedDate) {
        state.activeHabits.filter { it.habit.isScheduledOn(selectedDate) }
    }
    val offDayHabits = remember(state.activeHabits, selectedDate) {
        state.activeHabits.filterNot { it.habit.isScheduledOn(selectedDate) }
    }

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
                            text = activeSpaceName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isToday) "Hari Ini • ${selectedDate.format(HEADER_DATE_FMT)}"
                            else selectedDate.format(HEADER_DATE_FMT),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (!isToday) {
                        TextButton(onClick = viewModel::jumpDailyToToday) {
                            Text("Hari Ini")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openCreateHabitForm,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah Habit")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DailySevenDayStrip(
                selectedDate = selectedDate,
                today = state.today,
                onSelectDate = viewModel::selectDailyDate,
                onPrevWeek = { viewModel.shiftDailyWeek(-1) },
                onNextWeek = { viewModel.shiftDailyWeek(1) }
            )

            if (state.activeHabits.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada habit di Space ini. Tap + untuk mulai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (scheduledHabits.isEmpty()) {
                        item(key = "all-offday-hint") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Text(
                                    text = "Semua habit hari ini dijadwalkan libur. Kamu tetap bisa mengisinya di bagian bawah.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(scheduledHabits, key = { it.habit.id }) { cardState ->
                            DailyHabitCard(
                                cardState = cardState,
                                date = selectedDate,
                                isOffDay = false,
                                onToggleOrInput = {
                                    viewModel.onDayCellClick(
                                        cardState.habit,
                                        selectedDate,
                                        cardState.logsByDate[selectedDate]
                                    )
                                },
                                onEdit = { viewModel.openEditHabitForm(cardState.habit) },
                                onArchive = { viewModel.archiveHabit(cardState.habit.id, true) },
                                onDelete = { viewModel.deleteHabit(cardState.habit.id) }
                            )
                        }
                    }

                    if (offDayHabits.isNotEmpty()) {
                        item(key = "off-days-header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showOffDaysSection = !showOffDaysSection }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tidak Dijadwalkan Hari Ini (${offDayHabits.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (showOffDaysSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (showOffDaysSection) {
                            items(offDayHabits, key = { "off-${it.habit.id}" }) { cardState ->
                                DailyHabitCard(
                                    cardState = cardState,
                                    date = selectedDate,
                                    isOffDay = true,
                                    onToggleOrInput = {
                                        viewModel.onDayCellClick(
                                            cardState.habit,
                                            selectedDate,
                                            cardState.logsByDate[selectedDate]
                                        )
                                    },
                                    onEdit = { viewModel.openEditHabitForm(cardState.habit) },
                                    onArchive = { viewModel.archiveHabit(cardState.habit.id, true) },
                                    onDelete = { viewModel.deleteHabit(cardState.habit.id) }
                                )
                            }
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

@Composable
private fun DailySevenDayStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit
) {
    val weekStart = PaceCalculator.startOfWeek(selectedDate)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevWeek, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Pekan sebelumnya")
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            for (offset in 0..6) {
                val date = weekStart.plusDays(offset.toLong())
                val isSelected = date == selectedDate
                val isToday = date == today

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectDate(date) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = DAY_EN_LABELS[offset],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else -> Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isToday -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
        IconButton(onClick = onNextWeek, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Pekan berikutnya")
        }
    }
}

@Composable
private fun DailyHabitCard(
    cardState: HabitCardUiState,
    date: LocalDate,
    isOffDay: Boolean,
    onToggleOrInput: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val habit = cardState.habit
    val log = cardState.logsByDate[date]
    val loggedValue = log?.value ?: 0.0
    val isDone = loggedValue > 0.0
    val accent = parseHexColor(habit.colorHex)
    val (paceColor, _) = paceColorsFor(cardState.pace.status)
    var showMenu by remember(habit.id) { mutableStateOf(false) }

    val freqCaption = when (habit.periodType) {
        HabitPeriodType.DAILY -> if (isOffDay) "Libur hari ini" else "Daily"
        HabitPeriodType.WEEKLY -> "${HabitValueFormatter.formatValue(habit, habit.targetPerPeriod)} / pekan"
        HabitPeriodType.MONTHLY -> "${HabitValueFormatter.formatValue(habit, habit.targetPerPeriod)} / bulan"
        HabitPeriodType.TOTAL_ONLY -> "Total ${HabitValueFormatter.formatValue(habit, habit.targetPerPeriod)}"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isOffDay && !isDone) 0.72f else 1f)
            .clickable(onClick = onToggleOrInput),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDone) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left check / accent badge
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isDone) accent else accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selesai",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = habit.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = habit.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = freqCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• ${cardState.pace.pacePercentage.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = paceColor
                    )
                }
            }

            // Right value pill for NUMERIC / DURATION
            if (habit.inputType != HabitInputType.CHECKLIST) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDone) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (isDone) HabitValueFormatter.formatCellCompact(habit, loggedValue) else "+ Isi",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDone) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Opsi Habit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { showMenu = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Arsipkan") },
                        leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                        onClick = { showMenu = false; onArchive() }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        onClick = { showMenu = false; onDelete() }
                    )
                }
            }
        }
    }
}
