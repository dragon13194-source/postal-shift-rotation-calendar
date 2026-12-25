package com.independent.postalshift.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DayRotationInfo(
    val date: LocalDate,
    val rotatingGroupForDate: NsColorGroup?,
    val isSelectedGroupNsDay: Boolean,
    val isFixedSundayOff: Boolean,
    val isSelectedGroupRotatingNsDay: Boolean,
    val isLongWeekendDay: Boolean,
    val cycleWeekNumber: Int,
)

/**
 * Pure 6-week rotating Non-Scheduled (NS) day engine.
 *
 * Postal workweeks run Saturday through Friday:
 * - Sunday is always a fixed NS day for all 6 groups.
 * - Each group's rotating NS day advances one weekday each postal week:
 *   Week 1: Mon -> Week 2: Tue -> Week 3: Wed -> Week 4: Thu -> Week 5: Fri -> Week 6: Sat.
 * - Because Week 5 ends on Friday (off) and Week 6 begins on Saturday (off) followed by Sunday (off),
 *   every 6-week cycle concludes with a 3-day Fri-Sat-Sun long weekend.
 */
class RotationScheduleEngine(
    val anchorSaturday: LocalDate = DEFAULT_ANCHOR_SATURDAY,
) {
    init {
        require(anchorSaturday.dayOfWeek == DayOfWeek.SATURDAY) {
            "Rotation anchor date must be a Saturday, got $anchorSaturday (${anchorSaturday.dayOfWeek})"
        }
    }

    /**
     * Returns the Saturday that starts the postal workweek containing [date].
     */
    fun postalWeekStart(date: LocalDate): LocalDate {
        val daysSinceSaturday = when (date.dayOfWeek) {
            DayOfWeek.SATURDAY -> 0L
            DayOfWeek.SUNDAY -> 1L
            DayOfWeek.MONDAY -> 2L
            DayOfWeek.TUESDAY -> 3L
            DayOfWeek.WEDNESDAY -> 4L
            DayOfWeek.THURSDAY -> 5L
            DayOfWeek.FRIDAY -> 6L
        }
        return date.minusDays(daysSinceSaturday)
    }

    /**
     * Zero-based signed postal week index relative to [anchorSaturday].
     * Handles both dates on/after the anchor and historical dates before it.
     */
    fun postalWeekIndex(date: LocalDate): Long {
        val daysBetween = ChronoUnit.DAYS.between(anchorSaturday, date)
        return Math.floorDiv(daysBetween, DAYS_PER_WEEK)
    }

    /**
     * Zero-based position (0..5) within the 6-week rotation cycle for [group] on [date]:
     * 0 = Mon off, 1 = Tue off, 2 = Wed off, 3 = Thu off, 4 = Fri off, 5 = Sat off.
     */
    fun cycleWeekIndex(
        date: LocalDate,
        group: NsColorGroup,
    ): Int {
        val weekIdx = postalWeekIndex(date)
        return Math.floorMod(weekIdx + group.cycleOffset.toLong(), CYCLE_LENGTH_WEEKS).toInt()
    }

    /**
     * Returns the rotating weekday (Monday..Saturday) that [group] has off during the postal week of [date].
     */
    fun rotatingNsDayForWeek(
        date: LocalDate,
        group: NsColorGroup,
    ): DayOfWeek = CYCLE_ROTATION_DAYS[cycleWeekIndex(date, group)]

    /**
     * Returns which color group has [date] as its rotating NS day, or null on Sunday (all groups off).
     */
    fun rotatingGroupForDate(date: LocalDate): NsColorGroup? {
        if (date.dayOfWeek == DayOfWeek.SUNDAY) return null
        val dayIndex = dayOfWeekToCycleIndex(date.dayOfWeek)
        val weekIdx = postalWeekIndex(date)
        val offset = Math.floorMod(dayIndex.toLong() - weekIdx, CYCLE_LENGTH_WEEKS).toInt()
        return NsColorGroup.fromCycleOffset(offset)
    }

    fun isFixedSundayOff(date: LocalDate): Boolean = date.dayOfWeek == DayOfWeek.SUNDAY

    fun isRotatingNsDay(
        date: LocalDate,
        group: NsColorGroup,
    ): Boolean = date.dayOfWeek != DayOfWeek.SUNDAY && date.dayOfWeek == rotatingNsDayForWeek(date, group)

    fun isNsDay(
        date: LocalDate,
        group: NsColorGroup,
    ): Boolean = isFixedSundayOff(date) || isRotatingNsDay(date, group)

    /**
     * Returns true if [date] is part of the 3-day Fri-Sat-Sun long weekend for [group].
     */
    fun isLongWeekendDay(
        date: LocalDate,
        group: NsColorGroup,
    ): Boolean {
        val cycleIdx = cycleWeekIndex(date, group)
        return (cycleIdx == FRIDAY_CYCLE_INDEX && date.dayOfWeek == DayOfWeek.FRIDAY) ||
            (cycleIdx == SATURDAY_CYCLE_INDEX && date.dayOfWeek == DayOfWeek.SATURDAY) ||
            (cycleIdx == SATURDAY_CYCLE_INDEX && date.dayOfWeek == DayOfWeek.SUNDAY)
    }

    fun dayScheduleInfo(
        date: LocalDate,
        selectedGroup: NsColorGroup,
    ): DayRotationInfo {
        val rotatingGroup = rotatingGroupForDate(date)
        val isSunday = isFixedSundayOff(date)
        val isSelectedRotating = rotatingGroup == selectedGroup
        return DayRotationInfo(
            date = date,
            rotatingGroupForDate = rotatingGroup,
            isSelectedGroupNsDay = isSunday || isSelectedRotating,
            isFixedSundayOff = isSunday,
            isSelectedGroupRotatingNsDay = isSelectedRotating,
            isLongWeekendDay = isLongWeekendDay(date, selectedGroup),
            cycleWeekNumber = cycleWeekIndex(date, selectedGroup) + 1,
        )
    }

    private fun dayOfWeekToCycleIndex(dayOfWeek: DayOfWeek): Int = when (dayOfWeek) {
        DayOfWeek.MONDAY -> 0
        DayOfWeek.TUESDAY -> 1
        DayOfWeek.WEDNESDAY -> 2
        DayOfWeek.THURSDAY -> 3
        DayOfWeek.FRIDAY -> 4
        DayOfWeek.SATURDAY -> 5
        DayOfWeek.SUNDAY -> error("Sunday is a fixed NS day and has no rotating cycle index")
    }

    companion object {
        const val DAYS_PER_WEEK: Long = 7L
        const val CYCLE_LENGTH_WEEKS: Long = 6L
        private const val FRIDAY_CYCLE_INDEX: Int = 4
        private const val SATURDAY_CYCLE_INDEX: Int = 5

        /**
         * Default Saturday anchor where Week 0 has Black = Mon, Yellow = Tue, Blue = Wed,
         * Green = Thu, Orange = Fri, Brown = Sat.
         */
        val DEFAULT_ANCHOR_SATURDAY: LocalDate = LocalDate.of(2025, 1, 4)

        private val CYCLE_ROTATION_DAYS = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
        )
    }
}
