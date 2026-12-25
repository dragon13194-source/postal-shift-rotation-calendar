package com.independent.postalshift.data.backup

import com.independent.postalshift.data.preferences.UserPreferences
import com.independent.postalshift.domain.NsColorGroup
import com.independent.postalshift.domain.PayPeriodEngine
import com.independent.postalshift.domain.RotationScheduleEngine
import com.independent.postalshift.domain.ShiftEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate

@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appId: String = "com.independent.postalshift",
    val exportedAtEpochMillis: Long,
    val preferences: BackupPreferences,
    val entries: List<BackupShiftEntry>,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupPreferences(
    val selectedColorGroup: String,
    val showAllGroupIndicators: Boolean = true,
    val rotationAnchorDate: String,
    val payPeriodAnchorDate: String,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val defaultShiftStartMinutes: Int = 450,
    val defaultShiftEndMinutes: Int = 960,
)

@Serializable
data class BackupShiftEntry(
    val date: String,
    val startTimeMinutes: Int? = null,
    val endTimeMinutes: Int? = null,
    val unpaidMealMinutes: Int = 30,
    val regularHours: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val penaltyOvertimeHours: Double = 0.0,
    val annualLeaveHours: Double = 0.0,
    val sickLeaveHours: Double = 0.0,
    val notes: String = "",
    val updatedAtEpochMillis: Long = 0L,
)

data class RestoredBackupData(
    val preferences: UserPreferences,
    val entries: List<ShiftEntry>,
)

object BackupJsonSerializer {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        preferences: UserPreferences,
        entries: List<ShiftEntry>,
        exportedAtEpochMillis: Long = System.currentTimeMillis(),
    ): String {
        val payload = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = exportedAtEpochMillis,
            preferences = BackupPreferences(
                selectedColorGroup = preferences.selectedColorGroup.name,
                showAllGroupIndicators = preferences.showAllGroupIndicators,
                rotationAnchorDate = preferences.rotationAnchorSaturday.toString(),
                payPeriodAnchorDate = preferences.payPeriodAnchorStart.toString(),
                remindersEnabled = preferences.remindersEnabled,
                reminderHour = preferences.reminderHour,
                reminderMinute = preferences.reminderMinute,
                defaultShiftStartMinutes = preferences.defaultShiftStartMinutes,
                defaultShiftEndMinutes = preferences.defaultShiftEndMinutes,
            ),
            entries = entries
                .sortedBy { it.date }
                .map { entry ->
                    BackupShiftEntry(
                        date = entry.date.toString(),
                        startTimeMinutes = entry.startTimeMinutes,
                        endTimeMinutes = entry.endTimeMinutes,
                        unpaidMealMinutes = entry.unpaidMealMinutes,
                        regularHours = entry.regularHours,
                        overtimeHours = entry.overtimeHours,
                        penaltyOvertimeHours = entry.penaltyOvertimeHours,
                        annualLeaveHours = entry.annualLeaveHours,
                        sickLeaveHours = entry.sickLeaveHours,
                        notes = entry.notes,
                        updatedAtEpochMillis = entry.updatedAtEpochMillis,
                    )
                },
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): RestoredBackupData {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        require(payload.schemaVersion in 1..BackupPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${payload.schemaVersion}"
        }

        val parsedRotationAnchor = runCatching { LocalDate.parse(payload.preferences.rotationAnchorDate) }
            .getOrNull()
            ?.takeIf { it.dayOfWeek == DayOfWeek.SATURDAY }
            ?: RotationScheduleEngine.DEFAULT_ANCHOR_SATURDAY

        val parsedPayAnchor = runCatching { LocalDate.parse(payload.preferences.payPeriodAnchorDate) }
            .getOrNull()
            ?.takeIf { it.dayOfWeek == DayOfWeek.SATURDAY }
            ?: PayPeriodEngine.DEFAULT_ANCHOR_PAY_PERIOD_START

        val restoredPrefs = UserPreferences(
            selectedColorGroup = NsColorGroup.fromNameOrDefault(payload.preferences.selectedColorGroup),
            showAllGroupIndicators = payload.preferences.showAllGroupIndicators,
            rotationAnchorSaturday = parsedRotationAnchor,
            payPeriodAnchorStart = parsedPayAnchor,
            remindersEnabled = payload.preferences.remindersEnabled,
            reminderHour = payload.preferences.reminderHour.coerceIn(0, 23),
            reminderMinute = payload.preferences.reminderMinute.coerceIn(0, 59),
            defaultShiftStartMinutes = payload.preferences.defaultShiftStartMinutes.coerceIn(0, 1439),
            defaultShiftEndMinutes = payload.preferences.defaultShiftEndMinutes.coerceIn(0, 1439),
        )

        val restoredEntries = payload.entries.map { item ->
            ShiftEntry(
                date = LocalDate.parse(item.date),
                startTimeMinutes = item.startTimeMinutes?.coerceIn(0, 1439),
                endTimeMinutes = item.endTimeMinutes?.coerceIn(0, 1439),
                unpaidMealMinutes = item.unpaidMealMinutes.coerceIn(0, 240),
                regularHours = item.regularHours.coerceAtLeast(0.0),
                overtimeHours = item.overtimeHours.coerceAtLeast(0.0),
                penaltyOvertimeHours = item.penaltyOvertimeHours.coerceAtLeast(0.0),
                annualLeaveHours = item.annualLeaveHours.coerceAtLeast(0.0),
                sickLeaveHours = item.sickLeaveHours.coerceAtLeast(0.0),
                notes = item.notes,
                updatedAtEpochMillis = item.updatedAtEpochMillis,
            )
        }

        return RestoredBackupData(
            preferences = restoredPrefs,
            entries = restoredEntries,
        )
    }
}
