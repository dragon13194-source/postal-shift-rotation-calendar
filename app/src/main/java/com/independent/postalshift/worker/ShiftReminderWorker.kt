package com.independent.postalshift.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.independent.postalshift.MainActivity
import com.independent.postalshift.PostalShiftApp
import com.independent.postalshift.R
import com.independent.postalshift.domain.FederalHolidayCalculator
import com.independent.postalshift.domain.PayPeriodEngine
import com.independent.postalshift.domain.RotationScheduleEngine
import com.independent.postalshift.domain.ShiftHoursCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Offline WorkManager worker that posts a local reminder about tomorrow's scheduled shift,
 * rotating NS day off, 3-day long weekend, payday, or federal holiday, then chains the next day's run.
 */
class ShiftReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? PostalShiftApp ?: return Result.success()
        val prefs = app.preferencesRepository.getCurrentPreferences()
        if (!prefs.remindersEnabled) {
            return Result.success()
        }

        val tomorrow = LocalDate.now().plusDays(1)
        val rotationEngine = RotationScheduleEngine(prefs.rotationAnchorSaturday)
        val payPeriodEngine = PayPeriodEngine(prefs.payPeriodAnchorStart)

        val dayInfo = rotationEngine.dayScheduleInfo(tomorrow, prefs.selectedColorGroup)
        val payPeriod = payPeriodEngine.payPeriodForDate(tomorrow)
        val isPayday = payPeriodEngine.isPayday(tomorrow)
        val holiday = FederalHolidayCalculator.holidayOn(tomorrow)
        val loggedEntry = app.database.shiftEntryDao().getEntryByDate(tomorrow.toEpochDay())?.toDomain()

        val dateLabel = tomorrow.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        val title: String
        val body: String

        when {
            loggedEntry != null && loggedEntry.annualLeaveHours > 0.0 -> {
                title = "Annual Leave Tomorrow ($dateLabel)"
                body = "${ShiftHoursCalculator.formatHours(loggedEntry.annualLeaveHours)} AL logged · ${payPeriod.formattedCode}."
            }

            loggedEntry != null && loggedEntry.sickLeaveHours > 0.0 -> {
                title = "Sick Leave Tomorrow ($dateLabel)"
                body = "${ShiftHoursCalculator.formatHours(loggedEntry.sickLeaveHours)} SL logged · ${payPeriod.formattedCode}."
            }

            holiday != null -> {
                title = "${holiday.name} Tomorrow ($dateLabel)"
                body = "${prefs.selectedColorGroup.displayName} Group · ${payPeriod.formattedCode}" +
                    if (isPayday) " · Payday!" else "."
            }

            dayInfo.isLongWeekendDay -> {
                title = "3-Day Long Weekend Tomorrow ($dateLabel)"
                body = "${prefs.selectedColorGroup.displayName} Group NS Day Off · Enjoy your long weekend!"
            }

            dayInfo.isSelectedGroupNsDay -> {
                val nsType = if (dayInfo.isFixedSundayOff) "Sunday Off" else "${prefs.selectedColorGroup.displayName} Rotating NS Day"
                title = "NS Day Off Tomorrow ($dateLabel)"
                body = "$nsType · ${payPeriod.formattedCode}" + if (isPayday) " · Payday!" else "."
            }

            else -> {
                val startTime = loggedEntry?.startTimeMinutes ?: prefs.defaultShiftStartMinutes
                val formattedStart = ShiftHoursCalculator.formatMinutes(startTime)
                title = "Scheduled Shift Tomorrow ($dateLabel)"
                body = "Start $formattedStart · ${prefs.selectedColorGroup.displayName} Group · ${payPeriod.formattedCode}" +
                    if (isPayday) " · Payday!" else "."
            }
        }

        postNotificationIfPermitted(title, body)

        // Chain tomorrow's reminder at the same local time
        ReminderScheduler.syncSchedule(
            context = applicationContext,
            enabled = true,
            hour = prefs.reminderHour,
            minute = prefs.reminderMinute,
            now = LocalDateTime.now().plusMinutes(1),
        )

        return Result.success()
    }

    private fun postNotificationIfPermitted(
        title: String,
        body: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel()

        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    private fun ensureNotificationChannel() {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Shift & NS Day Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Offline daily reminders for upcoming shifts, NS days, and paydays."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "postal_shift_reminders"
        private const val NOTIFICATION_ID = 4102
    }
}
