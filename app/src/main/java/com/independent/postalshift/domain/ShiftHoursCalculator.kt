package com.independent.postalshift.domain

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

data class ShiftEntry(
    val date: LocalDate,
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
) {
    val totalWorkedHours: Double
        get() = ShiftHoursCalculator.roundHundredths(regularHours + overtimeHours + penaltyOvertimeHours)

    val totalLeaveHours: Double
        get() = ShiftHoursCalculator.roundHundredths(annualLeaveHours + sickLeaveHours)

    val totalPaidHours: Double
        get() = ShiftHoursCalculator.roundHundredths(totalWorkedHours + totalLeaveHours)

    val hasAnyData: Boolean
        get() = startTimeMinutes != null ||
            endTimeMinutes != null ||
            regularHours > 0.0 ||
            overtimeHours > 0.0 ||
            penaltyOvertimeHours > 0.0 ||
            annualLeaveHours > 0.0 ||
            sickLeaveHours > 0.0 ||
            notes.isNotBlank()
}

data class WorkedHoursBreakdown(
    val netHours: Double,
    val regularHours: Double,
    val overtimeHours: Double,
    val penaltyOvertimeHours: Double,
)

data class WeekHoursTotals(
    val regularHours: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val penaltyOvertimeHours: Double = 0.0,
    val annualLeaveHours: Double = 0.0,
    val sickLeaveHours: Double = 0.0,
    val loggedDays: Int = 0,
) {
    val totalWorkedHours: Double
        get() = ShiftHoursCalculator.roundHundredths(regularHours + overtimeHours + penaltyOvertimeHours)

    val totalLeaveHours: Double
        get() = ShiftHoursCalculator.roundHundredths(annualLeaveHours + sickLeaveHours)

    val totalPaidHours: Double
        get() = ShiftHoursCalculator.roundHundredths(totalWorkedHours + totalLeaveHours)
}

data class PayPeriodSummary(
    val payPeriod: PayPeriod,
    val week1: WeekHoursTotals,
    val week2: WeekHoursTotals,
) {
    val regularHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.regularHours + week2.regularHours)
    val overtimeHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.overtimeHours + week2.overtimeHours)
    val penaltyOvertimeHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.penaltyOvertimeHours + week2.penaltyOvertimeHours)
    val annualLeaveHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.annualLeaveHours + week2.annualLeaveHours)
    val sickLeaveHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.sickLeaveHours + week2.sickLeaveHours)
    val totalWorkedHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.totalWorkedHours + week2.totalWorkedHours)
    val totalLeaveHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.totalLeaveHours + week2.totalLeaveHours)
    val totalPaidHours: Double get() = ShiftHoursCalculator.roundHundredths(week1.totalPaidHours + week2.totalPaidHours)
    val loggedDays: Int get() = week1.loggedDays + week2.loggedDays
}

object ShiftHoursCalculator {

    private const val MINUTES_PER_DAY = 24 * 60
    private const val REGULAR_DAILY_CAP_HOURS = 8.0
    private const val OT_DAILY_CAP_HOURS = 10.0

    /**
     * Calculates Regular, Overtime (OT), and Penalty Overtime (POT) hours from clock start/end minutes.
     *
     * - Scheduled workday: up to 8.0h Regular, 8.0..10.0h OT, >10.0h Penalty OT.
     * - Non-Scheduled (NS) day work: up to 8.0h OT, >8.0h Penalty OT.
     * - Supports overnight shifts when [endTimeMinutes] < [startTimeMinutes].
     */
    fun calculateWorkedBreakdown(
        startTimeMinutes: Int,
        endTimeMinutes: Int,
        unpaidMealMinutes: Int = 30,
        isNsDayWork: Boolean = false,
    ): WorkedHoursBreakdown {
        val rawMinutes = if (endTimeMinutes >= startTimeMinutes) {
            endTimeMinutes - startTimeMinutes
        } else {
            (MINUTES_PER_DAY - startTimeMinutes) + endTimeMinutes
        }
        val effectiveMeal = if (rawMinutes > 360) max(0, unpaidMealMinutes) else 0
        val netMinutes = max(0, rawMinutes - effectiveMeal)
        val netHours = roundHundredths(netMinutes / 60.0)

        return if (isNsDayWork) {
            val ot = roundHundredths(min(netHours, REGULAR_DAILY_CAP_HOURS))
            val pot = roundHundredths(max(0.0, netHours - REGULAR_DAILY_CAP_HOURS))
            WorkedHoursBreakdown(
                netHours = netHours,
                regularHours = 0.0,
                overtimeHours = ot,
                penaltyOvertimeHours = pot,
            )
        } else {
            val regular = roundHundredths(min(netHours, REGULAR_DAILY_CAP_HOURS))
            val ot = roundHundredths(max(0.0, min(netHours, OT_DAILY_CAP_HOURS) - REGULAR_DAILY_CAP_HOURS))
            val pot = roundHundredths(max(0.0, netHours - OT_DAILY_CAP_HOURS))
            WorkedHoursBreakdown(
                netHours = netHours,
                regularHours = regular,
                overtimeHours = ot,
                penaltyOvertimeHours = pot,
            )
        }
    }

    fun summarizePayPeriod(
        payPeriod: PayPeriod,
        entries: List<ShiftEntry>,
    ): PayPeriodSummary {
        val inPeriod = entries.filter { payPeriod.contains(it.date) && it.hasAnyData }
        val week1Entries = inPeriod.filter { payPeriod.weekNumberOf(it.date) == 1 }
        val week2Entries = inPeriod.filter { payPeriod.weekNumberOf(it.date) == 2 }
        return PayPeriodSummary(
            payPeriod = payPeriod,
            week1 = sumWeek(week1Entries),
            week2 = sumWeek(week2Entries),
        )
    }

    private fun sumWeek(entries: List<ShiftEntry>): WeekHoursTotals = WeekHoursTotals(
        regularHours = roundHundredths(entries.sumOf { it.regularHours }),
        overtimeHours = roundHundredths(entries.sumOf { it.overtimeHours }),
        penaltyOvertimeHours = roundHundredths(entries.sumOf { it.penaltyOvertimeHours }),
        annualLeaveHours = roundHundredths(entries.sumOf { it.annualLeaveHours }),
        sickLeaveHours = roundHundredths(entries.sumOf { it.sickLeaveHours }),
        loggedDays = entries.size,
    )

    fun roundHundredths(value: Double): Double = round(value * 100.0) / 100.0

    fun formatMinutes(totalMinutes: Int): String {
        val normalized = Math.floorMod(totalMinutes, MINUTES_PER_DAY)
        val hours24 = normalized / 60
        val minutes = normalized % 60
        val period = if (hours24 < 12) "AM" else "PM"
        val hours12 = when {
            hours24 == 0 -> 12
            hours24 > 12 -> hours24 - 12
            else -> hours24
        }
        return "%d:%02d %s".format(hours12, minutes, period)
    }

    fun formatHours(hours: Double): String {
        val rounded = roundHundredths(hours)
        val formatted = "%.2f".format(rounded).trimEnd('0').trimEnd('.')
        return "${formatted}h"
    }
}
