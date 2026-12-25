package com.independent.postalshift.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RotationScheduleEngineTest {

    private val engine = RotationScheduleEngine(
        anchorSaturday = LocalDate.of(2025, 1, 4), // Saturday
    )

    @Test(expected = IllegalArgumentException::class)
    fun `rejects non-Saturday anchor`() {
        RotationScheduleEngine(anchorSaturday = LocalDate.of(2025, 1, 5))
    }

    @Test
    fun `black group progresses Mon to Sat over 6 weeks and rolls over to Mon on week 7`() {
        val expectedDays = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY,
            DayOfWeek.MONDAY, // Week 7 rollover
            DayOfWeek.TUESDAY, // Week 8
        )

        expectedDays.forEachIndexed { weekOffset, expectedDay ->
            val weekStart = engine.anchorSaturday.plusWeeks(weekOffset.toLong())
            assertEquals(
                "Week $weekOffset rotating NS day mismatch for BLACK",
                expectedDay,
                engine.rotatingNsDayForWeek(weekStart, NsColorGroup.BLACK),
            )
            // Verify every day inside that Sat..Fri postal week reports the same rotating NS day
            for (d in 0L..6L) {
                val date = weekStart.plusDays(d)
                assertEquals(
                    expectedDay,
                    engine.rotatingNsDayForWeek(date, NsColorGroup.BLACK),
                )
            }
        }
    }

    @Test
    fun `every color group gets a Fri-Sat-Sun 3-day long weekend once every 6 weeks`() {
        val cycleStart = engine.anchorSaturday

        for (group in NsColorGroup.entries) {
            val longWeekendStarts = mutableListOf<LocalDate>()

            // Scan 12 consecutive weeks (2 complete 6-week cycles)
            for (dayOffset in 0L until (12L * 7L)) {
                val friday = cycleStart.plusDays(dayOffset)
                if (friday.dayOfWeek == DayOfWeek.FRIDAY) {
                    val saturday = friday.plusDays(1)
                    val sunday = friday.plusDays(2)

                    val threeConsecutiveOff = engine.isNsDay(friday, group) &&
                        engine.isNsDay(saturday, group) &&
                        engine.isNsDay(sunday, group)

                    if (threeConsecutiveOff) {
                        longWeekendStarts.add(friday)
                        assertTrue(engine.isLongWeekendDay(friday, group))
                        assertTrue(engine.isLongWeekendDay(saturday, group))
                        assertTrue(engine.isLongWeekendDay(sunday, group))
                        // Thursday before and Monday after must be scheduled workdays
                        assertFalse(engine.isNsDay(friday.minusDays(1), group))
                        assertFalse(engine.isNsDay(sunday.plusDays(1), group))
                    }
                }
            }

            assertEquals(
                "Group $group should have exactly 2 Fri-Sat-Sun long weekends in 12 weeks",
                2,
                longWeekendStarts.size,
            )
            assertEquals(
                "Consecutive long weekends must be exactly 42 days apart for $group",
                42L,
                java.time.temporal.ChronoUnit.DAYS.between(longWeekendStarts[0], longWeekendStarts[1]),
            )
        }
    }

    @Test
    fun `every postal week across leap years has exactly 2 NS days and 5 workdays for every group`() {
        // Span 2023-12-30 (Sat) through 2033-01-01 (covers leap years 2024, 2028, 2032)
        val startSat = LocalDate.of(2023, 12, 30)
        assertEquals(DayOfWeek.SATURDAY, startSat.dayOfWeek)

        for (weekIndex in 0L until 470L) {
            val weekStart = startSat.plusWeeks(weekIndex)
            for (group in NsColorGroup.entries) {
                val nsDays = (0L..6L).map { weekStart.plusDays(it) }.filter { engine.isNsDay(it, group) }
                assertEquals(
                    "Postal week $weekStart must have exactly 2 NS days for $group",
                    2,
                    nsDays.size,
                )
                assertTrue(
                    "Sunday must always be one of the NS days",
                    nsDays.any { it.dayOfWeek == DayOfWeek.SUNDAY },
                )
            }
        }
    }

    @Test
    fun `every non-Sunday date maps bijectively to exactly one color group`() {
        // Test across leap day 2024-02-29 and year transition 2025-12-31 -> 2026-01-01
        val testRanges = listOf(
            LocalDate.of(2024, 2, 1) to 60L,
            LocalDate.of(2025, 12, 15) to 60L,
            LocalDate.of(2028, 2, 15) to 60L,
        )

        for ((start, count) in testRanges) {
            for (i in 0L until count) {
                val date = start.plusDays(i)
                val rotatingGroup = engine.rotatingGroupForDate(date)
                if (date.dayOfWeek == DayOfWeek.SUNDAY) {
                    assertNull("Sunday should have null rotatingGroupForDate", rotatingGroup)
                    NsColorGroup.entries.forEach { group ->
                        assertTrue(engine.isNsDay(date, group))
                        assertFalse(engine.isRotatingNsDay(date, group))
                    }
                } else {
                    val matchingGroups = NsColorGroup.entries.filter { engine.isRotatingNsDay(date, it) }
                    assertEquals(1, matchingGroups.size)
                    assertEquals(matchingGroups.first(), rotatingGroup)
                }
            }
        }
    }

    @Test
    fun `leap day 2024-02-29 and 2028-02-29 maintain unbroken 6-week continuity`() {
        val feb28_2024 = LocalDate.of(2024, 2, 28) // Wednesday
        val feb29_2024 = LocalDate.of(2024, 2, 29) // Thursday
        val mar01_2024 = LocalDate.of(2024, 3, 1) // Friday
        val mar02_2024 = LocalDate.of(2024, 3, 2) // Saturday (new postal week!)

        // Feb 28, Feb 29, Mar 1 all belong to postal week starting Saturday 2024-02-24
        assertEquals(LocalDate.of(2024, 2, 24), engine.postalWeekStart(feb28_2024))
        assertEquals(LocalDate.of(2024, 2, 24), engine.postalWeekStart(feb29_2024))
        assertEquals(LocalDate.of(2024, 2, 24), engine.postalWeekStart(mar01_2024))
        assertEquals(LocalDate.of(2024, 3, 2), engine.postalWeekStart(mar02_2024))

        // Postal week index increments by exactly 1 on Saturday Mar 2, 2024
        assertEquals(
            engine.postalWeekIndex(feb29_2024) + 1L,
            engine.postalWeekIndex(mar02_2024),
        )

        // Same continuity check for 2028 leap day (Tuesday 2028-02-29)
        val feb29_2028 = LocalDate.of(2028, 2, 29)
        val mar04_2028 = LocalDate.of(2028, 3, 4) // Next Saturday
        assertEquals(LocalDate.of(2028, 2, 26), engine.postalWeekStart(feb29_2028))
        assertEquals(engine.postalWeekIndex(feb29_2028) + 1L, engine.postalWeekIndex(mar04_2028))
    }
}
