package com.independent.postalshift.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PayPeriod(
    val payYear: Int,
    val periodNumber: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val payday: LocalDate,
) {
    val week1Start: LocalDate get() = startDate
    val week1End: LocalDate get() = startDate.plusDays(6)
    val week2Start: LocalDate get() = startDate.plusDays(7)
    val week2End: LocalDate get() = endDate

    val formattedCode: String get() = "PP %02d · %d".format(periodNumber, payYear)

    fun contains(date: LocalDate): Boolean = !date.isBefore(startDate) && !date.isAfter(endDate)

    /**
     * Returns 1 for Week 1 (Sat..Fri) or 2 for Week 2 (Sat..Fri) within this pay period.
     */
    fun weekNumberOf(date: LocalDate): Int {
        require(contains(date)) { "Date $date is outside pay period $startDate..$endDate" }
        val offset = ChronoUnit.DAYS.between(startDate, date)
        return if (offset < 7L) 1 else 2
    }
}

/**
 * Bi-weekly Saturday-to-Friday pay-period tracker.
 *
 * - Each pay period spans exactly 14 days: Saturday (startDate) through Friday (endDate = startDate + 13).
 * - Payday falls on the Friday one week after the pay period closes (endDate + 7 days, every other Friday).
 * - Pay year is determined by the calendar year of the payday; supports both 26-period and 27-period years
 *   and leap years deterministically.
 */
class PayPeriodEngine(
    val anchorPayPeriodStart: LocalDate = DEFAULT_ANCHOR_PAY_PERIOD_START,
) {
    init {
        require(anchorPayPeriodStart.dayOfWeek == DayOfWeek.SATURDAY) {
            "Pay period anchor start must be a Saturday, got $anchorPayPeriodStart (${anchorPayPeriodStart.dayOfWeek})"
        }
    }

    private val anchorPayday: LocalDate = anchorPayPeriodStart.plusDays(PAYDAY_OFFSET_FROM_START)

    fun payPeriodForDate(date: LocalDate): PayPeriod {
        val daysFromAnchor = ChronoUnit.DAYS.between(anchorPayPeriodStart, date)
        val periodOffset = Math.floorDiv(daysFromAnchor, DAYS_PER_PAY_PERIOD)
        val startDate = anchorPayPeriodStart.plusDays(periodOffset * DAYS_PER_PAY_PERIOD)
        val endDate = startDate.plusDays(DAYS_PER_PAY_PERIOD - 1L)
        val payday = startDate.plusDays(PAYDAY_OFFSET_FROM_START)

        val payYear = payday.year
        val jan1 = LocalDate.of(payYear, 1, 1)
        val daysSinceJan1 = ChronoUnit.DAYS.between(jan1, payday)
        val firstPaydayDayOffset = Math.floorMod(daysSinceJan1, DAYS_PER_PAY_PERIOD)
        val firstPaydayOfYear = jan1.plusDays(firstPaydayDayOffset)
        val periodNumber = (ChronoUnit.DAYS.between(firstPaydayOfYear, payday) / DAYS_PER_PAY_PERIOD).toInt() + 1

        return PayPeriod(
            payYear = payYear,
            periodNumber = periodNumber,
            startDate = startDate,
            endDate = endDate,
            payday = payday,
        )
    }

    fun isPayday(date: LocalDate): Boolean {
        val daysFromAnchorPayday = ChronoUnit.DAYS.between(anchorPayday, date)
        return Math.floorMod(daysFromAnchorPayday, DAYS_PER_PAY_PERIOD) == 0L
    }

    fun payPeriodPaidOn(date: LocalDate): PayPeriod? {
        if (!isPayday(date)) return null
        return payPeriodForDate(date.minusDays(7L))
    }

    fun previousPayPeriod(period: PayPeriod): PayPeriod =
        payPeriodForDate(period.startDate.minusDays(DAYS_PER_PAY_PERIOD))

    fun nextPayPeriod(period: PayPeriod): PayPeriod =
        payPeriodForDate(period.startDate.plusDays(DAYS_PER_PAY_PERIOD))

    companion object {
        const val DAYS_PER_PAY_PERIOD: Long = 14L
        private const val PAYDAY_OFFSET_FROM_START: Long = 20L // 13 days to period end Friday + 7 days to payday Friday

        /**
         * Default PP 01 2025 start: Saturday Dec 14, 2024 -> Friday Dec 27, 2024 (Payday: Friday Jan 3, 2025).
         */
        val DEFAULT_ANCHOR_PAY_PERIOD_START: LocalDate = LocalDate.of(2024, 12, 14)
    }
}
