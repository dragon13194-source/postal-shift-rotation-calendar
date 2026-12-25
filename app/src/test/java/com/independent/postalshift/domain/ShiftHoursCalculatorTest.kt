package com.independent.postalshift.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ShiftHoursCalculatorTest {

    @Test
    fun `calculates standard workday regular, overtime, and penalty overtime accurately`() {
        // 07:30 (450) to 16:00 (960) = 8.5h raw - 0.5h meal = 8.0h regular
        val standard = ShiftHoursCalculator.calculateWorkedBreakdown(450, 960, unpaidMealMinutes = 30)
        assertEquals(8.0, standard.regularHours, 0.001)
        assertEquals(0.0, standard.overtimeHours, 0.001)
        assertEquals(0.0, standard.penaltyOvertimeHours, 0.001)

        // 07:30 (450) to 18:00 (1080) = 10.5h raw - 0.5h meal = 8.0h reg + 2.0h OT
        val withOt = ShiftHoursCalculator.calculateWorkedBreakdown(450, 1080, unpaidMealMinutes = 30)
        assertEquals(8.0, withOt.regularHours, 0.001)
        assertEquals(2.0, withOt.overtimeHours, 0.001)
        assertEquals(0.0, withOt.penaltyOvertimeHours, 0.001)

        // 07:30 (450) to 19:30 (1170) = 12.0h raw - 0.5h meal = 11.5h net -> 8.0 reg + 2.0 OT + 1.5 POT
        val withPot = ShiftHoursCalculator.calculateWorkedBreakdown(450, 1170, unpaidMealMinutes = 30)
        assertEquals(8.0, withPot.regularHours, 0.001)
        assertEquals(2.0, withPot.overtimeHours, 0.001)
        assertEquals(1.5, withPot.penaltyOvertimeHours, 0.001)
    }

    @Test
    fun `calculates NS day work as OT up to 8h and Penalty OT beyond 8h`() {
        // 07:30 to 17:00 = 9.5h raw - 0.5h meal = 9.0h net -> 0 reg, 8.0 OT, 1.0 POT
        val nsWork = ShiftHoursCalculator.calculateWorkedBreakdown(
            startTimeMinutes = 450,
            endTimeMinutes = 1020,
            unpaidMealMinutes = 30,
            isNsDayWork = true,
        )
        assertEquals(0.0, nsWork.regularHours, 0.001)
        assertEquals(8.0, nsWork.overtimeHours, 0.001)
        assertEquals(1.0, nsWork.penaltyOvertimeHours, 0.001)
    }

    @Test
    fun `handles overnight shifts and short shifts without meal deduction`() {
        // 22:00 (1320) to 06:30 (390) = 8.5h raw - 0.5h meal = 8.0h regular
        val overnight = ShiftHoursCalculator.calculateWorkedBreakdown(1320, 390, unpaidMealMinutes = 30)
        assertEquals(8.0, overnight.regularHours, 0.001)

        // 08:00 (480) to 12:00 (720) = 4.0h raw (<= 6h, so no meal deduction)
        val shortShift = ShiftHoursCalculator.calculateWorkedBreakdown(480, 720, unpaidMealMinutes = 30)
        assertEquals(4.0, shortShift.regularHours, 0.001)
    }

    @Test
    fun `summarizes two-week pay period accurately across week 1 and week 2`() {
        val payEngine = PayPeriodEngine()
        val period = payEngine.payPeriodForDate(LocalDate.of(2026, 3, 15))

        val entries = listOf(
            // Week 1 entries
            ShiftEntry(date = period.startDate, regularHours = 8.0, overtimeHours = 1.5),
            ShiftEntry(date = period.startDate.plusDays(2), regularHours = 8.0, annualLeaveHours = 0.0),
            ShiftEntry(date = period.startDate.plusDays(3), annualLeaveHours = 8.0),
            // Week 2 entries
            ShiftEntry(date = period.week2Start.plusDays(2), regularHours = 8.0, overtimeHours = 2.0, penaltyOvertimeHours = 1.25),
            ShiftEntry(date = period.week2Start.plusDays(4), sickLeaveHours = 8.0),
            // Out-of-period entry (must be excluded)
            ShiftEntry(date = period.endDate.plusDays(1), regularHours = 8.0, overtimeHours = 4.0),
        )

        val summary = ShiftHoursCalculator.summarizePayPeriod(period, entries)

        assertEquals(16.0, summary.week1.regularHours, 0.001)
        assertEquals(1.5, summary.week1.overtimeHours, 0.001)
        assertEquals(8.0, summary.week1.annualLeaveHours, 0.001)
        assertEquals(3, summary.week1.loggedDays)

        assertEquals(8.0, summary.week2.regularHours, 0.001)
        assertEquals(2.0, summary.week2.overtimeHours, 0.001)
        assertEquals(1.25, summary.week2.penaltyOvertimeHours, 0.001)
        assertEquals(8.0, summary.week2.sickLeaveHours, 0.001)
        assertEquals(2, summary.week2.loggedDays)

        assertEquals(24.0, summary.regularHours, 0.001)
        assertEquals(3.5, summary.overtimeHours, 0.001)
        assertEquals(1.25, summary.penaltyOvertimeHours, 0.001)
        assertEquals(8.0, summary.annualLeaveHours, 0.001)
        assertEquals(8.0, summary.sickLeaveHours, 0.001)
        assertEquals(44.75, summary.totalPaidHours, 0.001)
        assertEquals(5, summary.loggedDays)
    }
}
