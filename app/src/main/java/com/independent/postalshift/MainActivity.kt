package com.independent.postalshift

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.independent.postalshift.data.backup.BackupManager
import com.independent.postalshift.data.backup.BackupOperationResult
import com.independent.postalshift.ui.CalendarScreen
import com.independent.postalshift.ui.CalendarViewModel
import com.independent.postalshift.ui.components.PayPeriodSummaryCard
import com.independent.postalshift.ui.components.SettingsAndBackupSheet
import com.independent.postalshift.ui.theme.PostalShiftTheme
import com.independent.postalshift.worker.ReminderScheduler
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PostalShiftApp

        setContent {
            PostalShiftTheme {
                val viewModel: CalendarViewModel = viewModel(
                    factory = CalendarViewModel.Factory(
                        shiftEntryDao = app.database.shiftEntryDao(),
                        preferencesRepository = app.preferencesRepository,
                    ),
                )
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()
                var showSettingsSheet by remember { mutableStateOf(false) }

                val backupManager = remember(app) {
                    BackupManager(
                        context = app,
                        shiftEntryDao = app.database.shiftEntryDao(),
                        preferencesRepository = app.preferencesRepository,
                    )
                }

                // SAF Export JSON launcher
                val exportLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json"),
                ) { uri ->
                    if (uri != null) {
                        coroutineScope.launch {
                            val result = backupManager.exportToUri(uri)
                            val msg = when (result) {
                                is BackupOperationResult.ExportSuccess ->
                                    "Backup saved locally (${result.entryCount} shift entries)."
                                is BackupOperationResult.Failure ->
                                    "Export failed: ${result.message}"
                                is BackupOperationResult.ImportSuccess -> ""
                            }
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                }

                // SAF Import JSON launcher
                val importLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument(),
                ) { uri ->
                    if (uri != null) {
                        coroutineScope.launch {
                            val result = backupManager.importFromUri(uri)
                            val msg = when (result) {
                                is BackupOperationResult.ImportSuccess ->
                                    "Backup restored (${result.entryCount} shift entries)."
                                is BackupOperationResult.Failure ->
                                    "Import failed: ${result.message}"
                                is BackupOperationResult.ExportSuccess -> ""
                            }
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                }

                // Android 13+ POST_NOTIFICATIONS permission launcher for offline shift reminders
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    val prefs = uiState.preferences
                    if (granted) {
                        viewModel.onUpdateReminderSettings(
                            enabled = true,
                            hour = prefs.reminderHour,
                            minute = prefs.reminderMinute,
                        ) {
                            ReminderScheduler.syncSchedule(
                                context = this@MainActivity,
                                enabled = true,
                                hour = prefs.reminderHour,
                                minute = prefs.reminderMinute,
                            )
                        }
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Offline shift reminders enabled.")
                        }
                    } else {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Notification permission denied; reminders remain off.")
                        }
                    }
                }

                CalendarScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    topBarExtraActions = {
                        IconButton(onClick = { showSettingsSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Backup and reminder settings",
                            )
                        }
                    },
                    payPeriodSummaryContent = { state ->
                        state.activePayPeriodSummary?.let { summary ->
                            PayPeriodSummaryCard(
                                summary = summary,
                                onPreviousPayPeriod = { viewModel.onStepPayPeriod(-1) },
                                onNextPayPeriod = { viewModel.onStepPayPeriod(1) },
                            )
                        }
                    },
                )

                if (showSettingsSheet) {
                    SettingsAndBackupSheet(
                        preferences = uiState.preferences,
                        onDismiss = { showSettingsSheet = false },
                        onToggleReminders = { enable ->
                            val prefs = uiState.preferences
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!hasPerm) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    return@SettingsAndBackupSheet
                                }
                            }
                            viewModel.onUpdateReminderSettings(
                                enabled = enable,
                                hour = prefs.reminderHour,
                                minute = prefs.reminderMinute,
                            ) {
                                ReminderScheduler.syncSchedule(
                                    context = this@MainActivity,
                                    enabled = enable,
                                    hour = prefs.reminderHour,
                                    minute = prefs.reminderMinute,
                                )
                            }
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    if (enable) "Offline shift reminders enabled." else "Shift reminders disabled.",
                                )
                            }
                        },
                        onChangeReminderTime = { hour, minute ->
                            val enabled = uiState.preferences.remindersEnabled
                            viewModel.onUpdateReminderSettings(
                                enabled = enabled,
                                hour = hour,
                                minute = minute,
                            ) {
                                ReminderScheduler.syncSchedule(
                                    context = this@MainActivity,
                                    enabled = enabled,
                                    hour = hour,
                                    minute = minute,
                                )
                            }
                        },
                        onExportJsonClick = {
                            showSettingsSheet = false
                            val suggestedName = "postal-shift-backup-${LocalDate.now()}.json"
                            exportLauncher.launch(suggestedName)
                        },
                        onImportJsonClick = {
                            showSettingsSheet = false
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                    )
                }
            }
        }
    }
}
