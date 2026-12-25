package com.independent.postalshift.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.independent.postalshift.domain.NsColorGroup
import com.independent.postalshift.domain.PayPeriodEngine
import com.independent.postalshift.domain.RotationScheduleEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "postal_shift_preferences",
)

data class UserPreferences(
    val selectedColorGroup: NsColorGroup = NsColorGroup.BLACK,
    val showAllGroupIndicators: Boolean = true,
    val rotationAnchorSaturday: LocalDate = RotationScheduleEngine.DEFAULT_ANCHOR_SATURDAY,
    val payPeriodAnchorStart: LocalDate = PayPeriodEngine.DEFAULT_ANCHOR_PAY_PERIOD_START,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val defaultShiftStartMinutes: Int = 450, // 07:30 AM
    val defaultShiftEndMinutes: Int = 960, // 04:00 PM
)

class UserPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val SELECTED_COLOR_GROUP = stringPreferencesKey("selected_color_group")
        val SHOW_ALL_GROUP_INDICATORS = booleanPreferencesKey("show_all_group_indicators")
        val ROTATION_ANCHOR_EPOCH_DAY = longPreferencesKey("rotation_anchor_epoch_day")
        val PAY_PERIOD_ANCHOR_EPOCH_DAY = longPreferencesKey("pay_period_anchor_epoch_day")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val DEFAULT_SHIFT_START_MINUTES = intPreferencesKey("default_shift_start_minutes")
        val DEFAULT_SHIFT_END_MINUTES = intPreferencesKey("default_shift_end_minutes")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        val rawRotationAnchor = prefs[Keys.ROTATION_ANCHOR_EPOCH_DAY]?.let(LocalDate::ofEpochDay)
        val rotationAnchor = if (rawRotationAnchor?.dayOfWeek == DayOfWeek.SATURDAY) {
            rawRotationAnchor
        } else {
            RotationScheduleEngine.DEFAULT_ANCHOR_SATURDAY
        }

        val rawPayAnchor = prefs[Keys.PAY_PERIOD_ANCHOR_EPOCH_DAY]?.let(LocalDate::ofEpochDay)
        val payAnchor = if (rawPayAnchor?.dayOfWeek == DayOfWeek.SATURDAY) {
            rawPayAnchor
        } else {
            PayPeriodEngine.DEFAULT_ANCHOR_PAY_PERIOD_START
        }

        UserPreferences(
            selectedColorGroup = NsColorGroup.fromNameOrDefault(prefs[Keys.SELECTED_COLOR_GROUP]),
            showAllGroupIndicators = prefs[Keys.SHOW_ALL_GROUP_INDICATORS] ?: true,
            rotationAnchorSaturday = rotationAnchor,
            payPeriodAnchorStart = payAnchor,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 19).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            defaultShiftStartMinutes = prefs[Keys.DEFAULT_SHIFT_START_MINUTES] ?: 450,
            defaultShiftEndMinutes = prefs[Keys.DEFAULT_SHIFT_END_MINUTES] ?: 960,
        )
    }

    suspend fun getCurrentPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun setSelectedColorGroup(group: NsColorGroup) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SELECTED_COLOR_GROUP] = group.name
        }
    }

    suspend fun setShowAllGroupIndicators(showAll: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SHOW_ALL_GROUP_INDICATORS] = showAll
        }
    }

    suspend fun setReminderSettings(
        enabled: Boolean,
        hour: Int,
        minute: Int,
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.REMINDERS_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setAnchors(
        rotationAnchorSaturday: LocalDate,
        payPeriodAnchorStart: LocalDate,
    ) {
        require(rotationAnchorSaturday.dayOfWeek == DayOfWeek.SATURDAY)
        require(payPeriodAnchorStart.dayOfWeek == DayOfWeek.SATURDAY)
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.ROTATION_ANCHOR_EPOCH_DAY] = rotationAnchorSaturday.toEpochDay()
            prefs[Keys.PAY_PERIOD_ANCHOR_EPOCH_DAY] = payPeriodAnchorStart.toEpochDay()
        }
    }

    suspend fun restorePreferences(preferences: UserPreferences) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SELECTED_COLOR_GROUP] = preferences.selectedColorGroup.name
            prefs[Keys.SHOW_ALL_GROUP_INDICATORS] = preferences.showAllGroupIndicators
            prefs[Keys.ROTATION_ANCHOR_EPOCH_DAY] = preferences.rotationAnchorSaturday.toEpochDay()
            prefs[Keys.PAY_PERIOD_ANCHOR_EPOCH_DAY] = preferences.payPeriodAnchorStart.toEpochDay()
            prefs[Keys.REMINDERS_ENABLED] = preferences.remindersEnabled
            prefs[Keys.REMINDER_HOUR] = preferences.reminderHour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = preferences.reminderMinute.coerceIn(0, 59)
            prefs[Keys.DEFAULT_SHIFT_START_MINUTES] = preferences.defaultShiftStartMinutes
            prefs[Keys.DEFAULT_SHIFT_END_MINUTES] = preferences.defaultShiftEndMinutes
        }
    }
}
