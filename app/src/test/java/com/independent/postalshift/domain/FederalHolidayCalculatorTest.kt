package com.independent.postalshift.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FederalHolidayCalculatorTest {

    @Test
    fun `computes all 11 federal holidays in 2025`() {
        val holidays2025 = FederalHolidayCalculator.holidaysForYear(2025)
        assertEquals(11, holidays2025.size)
        assertEquals("New Year's Day", holidays2025[LocalDate.of(2025, 1, 1)]?.name)
        assertEquals("Martin Luther King Jr. Day", holidays2025[LocalDate.of(2025, 1, 20)]?.name)
        assertEquals("Presidents' Day", holidays2025[LocalDate.of(2025, 2, 17)]?.name)
        assertEquals("Memorial Day", holidays2025[LocalDate.of(2025, 5, 26)]?.name)
        assertEquals("Juneteenth", holidays2025[LocalDate.of(2025, 6, 19)]?.name)
        assertEquals("Independence Day", holidays2025[LocalDate.of(2025, 7, 4)]?.name)
        assertEquals("Labor Day", holidays2025[LocalDate.of(2025, 9, 1)]?.name)
        assertEquals("Columbus Day", holidays2025[LocalDate.of(2025, 10, 13)]?.name)
        assertEquals("Veterans Day", holidays2025[LocalDate.of(2025, 11, 11)]?.name)
        assertEquals("Thanksgiving Day", holidays2025[LocalDate.of(2025, 11, 27)]?.name)
        assertEquals("Christmas Day", holidays2025[LocalDate.of(2025, 12, 25)]?.name)
    }

    @Test
    fun `applies Saturday observed Friday and Sunday observed Monday shifts`() {
        // July 4, 2026 is Saturday -> observed Friday July 3, 2026
        val july3_2026 = FederalHolidayCalculator.holidayOn(LocalDate.of(2026, 7, 3))
        assertNotNull(july3_2026)
        assertTrue(july3_2026!!.isObservedShift)
        assertEquals("Independence Day (Observed)", july3_2026.name)
        assertNull(FederalHolidayCalculator.holidayOn(LocalDate.of(2026, 7, 4)))

        // Jan 1, 2023 is Sunday -> observed Monday Jan 2, 2023
        val jan2_2023 = FederalHolidayCalculator.holidayOn(LocalDate.of(2023, 1, 2))
        assertNotNull(jan2_2023)
        assertTrue(jan2_2023!!.isObservedShift)
        assertEquals("New Year's Day (Observed)", jan2_2023.name)
    }

    @Test
    fun `handles New Year Day Saturday carry-back onto December 31 of previous year`() {
        // Jan 1, 2028 is Saturday -> observed Friday Dec 31, 2027
        val dec31_2027 = FederalHolidayCalculator.holidayOn(LocalDate.of(2027, 12, 31))
        assertNotNull(dec31_2027)
        assertTrue(dec31_2027!!.isObservedShift)
        assertEquals("New Year's Day (Observed)", dec31_2027.name)
    }
}
