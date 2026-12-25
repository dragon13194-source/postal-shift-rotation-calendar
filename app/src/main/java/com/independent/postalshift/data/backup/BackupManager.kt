package com.independent.postalshift.data.backup

import android.content.Context
import android.net.Uri
import com.independent.postalshift.data.local.ShiftEntryDao
import com.independent.postalshift.data.local.ShiftEntryEntity
import com.independent.postalshift.data.preferences.UserPreferencesRepository
import com.independent.postalshift.worker.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface BackupOperationResult {
    data class ExportSuccess(val entryCount: Int) : BackupOperationResult
    data class ImportSuccess(val entryCount: Int) : BackupOperationResult
    data class Failure(val message: String) : BackupOperationResult
}

/**
 * Performs 100% local JSON export and restore using Android's Storage Access Framework (SAF) URIs.
 * Requires zero storage or network permissions.
 */
class BackupManager(
    private val context: Context,
    private val shiftEntryDao: ShiftEntryDao,
    private val preferencesRepository: UserPreferencesRepository,
) {

    suspend fun exportToUri(uri: Uri): BackupOperationResult = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = preferencesRepository.getCurrentPreferences()
            val entries = shiftEntryDao.getAllEntries().map { it.toDomain() }
            val json = BackupJsonSerializer.encode(
                preferences = prefs,
                entries = entries,
            )

            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: error("Could not open selected destination file for writing.")

            outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(json)
            }
            BackupOperationResult.ExportSuccess(entryCount = entries.size)
        }.getOrElse { error ->
            BackupOperationResult.Failure(
                message = error.localizedMessage ?: "Failed to export local backup.",
            )
        }
    }

    suspend fun importFromUri(uri: Uri): BackupOperationResult = withContext(Dispatchers.IO) {
        runCatching {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Could not open selected backup file for reading.")

            val rawJson = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val restored = BackupJsonSerializer.decode(rawJson)

            shiftEntryDao.replaceAllEntries(
                restored.entries.map(ShiftEntryEntity::fromDomain),
            )
            preferencesRepository.restorePreferences(restored.preferences)
            ReminderScheduler.syncSchedule(
                context = context,
                enabled = restored.preferences.remindersEnabled,
                hour = restored.preferences.reminderHour,
                minute = restored.preferences.reminderMinute,
            )
            BackupOperationResult.ImportSuccess(entryCount = restored.entries.size)
        }.getOrElse { error ->
            BackupOperationResult.Failure(
                message = error.localizedMessage ?: "Invalid or unreadable backup JSON file.",
            )
        }
    }
}
