package com.independent.postalshift.worker

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderSchedulerTest {

    @Test
    fun `schedules same day when target time is in the future`() {
        val now = LocalDateTime.of(2026, 5, 10, 14, 30, 0)
        val delayMillis = ReminderScheduler.computeNextDelayMillis(now, targetHour = 19, targetMinute = 0)
        assertEquals(Duration.ofHours(4).plusMinutes(30).toMillis(), delayMillis)
    }

    @Test
    fun `schedules next day when target time has already passed or equals now`() {
        val after = LocalDateTime.of(2026, 5, 10, 21, 15, 0)
        val delayAfter = ReminderScheduler.computeNextDelayMillis(after, targetHour = 19, targetMinute = 0)
        assertEquals(Duration.ofHours(21).plusMinutes(45).toMillis(), delayAfter)

        val exact = LocalDateTime.of(2026, 5, 10, 19, 0, 0)
        val delayExact = ReminderScheduler.computeNextDelayMillis(exact, targetHour = 19, targetMinute = 0)
        assertEquals(Duration.ofHours(24).toMillis(), delayExact)
    }
}
