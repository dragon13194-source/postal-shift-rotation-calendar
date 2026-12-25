package com.independent.postalshift.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.independent.postalshift.R
import com.independent.postalshift.domain.ShiftHoursCalculator
import com.independent.postalshift.ui.components.ColorGroupSelector
import com.independent.postalshift.ui.components.MonthlyCalendarCard
import com.independent.postalshift.ui.components.ShiftLogBottomSheet
import java.time.format.DateTimeFormatter

private val SELECTED_DATE_FMT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    snackbarHostState: SnackbarHostState,
    topBarExtraActions: @Composable () -> Unit = {},
    payPeriodSummaryContent: @Composable (CalendarUiState) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_short_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "100% Offline · ${state.preferences.selectedColorGroup.displayName} Group",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::onJumpToToday) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = "Jump to today",
                        )
                    }
                    topBarExtraActions()
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ColorGroupSelector(
                selectedGroup = state.preferences.selectedColorGroup,
                showAllGroupIndicators = state.preferences.showAllGroupIndicators,
                onSelectGroup = viewModel::onSelectColorGroup,
                onToggleShowAllGroups = viewModel::onToggleShowAllGroups,
            )

            MonthlyCalendarCard(
                currentMonth = state.currentMonth,
                weeks = state.calendarWeeks,
                selectedGroup = state.preferences.selectedColorGroup,
                showAllGroupIndicators = state.preferences.showAllGroupIndicators,
                onPreviousMonth = viewModel::onPreviousMonth,
                onNextMonth = viewModel::onNextMonth,
                onDayClick = viewModel::onDayTapped,
            )

            state.selectedDayCell?.let { cell ->
                SelectedDayQuickBar(
                    cell = cell,
                    onLogClick = viewModel::onOpenSelectedDaySheet,
                )
            }

            payPeriodSummaryContent(state)

            Text(
                text = stringResource(R.string.offline_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (state.isShiftSheetOpen) {
        val selectedCell = state.selectedDayCell
        if (selectedCell != null) {
            ShiftLogBottomSheet(
                cell = selectedCell,
                selectedGroup = state.preferences.selectedColorGroup,
                defaultStartMinutes = state.preferences.defaultShiftStartMinutes,
                defaultEndMinutes = state.preferences.defaultShiftEndMinutes,
                onDismiss = viewModel::onDismissShiftSheet,
                onSave = viewModel::onSaveShiftEntry,
                onDelete = { viewModel.onDeleteShiftEntry(selectedCell.date) },
            )
        }
    }
}

@Composable
private fun SelectedDayQuickBar(
    cell: CalendarDayCell,
    onLogClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = cell.date.format(SELECTED_DATE_FMT),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                val statusParts = buildList {
                    add(cell.payPeriod.formattedCode)
                    if (cell.rotationInfo.isLongWeekendDay) {
                        add("3-Day Weekend")
                    } else if (cell.rotationInfo.isSelectedGroupNsDay) {
                        add("NS Day Off")
                    } else {
                        add("Scheduled")
                    }
                    cell.holiday?.let { add(it.name) }
                    if (cell.isPayday) add("Payday")
                }
                Text(
                    text = statusParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val entry = cell.shiftEntry
                if (entry != null && entry.hasAnyData) {
                    val detailParts = buildList {
                        if (entry.regularHours > 0) add("Reg ${ShiftHoursCalculator.formatHours(entry.regularHours)}")
                        if (entry.overtimeHours > 0) add("OT ${ShiftHoursCalculator.formatHours(entry.overtimeHours)}")
                        if (entry.penaltyOvertimeHours > 0) add("POT ${ShiftHoursCalculator.formatHours(entry.penaltyOvertimeHours)}")
                        if (entry.annualLeaveHours > 0) add("AL ${ShiftHoursCalculator.formatHours(entry.annualLeaveHours)}")
                        if (entry.sickLeaveHours > 0) add("SL ${ShiftHoursCalculator.formatHours(entry.sickLeaveHours)}")
                    }
                    if (detailParts.isNotEmpty()) {
                        Text(
                            text = detailParts.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            FilledTonalButton(onClick = onLogClick) {
                Icon(
                    imageVector = Icons.Default.EditCalendar,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (cell.shiftEntry != null) "Edit" else "Log")
            }
        }
    }
}
