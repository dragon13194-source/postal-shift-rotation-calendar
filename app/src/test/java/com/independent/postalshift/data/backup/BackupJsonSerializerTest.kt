package com.independent.postalshift.data.backup

import com.independent.postalshift.data.preferences.UserPreferences
import com.independent.postalshift.domain.NsColorGroup
import com.independent.postalshift.domain.ShiftEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupJsonSerializerTest {

    @Test
    fun `round-trips preferences and shift entries cleanly`() {
        val prefs = UserPreferences(
            selectedColorGroup = NsColorGroup.BLUE,
            showAllGroupIndicators = false,
            rotationAnchorSaturday = LocalDate.of(2025, 1, 4),
            payPeriodAnchorStart = LocalDate.of(2024, 12, 14),
            remindersEnabled = true,
            reminderHour = 20,
            reminderMinute = 15,
        )
        val entries = listOf(
            ShiftEntry(
                date = LocalDate.of(2026, 6, 15),
                startTimeMinutes = 450,
                endTimeMinutes = 1080,
                unpaidMealMinutes = 30,
                regularHours = 8.0,
                overtimeHours = 2.0,
                penaltyOvertimeHours = 0.0,
                annualLeaveHours = 0.0,
                sickLeaveHours = 0.0,
                notes = "Heavy parcel volume on Route 12",
                updatedAtEpochMillis = 1781500000000L,
            ),
            ShiftEntry(
                date = LocalDate.of(2026, 6, 16),
                annualLeaveHours = 8.0,
                notes = "Approved AL",
                updatedAtEpochMillis = 1781600000000L,
            ),
        )

        val encoded = BackupJsonSerializer.encode(prefs, entries, exportedAtEpochMillis = 1781700000000L)
        assertTrue(encoded.contains("\"schemaVersion\": 1"))
        assertTrue(encoded.contains("\"selectedColorGroup\": \"BLUE\""))

        val restored = BackupJsonSerializer.decode(encoded)
        assertEquals(prefs, restored.preferences)
        assertEquals(entries, restored.entries)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects unsupported future schema version`() {
        val futureJson = """
            {
              "schemaVersion": 99,
              "exportedAtEpochMillis": 0,
              "preferences": {
                "selectedColorGroup": "BLACK",
                "rotationAnchorDate": "2025-01-04",
                "payPeriodAnchorDate": "2024-12-14"
              },
              "entries": []
            }
        """.trimIndent()
        BackupJsonSerializer.decode(futureJson)
    }
}
