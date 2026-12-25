package com.independent.postalshift.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

data class FederalHoliday(
    val date: LocalDate,
    val name: String,
    val isObservedShift: Boolean = false,
)

/**
 * Computes all 11 U.S. Federal Postal Holidays including standard Saturday (observed Friday)
 * and Sunday (observed Monday) observance rules.
 */
object FederalHolidayCalculator {

    fun holidayOn(date: LocalDate): FederalHoliday? {
        val yearHolidays = holidaysForYear(date.year)
        return yearHolidays[date]
    }

    fun holidaysForYear(year: Int): Map<LocalDate, FederalHoliday> {
        val holidays = linkedMapOf<LocalDate, FederalHoliday>()

        fun addObservedFixed(
            actualDate: LocalDate,
            baseName: String,
        ) {
            val (observedDate, shifted) = when (actualDate.dayOfWeek) {
                DayOfWeek.SATURDAY -> actualDate.minusDays(1) to true
                DayOfWeek.SUNDAY -> actualDate.plusDays(1) to true
                else -> actualDate to false
            }
            if (observedDate.year == year) {
                val displayName = if (shifted) "$baseName (Observed)" else baseName
                holidays[observedDate] = FederalHoliday(
                    date = observedDate,
                    name = displayName,
                    isObservedShift = shifted,
                )
            }
        }

        // 1. New Year's Day (Jan 1)
        addObservedFixed(LocalDate.of(year, Month.JANUARY, 1), "New Year's Day")

        // 2. Martin Luther King Jr. Day (3rd Monday in January)
        val mlk = LocalDate.of(year, Month.JANUARY, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.MONDAY))
        holidays[mlk] = FederalHoliday(mlk, "Martin Luther King Jr. Day")

        // 3. Washington's Birthday / Presidents' Day (3rd Monday in February)
        val presidents = LocalDate.of(year, Month.FEBRUARY, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.MONDAY))
        holidays[presidents] = FederalHoliday(presidents, "Presidents' Day")

        // 4. Memorial Day (Last Monday in May)
        val memorial = LocalDate.of(year, Month.MAY, 1)
            .with(TemporalAdjusters.lastInMonth(DayOfWeek.MONDAY))
        holidays[memorial] = FederalHoliday(memorial, "Memorial Day")

        // 5. Juneteenth National Independence Day (June 19)
        addObservedFixed(LocalDate.of(year, Month.JUNE, 19), "Juneteenth")

        // 6. Independence Day (July 4)
        addObservedFixed(LocalDate.of(year, Month.JULY, 4), "Independence Day")

        // 7. Labor Day (1st Monday in September)
        val labor = LocalDate.of(year, Month.SEPTEMBER, 1)
            .with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY))
        holidays[labor] = FederalHoliday(labor, "Labor Day")

        // 8. Columbus Day / Indigenous Peoples' Day (2nd Monday in October)
        val columbus = LocalDate.of(year, Month.OCTOBER, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY))
        holidays[columbus] = FederalHoliday(columbus, "Columbus Day")

        // 9. Veterans Day (November 11)
        addObservedFixed(LocalDate.of(year, Month.NOVEMBER, 11), "Veterans Day")

        // 10. Thanksgiving Day (4th Thursday in November)
        val thanksgiving = LocalDate.of(year, Month.NOVEMBER, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.THURSDAY))
        holidays[thanksgiving] = FederalHoliday(thanksgiving, "Thanksgiving Day")

        // 11. Christmas Day (December 25)
        addObservedFixed(LocalDate.of(year, Month.DECEMBER, 25), "Christmas Day")

        // Edge case: Next year's New Year's Day falling on Saturday is observed on Dec 31 of this year
        addObservedFixed(LocalDate.of(year + 1, Month.JANUARY, 1), "New Year's Day")

        return holidays
    }
}
