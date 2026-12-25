package com.independent.postalshift.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PayPeriodEngineTest {

    private val engine = PayPeriodEngine(
        anchorPayPeriodStart = LocalDate.of(2024, 12, 14), // Saturday, PP 01 2025
    )

    @Test(expected = IllegalArgumentException::class)
    fun `rejects non-Saturday pay period anchor`() {
        PayPeriodEngine(anchorPayPeriodStart = LocalDate.of(2024, 12, 15))
    }

    @Test
    fun `every pay period is strictly Saturday to Friday for 14 days with Friday payday`() {
        var current = engine.payPeriodForDate(LocalDate.of(2024, 1, 1))
        repeat(150) {
            assertEquals(DayOfWeek.SATURDAY, current.startDate.dayOfWeek)
            assertEquals(DayOfWeek.FRIDAY, current.endDate.dayOfWeek)
            assertEquals(current.startDate.plusDays(13), current.endDate)
            assertEquals(DayOfWeek.FRIDAY, current.payday.dayOfWeek)
            assertEquals(current.endDate.plusDays(7), current.payday)
            assertTrue(engine.isPayday(current.payday))
            assertEquals(current, engine.payPeriodPaidOn(current.payday))

            // Adjacent pay periods touch seamlessly without overlap or gap
            val next = engine.nextPayPeriod(current)
            assertEquals(current.endDate.plusDays(1), next.startDate)
            assertEquals(current, engine.previousPayPeriod(next))
            current = next
        }
    }

    @Test
    fun `pay period boundaries transition cleanly from Friday to Saturday`() {
        val fridayEnd = LocalDate.of(2024, 12, 27)
        val saturdayNextStart = LocalDate.of(2024, 12, 28)

        val pp1 = engine.payPeriodForDate(fridayEnd)
        val pp2 = engine.payPeriodForDate(saturdayNextStart)

        assertEquals(2025, pp1.payYear)
        assertEquals(1, pp1.periodNumber)
        assertEquals(LocalDate.of(2024, 12, 14), pp1.startDate)
        assertEquals(LocalDate.of(2024, 12, 27), pp1.endDate)
        assertEquals(LocalDate.of(2025, 1, 3), pp1.payday)

        assertEquals(2025, pp2.payYear)
        assertEquals(2, pp2.periodNumber)
        assertEquals(LocalDate.of(2024, 12, 28), pp2.startDate)
        assertEquals(LocalDate.of(2025, 1, 10), pp2.endDate)
        assertEquals(LocalDate.of(2025, 1, 17), pp2.payday)
    }

    @Test
    fun `handles 26-period years and 27-period pay year 2027 accurately`() {
        // 2025 has 26 pay periods (Jan 3 .. Dec 19)
        val pp26_2025 = engine.payPeriodForDate(LocalDate.of(2025, 12, 12))
        assertEquals(2025, pp26_2025.payYear)
        assertEquals(26, pp26_2025.periodNumber)
        assertEquals(LocalDate.of(2025, 12, 19), pp26_2025.payday)

        // 2026 starts PP 01 on Dec 13, 2025 -> paid Jan 2, 2026
        val pp01_2026 = engine.nextPayPeriod(pp26_2025)
        assertEquals(2026, pp01_2026.payYear)
        assertEquals(1, pp01_2026.periodNumber)
        assertEquals(LocalDate.of(2026, 1, 2), pp01_2026.payday)

        // 2027 has 27 pay periods (paid Jan 1, 2027 through Dec 31, 2027)
        val pp01_2027 = engine.payPeriodPaidOn(LocalDate.of(2027, 1, 1))
        assertNotNull(pp01_2027)
        assertEquals(2027, pp01_2027!!.payYear)
        assertEquals(1, pp01_2027.periodNumber)

        val pp27_2027 = engine.payPeriodPaidOn(LocalDate.of(2027, 12, 31))
        assertNotNull(pp27_2027)
        assertEquals(2027, pp27_2027!!.payYear)
        assertEquals(27, pp27_2027.periodNumber)

        val pp01_2028 = engine.nextPayPeriod(pp27_2027)
        assertEquals(2028, pp01_2028.payYear)
        assertEquals(1, pp01_2028.periodNumber)
        assertEquals(LocalDate.of(2028, 1, 14), pp01_2028.payday)
    }

    @Test
    fun `handles leap year 2024 and 2028 pay periods without drift`() {
        val leap2024 = LocalDate.of(2024, 2, 29) // Thursday
        val pp2024 = engine.payPeriodForDate(leap2024)
        assertEquals(LocalDate.of(2024, 2, 24), pp2024.startDate)
        assertEquals(LocalDate.of(2024, 3, 8), pp2024.endDate)
        assertEquals(1, pp2024.weekNumberOf(leap2024))

        val leap2028 = LocalDate.of(2028, 2, 29) // Tuesday
        val pp2028 = engine.payPeriodForDate(leap2028)
        assertEquals(DayOfWeek.SATURDAY, pp2028.startDate.dayOfWeek)
        assertEquals(DayOfWeek.FRIDAY, pp2028.endDate.dayOfWeek)
        assertTrue(pp2028.contains(leap2028))
        assertEquals(2, pp2028.weekNumberOf(leap2028))
    }

    @Test
    fun `weekNumberOf distinguishes week 1 and week 2 and non-payday returns null`() {
        val period = engine.payPeriodForDate(LocalDate.of(2026, 5, 10))
        for (i in 0L..6L) {
            assertEquals(1, period.weekNumberOf(period.startDate.plusDays(i)))
        }
        for (i in 7L..13L) {
            assertEquals(2, period.weekNumberOf(period.startDate.plusDays(i)))
        }

        // Non-payday Friday (middle Friday of a pay period vs end Friday)
        assertFalse(engine.isPayday(period.endDate))
        assertNull(engine.payPeriodPaidOn(period.endDate))
    }
}
