package com.independent.postalshift.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.independent.postalshift.domain.ShiftEntry
import java.time.LocalDate

@Entity(tableName = "shift_entries")
data class ShiftEntryEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val startTimeMinutes: Int?,
    val endTimeMinutes: Int?,
    val unpaidMealMinutes: Int,
    val regularHours: Double,
    val overtimeHours: Double,
    val penaltyOvertimeHours: Double,
    val annualLeaveHours: Double,
    val sickLeaveHours: Double,
    val notes: String,
    val updatedAtEpochMillis: Long,
) {
    fun toDomain(): ShiftEntry = ShiftEntry(
        date = LocalDate.ofEpochDay(dateEpochDay),
        startTimeMinutes = startTimeMinutes,
        endTimeMinutes = endTimeMinutes,
        unpaidMealMinutes = unpaidMealMinutes,
        regularHours = regularHours,
        overtimeHours = overtimeHours,
        penaltyOvertimeHours = penaltyOvertimeHours,
        annualLeaveHours = annualLeaveHours,
        sickLeaveHours = sickLeaveHours,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

    companion object {
        fun fromDomain(entry: ShiftEntry): ShiftEntryEntity = ShiftEntryEntity(
            dateEpochDay = entry.date.toEpochDay(),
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
    }
}
