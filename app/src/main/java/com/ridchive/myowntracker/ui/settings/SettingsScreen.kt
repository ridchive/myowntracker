package com.ridchive.myowntracker.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridchive.myowntracker.BuildConfig
import com.ridchive.myowntracker.domain.model.BackupScope
import com.ridchive.myowntracker.domain.model.ImportMode
import com.ridchive.myowntracker.ui.theme.AppThemeMode
import com.ridchive.myowntracker.ui.theme.TrackerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val BACKUP_FILE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingExportAll by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = if (pendingExportAll) {
                        viewModel.generateAllSpacesExportJson()
                    } else {
                        viewModel.generateActiveSpaceExportJson()
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    viewModel.onExportCompleted(true)
                }.onFailure { err ->
                    viewModel.onExportCompleted(false, err.message)
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        }.orEmpty()
                    }
                }.onSuccess { json ->
                    viewModel.onImportFileLoaded(json)
                }.onFailure { err ->
                    viewModel.onExportCompleted(false, err.message)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Card (Global)
            SettingsCard(title = "Tampilan & Tema (Global)") {
                val options = listOf(
                    AppThemeMode.SYSTEM to "Sistem",
                    AppThemeMode.LIGHT to "Terang",
                    AppThemeMode.DARK to "Gelap"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = state.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Offline Backup & Restore Card (Per Space & All Spaces)
            SettingsCard(title = "Backup & Restore Offline (JSON)") {
                Text(
                    text = "Space aktif saat ini: ${state.activeSpaceName}. Kamu bisa mengekspor 1 Space saja atau seluruh Space.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    onClick = {
                        pendingExportAll = false
                        val slug = state.activeSpaceName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                        val fileName = "myowntracker-space-${slug.ifEmpty { "space" }}-${LocalDateTime.now().format(BACKUP_FILE_FMT)}.json"
                        exportLauncher.launch(fileName)
                    }
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null)
                    Text("  Export Space \"${state.activeSpaceName}\"")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        onClick = {
                            pendingExportAll = true
                            val fileName = "myowntracker-all-${LocalDateTime.now().format(BACKUP_FILE_FMT)}.json"
                            exportLauncher.launch(fileName)
                        }
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = null)
                        Text(" Semua")
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain"))
                        }
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null)
                        Text(" Import")
                    }
                }
            }

            // Domain Rules Reference Card
            SettingsCard(title = "Aturan Kalender, Indikator & Trash") {
                Text("• Awal pekan: Senin – Minggu", style = MaterialTheme.typography.bodyMedium)
                Text("• Format durasi: jam.menit (mis. 2.30 + 1.47 = 4j 17m)", style = MaterialTheme.typography.bodyMedium)
                Text("• Retensi Trash Space: 7 hari otomatis terhapus", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "• Hijau: >= 95% (On Track / Overflow > 100%)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrackerTheme.colors.paceGreen
                )
                Text(
                    text = "• Kuning: 70% – 94.9% (Sedikit Tertinggal)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrackerTheme.colors.paceAmber
                )
                Text(
                    text = "• Merah: < 70% (Perlu Kejar Target)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrackerTheme.colors.paceRed
                )
            }

            // App Info Card
            SettingsCard(title = "Tentang Aplikasi") {
                Text(
                    text = "MyOwnTracker v${BuildConfig.VERSION_NAME} (Phase 1 — 100% Offline)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Arsitektur Multi-Space sync-ready (UUID + timestamps) untuk persiapan Cloud Sync di Phase 2.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    state.pendingImportPreview?.let { preview ->
        val isSingleSpace = preview.scope == BackupScope.SINGLE_SPACE
        AlertDialog(
            onDismissRequest = viewModel::dismissImportPreview,
            title = {
                Text(if (isSingleSpace) "Import Space Backup" else "Import Semua Space")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isSingleSpace) {
                            "File backup 1 Space (${preview.spaceName ?: "Space"}) • Schema v${preview.schemaVersion}:"
                        } else {
                            "File backup ${preview.spaceCount} Space • Schema v${preview.schemaVersion}:"
                        }
                    )
                    Text("• ${preview.habitCount} Habits & ${preview.habitLogCount} Logs")
                    Text("• ${preview.listCount} Lists & ${preview.folderCount} Folders")
                    Text("• ${preview.taskCount} Tasks/Notes, ${preview.subtaskCount} Subtasks, ${preview.tagCount} Tags")
                }
            },
            confirmButton = {
                if (isSingleSpace) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.confirmImport(ImportMode.REPLACE_ACTIVE_SPACE) }) {
                            Text("Timpa Aktif")
                        }
                        Button(onClick = { viewModel.confirmImport(ImportMode.CREATE_NEW_SPACE) }) {
                            Text("Buat Space Baru")
                        }
                    }
                } else {
                    Button(onClick = { viewModel.confirmImport(ImportMode.REPLACE_ALL) }) {
                        Text("Timpa Semua")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissImportPreview) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}
