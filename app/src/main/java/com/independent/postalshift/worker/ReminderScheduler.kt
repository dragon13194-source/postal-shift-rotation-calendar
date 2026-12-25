package com.independent.postalshift.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val UNIQUE_REMINDER_WORK_NAME = "postal_shift_daily_reminder"

    /**
     * Computes delay in milliseconds from [now] until the next occurrence of [targetHour]:[targetMinute].
     * Always returns a strictly positive delay (>= 60 seconds if within the current minute) so chained
     * scheduling never double-fires on the same day.
     */
    fun computeNextDelayMillis(
        now: LocalDateTime,
        targetHour: Int,
        targetMinute: Int,
    ): Long {
        val targetTime = LocalTime.of(targetHour.coerceIn(0, 23), targetMinute.coerceIn(0, 59))
        var nextRun = now.with(targetTime).withSecond(0).withNano(0)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        return Duration.between(now, nextRun).toMillis().coerceAtLeast(1_000L)
    }

    fun syncSchedule(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        now: LocalDateTime = LocalDateTime.now(),
    ) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_REMINDER_WORK_NAME)
            return
        }

        val delayMillis = computeNextDelayMillis(now, hour, minute)
        val request = OneTimeWorkRequestBuilder<ShiftReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.NONE) // 100% offline — zero network constraints
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_REMINDER_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
