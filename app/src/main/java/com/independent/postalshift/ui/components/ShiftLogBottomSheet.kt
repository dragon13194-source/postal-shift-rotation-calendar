package com.independent.postalshift.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.independent.postalshift.domain.NsColorGroup
import com.independent.postalshift.domain.ShiftEntry
import com.independent.postalshift.domain.ShiftHoursCalculator
import com.independent.postalshift.ui.CalendarDayCell
import com.independent.postalshift.ui.theme.CalendarPalette
import com.independent.postalshift.ui.theme.composeColor
import com.independent.postalshift.ui.theme.composeOnColor
import java.time.format.DateTimeFormatter

private val FULL_DATE_FORMATTER = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftLogBottomSheet(
    cell: CalendarDayCell,
    selectedGroup: NsColorGroup,
    defaultStartMinutes: Int,
    defaultEndMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (ShiftEntry) -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = cell.shiftEntry

    var startMinutes by remember(cell.date) { mutableStateOf(existing?.startTimeMinutes) }
    var endMinutes by remember(cell.date) { mutableStateOf(existing?.endTimeMinutes) }
    var unpaidMealMinutes by remember(cell.date) { mutableIntStateOf(existing?.unpaidMealMinutes ?: 30) }

    var regularText by remember(cell.date) { mutableStateOf(formatInputHours(existing?.regularHours ?: 0.0)) }
    var otText by remember(cell.date) { mutableStateOf(formatInputHours(existing?.overtimeHours ?: 0.0)) }
    var potText by remember(cell.date) { mutableStateOf(formatInputHours(existing?.penaltyOvertimeHours ?: 0.0)) }
    var alText by remember(cell.date) { mutableStateOf(formatInputHours(existing?.annualLeaveHours ?: 0.0)) }
    var slText by remember(cell.date) { mutableStateOf(formatInputHours(existing?.sickLeaveHours ?: 0.0)) }
    var notesText by remember(cell.date) { mutableStateOf(existing?.notes ?: "") }

    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    val applyCalculatedBreakdown: (Int, Int, Int) -> Unit = { start, end, meal ->
        val breakdown = ShiftHoursCalculator.calculateWorkedBreakdown(
            startTimeMinutes = start,
            endTimeMinutes = end,
            unpaidMealMinutes = meal,
            isNsDayWork = cell.rotationInfo.isSelectedGroupNsDay,
        )
        regularText = formatInputHours(breakdown.regularHours)
        otText = formatInputHours(breakdown.overtimeHours)
        potText = formatInputHours(breakdown.penaltyOvertimeHours)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: Date + Schedule Metadata Badges
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = cell.date.format(FULL_DATE_FORMATTER),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val ppWeek = cell.payPeriod.weekNumberOf(cell.date)
                    MetadataPill(
                        text = "${cell.payPeriod.formattedCode} · Wk $ppWeek",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )

                    if (cell.rotationInfo.isSelectedGroupNsDay) {
                        val nsLabel = when {
                            cell.rotationInfo.isLongWeekendDay -> "${selectedGroup.displayName} NS · 3-Day Weekend"
                            cell.rotationInfo.isFixedSundayOff -> "Sunday Fixed NS Day"
                            else -> "${selectedGroup.displayName} Rotating NS Day"
                        }
                        MetadataPill(
                            text = nsLabel,
                            containerColor = selectedGroup.composeColor(),
                            contentColor = selectedGroup.composeOnColor(),
                        )
                    } else {
                        val otherGroup = cell.rotationInfo.rotatingGroupForDate
                        val workLabel = if (otherGroup != null) {
                            "Scheduled Work · ${otherGroup.displayName} Off"
                        } else {
                            "Scheduled Workday"
                        }
                        MetadataPill(
                            text = workLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    if (cell.isPayday) {
                        MetadataPill(
                            text = "Payday",
                            containerColor = CalendarPalette.PaydayBadgeBg,
                            contentColor = CalendarPalette.PaydayBadgeText,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.AttachMoney,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                )
                            },
                        )
                    }

                    cell.holiday?.let { holiday ->
                        MetadataPill(
                            text = holiday.name,
                            containerColor = CalendarPalette.HolidayAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                )
                            },
                        )
                    }
                }
            }

            HorizontalDivider()

            // Start & End Time Pickers + Presets
            Text(
                text = "Clock Times",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TimeSlotButton(
                    label = "Start Time",
                    timeMinutes = startMinutes,
                    onClick = { pickingStartTime = true },
                    modifier = Modifier.weight(1f),
                )
                TimeSlotButton(
                    label = "End Time",
                    timeMinutes = endMinutes,
                    onClick = { pickingEndTime = true },
                    modifier = Modifier.weight(1f),
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AssistChip(
                    onClick = {
                        startMinutes = defaultStartMinutes
                        endMinutes = defaultEndMinutes
                        applyCalculatedBreakdown(defaultStartMinutes, defaultEndMinutes, unpaidMealMinutes)
                    },
                    label = { Text("8h Shift") },
                )
                AssistChip(
                    onClick = {
                        val s = defaultStartMinutes
                        val e = (defaultStartMinutes + 630) % 1440 // +10.5h raw = 10h net w/ 30m meal
                        startMinutes = s
                        endMinutes = e
                        applyCalculatedBreakdown(s, e, unpaidMealMinutes)
                    },
                    label = { Text("10h (2h OT)") },
                )
                FilterChip(
                    selected = unpaidMealMinutes == 30,
                    onClick = {
                        val nextMeal = if (unpaidMealMinutes == 30) 0 else 30
                        unpaidMealMinutes = nextMeal
                        val s = startMinutes
                        val e = endMinutes
                        if (s != null && e != null) {
                            applyCalculatedBreakdown(s, e, nextMeal)
                        }
                    },
                    label = { Text(if (unpaidMealMinutes == 30) "30m Meal" else "No Meal") },
                )
                if (startMinutes != null && endMinutes != null) {
                    AssistChip(
                        onClick = {
                            applyCalculatedBreakdown(startMinutes!!, endMinutes!!, unpaidMealMinutes)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text("Auto-Calc") },
                    )
                }
            }

            // Worked Hours: Regular, OT, Penalty OT
            Text(
                text = "Worked Hours",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DecimalHoursField(
                    label = "Regular",
                    value = regularText,
                    onValueChange = { regularText = it },
                    modifier = Modifier.weight(1f),
                )
                DecimalHoursField(
                    label = "Overtime",
                    value = otText,
                    onValueChange = { otText = it },
                    modifier = Modifier.weight(1f),
                )
                DecimalHoursField(
                    label = "Penalty OT",
                    value = potText,
                    onValueChange = { potText = it },
                    modifier = Modifier.weight(1f),
                )
            }

            // Leave Hours: AL & SL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Leave Hours",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = {
                            startMinutes = null
                            endMinutes = null
                            regularText = ""
                            otText = ""
                            potText = ""
                            alText = "8"
                            slText = ""
                        },
                        label = { Text("8h AL") },
                    )
                    AssistChip(
                        onClick = {
                            startMinutes = null
                            endMinutes = null
                            regularText = ""
                            otText = ""
                            potText = ""
                            alText = ""
                            slText = "8"
                        },
                        label = { Text("8h SL") },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DecimalHoursField(
                    label = "Annual Leave (AL)",
                    value = alText,
                    onValueChange = { alText = it },
                    modifier = Modifier.weight(1f),
                )
                DecimalHoursField(
                    label = "Sick Leave (SL)",
                    value = slText,
                    onValueChange = { slText = it },
                    modifier = Modifier.weight(1f),
                )
            }

            // Notes
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes (route, 3996, mandate, etc.)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
            )

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (existing != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.weight(0.4f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete entry",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
                Button(
                    onClick = {
                        val saved = ShiftEntry(
                            date = cell.date,
                            startTimeMinutes = startMinutes,
                            endTimeMinutes = endMinutes,
                            unpaidMealMinutes = unpaidMealMinutes,
                            regularHours = parseHours(regularText),
                            overtimeHours = parseHours(otText),
                            penaltyOvertimeHours = parseHours(potText),
                            annualLeaveHours = parseHours(alText),
                            sickLeaveHours = parseHours(slText),
                            notes = notesText.trim(),
                        )
                        onSave(saved)
                    },
                    modifier = Modifier.weight(if (existing != null) 0.6f else 1f),
                ) {
                    Text("Save Shift")
                }
            }
        }
    }

    if (pickingStartTime) {
        val initial = startMinutes ?: defaultStartMinutes
        TimePickerDialogWrapper(
            title = "Select Start Time",
            initialHour = initial / 60,
            initialMinute = initial % 60,
            onDismiss = { pickingStartTime = false },
            onConfirm = { h, m ->
                val mins = h * 60 + m
                startMinutes = mins
                pickingStartTime = false
                endMinutes?.let { e -> applyCalculatedBreakdown(mins, e, unpaidMealMinutes) }
            },
        )
    }

    if (pickingEndTime) {
        val initial = endMinutes ?: defaultEndMinutes
        TimePickerDialogWrapper(
            title = "Select End Time",
            initialHour = initial / 60,
            initialMinute = initial % 60,
            onDismiss = { pickingEndTime = false },
            onConfirm = { h, m ->
                val mins = h * 60 + m
                endMinutes = mins
                pickingEndTime = false
                startMinutes?.let { s -> applyCalculatedBreakdown(s, mins, unpaidMealMinutes) }
            },
        )
    }
}

@Composable
private fun TimeSlotButton(
    label: String,
    timeMinutes: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = timeMinutes?.let(ShiftHoursCalculator::formatMinutes) ?: "Tap to set",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun DecimalHoursField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val sanitized = raw.filter { it.isDigit() || it == '.' }
            if (sanitized.count { it == '.' } <= 1 && sanitized.length <= 6) {
                onValueChange(sanitized)
            }
        },
        label = { Text(label, maxLines = 1) },
        placeholder = { Text("0") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun MetadataPill(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    icon: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun TimePickerDialogWrapper(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerState.hour, pickerState.minute) }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun formatInputHours(hours: Double): String {
    val rounded = ShiftHoursCalculator.roundHundredths(hours)
    if (rounded <= 0.0) return ""
    return "%.2f".format(rounded).trimEnd('0').trimEnd('.')
}

private fun parseHours(text: String): Double =
    ShiftHoursCalculator.roundHundredths((text.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 24.0))
