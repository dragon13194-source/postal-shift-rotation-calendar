package com.independent.postalshift.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.independent.postalshift.data.local.ShiftEntryDao
import com.independent.postalshift.data.local.ShiftEntryEntity
import com.independent.postalshift.data.preferences.UserPreferences
import com.independent.postalshift.data.preferences.UserPreferencesRepository
import com.independent.postalshift.domain.DayRotationInfo
import com.independent.postalshift.domain.FederalHoliday
import com.independent.postalshift.domain.FederalHolidayCalculator
import com.independent.postalshift.domain.NsColorGroup
import com.independent.postalshift.domain.PayPeriod
import com.independent.postalshift.domain.PayPeriodEngine
import com.independent.postalshift.domain.PayPeriodSummary
import com.independent.postalshift.domain.RotationScheduleEngine
import com.independent.postalshift.domain.ShiftEntry
import com.independent.postalshift.domain.ShiftHoursCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class CalendarDayCell(
    val date: LocalDate,
    val isInCurrentMonth: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean,
    val rotationInfo: DayRotationInfo,
    val isPayday: Boolean,
    val payPeriod: PayPeriod,
    val holiday: FederalHoliday?,
    val shiftEntry: ShiftEntry?,
)

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val preferences: UserPreferences = UserPreferences(),
    val calendarWeeks: List<List<CalendarDayCell>> = emptyList(),
    val selectedDayCell: CalendarDayCell? = null,
    val activePayPeriodSummary: PayPeriodSummary? = null,
    val isShiftSheetOpen: Boolean = false,
)

class CalendarViewModel(
    private val shiftEntryDao: ShiftEntryDao,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val currentMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val shiftSheetOpenFlow = MutableStateFlow(false)

    val uiState: StateFlow<CalendarUiState> = combine(
        currentMonthFlow,
        selectedDateFlow,
        shiftSheetOpenFlow,
        preferencesRepository.preferencesFlow,
        shiftEntryDao.observeAllEntries(),
    ) { month, selectedDate, isSheetOpen, prefs, entityList ->
        val today = LocalDate.now()
        val rotationEngine = RotationScheduleEngine(prefs.rotationAnchorSaturday)
        val payPeriodEngine = PayPeriodEngine(prefs.payPeriodAnchorStart)

        val entriesByDate: Map<LocalDate, ShiftEntry> = entityList.associate { entity ->
            val domain = entity.toDomain()
            domain.date to domain
        }

        val weeks = buildMonthGrid(
            month = month,
            today = today,
            selectedDate = selectedDate,
            selectedGroup = prefs.selectedColorGroup,
            rotationEngine = rotationEngine,
            payPeriodEngine = payPeriodEngine,
            entriesByDate = entriesByDate,
        )

        val selectedCell = buildDayCell(
            date = selectedDate,
            isInCurrentMonth = YearMonth.from(selectedDate) == month,
            today = today,
            selectedDate = selectedDate,
            selectedGroup = prefs.selectedColorGroup,
            rotationEngine = rotationEngine,
            payPeriodEngine = payPeriodEngine,
            entriesByDate = entriesByDate,
        )

        val activePeriod = payPeriodEngine.payPeriodForDate(selectedDate)
        val paySummary = ShiftHoursCalculator.summarizePayPeriod(
            payPeriod = activePeriod,
            entries = entriesByDate.values.toList(),
        )

        CalendarUiState(
            currentMonth = month,
            selectedDate = selectedDate,
            preferences = prefs,
            calendarWeeks = weeks,
            selectedDayCell = selectedCell,
            activePayPeriodSummary = paySummary,
            isShiftSheetOpen = isSheetOpen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CalendarUiState(),
    )

    fun onPreviousMonth() {
        val next = currentMonthFlow.value.minusMonths(1)
        currentMonthFlow.value = next
    }

    fun onNextMonth() {
        val next = currentMonthFlow.value.plusMonths(1)
        currentMonthFlow.value = next
    }

    fun onJumpToToday() {
        val today = LocalDate.now()
        currentMonthFlow.value = YearMonth.from(today)
        selectedDateFlow.value = today
    }

    fun onDayTapped(date: LocalDate) {
        selectedDateFlow.value = date
        val tappedMonth = YearMonth.from(date)
        if (tappedMonth != currentMonthFlow.value) {
            currentMonthFlow.value = tappedMonth
        }
        shiftSheetOpenFlow.value = true
    }

    fun onOpenSelectedDaySheet() {
        shiftSheetOpenFlow.value = true
    }

    fun onDismissShiftSheet() {
        shiftSheetOpenFlow.value = false
    }

    fun onSelectColorGroup(group: NsColorGroup) {
        viewModelScope.launch {
            preferencesRepository.setSelectedColorGroup(group)
        }
    }

    fun onToggleShowAllGroups(showAll: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowAllGroupIndicators(showAll)
        }
    }

    fun onStepPayPeriod(deltaPeriods: Int) {
        val prefs = uiState.value.preferences
        val payEngine = PayPeriodEngine(prefs.payPeriodAnchorStart)
        val currentPeriod = payEngine.payPeriodForDate(selectedDateFlow.value)
        val targetStart = currentPeriod.startDate.plusDays(deltaPeriods * PayPeriodEngine.DAYS_PER_PAY_PERIOD)
        selectedDateFlow.value = targetStart
        currentMonthFlow.value = YearMonth.from(targetStart)
    }

    fun onSaveShiftEntry(entry: ShiftEntry) {
        viewModelScope.launch {
            if (entry.hasAnyData) {
                shiftEntryDao.upsertEntry(
                    ShiftEntryEntity.fromDomain(
                        entry.copy(updatedAtEpochMillis = System.currentTimeMillis()),
                    ),
                )
            } else {
                shiftEntryDao.deleteEntry(entry.date.toEpochDay())
            }
            shiftSheetOpenFlow.value = false
        }
    }

    fun onDeleteShiftEntry(date: LocalDate) {
        viewModelScope.launch {
            shiftEntryDao.deleteEntry(date.toEpochDay())
            shiftSheetOpenFlow.value = false
        }
    }

    fun onUpdateReminderSettings(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        onUpdated: () -> Unit = {},
    ) {
        viewModelScope.launch {
            preferencesRepository.setReminderSettings(enabled, hour, minute)
            onUpdated()
        }
    }

    private fun buildMonthGrid(
        month: YearMonth,
        today: LocalDate,
        selectedDate: LocalDate,
        selectedGroup: NsColorGroup,
        rotationEngine: RotationScheduleEngine,
        payPeriodEngine: PayPeriodEngine,
        entriesByDate: Map<LocalDate, ShiftEntry>,
    ): List<List<CalendarDayCell>> {
        val firstOfMonth = month.atDay(1)
        val lastOfMonth = month.atEndOfMonth()

        // Align rows to Saturday..Friday postal workweeks
        val gridStart = rotationEngine.postalWeekStart(firstOfMonth)
        val daysToFriday = when (lastOfMonth.dayOfWeek) {
            DayOfWeek.SATURDAY -> 6L
            DayOfWeek.SUNDAY -> 5L
            DayOfWeek.MONDAY -> 4L
            DayOfWeek.TUESDAY -> 3L
            DayOfWeek.WEDNESDAY -> 2L
            DayOfWeek.THURSDAY -> 1L
            DayOfWeek.FRIDAY -> 0L
        }
        val gridEnd = lastOfMonth.plusDays(daysToFriday)

        val weeks = mutableListOf<List<CalendarDayCell>>()
        var cursor = gridStart
        while (!cursor.isAfter(gridEnd)) {
            val week = (0L..6L).map { offset ->
                val date = cursor.plusDays(offset)
                buildDayCell(
                    date = date,
                    isInCurrentMonth = YearMonth.from(date) == month,
                    today = today,
                    selectedDate = selectedDate,
                    selectedGroup = selectedGroup,
                    rotationEngine = rotationEngine,
                    payPeriodEngine = payPeriodEngine,
                    entriesByDate = entriesByDate,
                )
            }
            weeks.add(week)
            cursor = cursor.plusWeeks(1)
        }
        return weeks
    }

    private fun buildDayCell(
        date: LocalDate,
        isInCurrentMonth: Boolean,
        today: LocalDate,
        selectedDate: LocalDate,
        selectedGroup: NsColorGroup,
        rotationEngine: RotationScheduleEngine,
        payPeriodEngine: PayPeriodEngine,
        entriesByDate: Map<LocalDate, ShiftEntry>,
    ): CalendarDayCell = CalendarDayCell(
        date = date,
        isInCurrentMonth = isInCurrentMonth,
        isToday = date == today,
        isSelected = date == selectedDate,
        rotationInfo = rotationEngine.dayScheduleInfo(date, selectedGroup),
        isPayday = payPeriodEngine.isPayday(date),
        payPeriod = payPeriodEngine.payPeriodForDate(date),
        holiday = FederalHolidayCalculator.holidayOn(date),
        shiftEntry = entriesByDate[date],
    )

    class Factory(
        private val shiftEntryDao: ShiftEntryDao,
        private val preferencesRepository: UserPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CalendarViewModel::class.java))
            return CalendarViewModel(shiftEntryDao, preferencesRepository) as T
        }
    }
}
