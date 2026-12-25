package com.independent.postalshift.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.postalshift.domain.NsColorGroup
import com.independent.postalshift.domain.ShiftHoursCalculator
import com.independent.postalshift.ui.CalendarDayCell
import com.independent.postalshift.ui.theme.CalendarPalette
import com.independent.postalshift.ui.theme.composeColor
import com.independent.postalshift.ui.theme.composeOnColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val MONTH_YEAR_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy")
private val POSTAL_DAY_HEADERS = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")

@Composable
fun MonthlyCalendarCard(
    currentMonth: YearMonth,
    weeks: List<List<CalendarDayCell>>,
    selectedGroup: NsColorGroup,
    showAllGroupIndicators: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Month header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous month",
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = currentMonth.format(MONTH_YEAR_FORMATTER),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Sat–Fri Postal Workweeks · Tap any day to log",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next month",
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Weekday header row (Sat .. Fri)
            Row(modifier = Modifier.fillMaxWidth()) {
                POSTAL_DAY_HEADERS.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (idx == 1) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Weeks grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                weeks.forEach { weekCells ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        weekCells.forEach { cell ->
                            DayCellView(
                                cell = cell,
                                selectedGroup = selectedGroup,
                                showAllGroupIndicators = showAllGroupIndicators,
                                onClick = { onDayClick(cell.date) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact visual legend
            CalendarLegendRow(selectedGroup = selectedGroup)
        }
    }
}

@Composable
private fun DayCellView(
    cell: CalendarDayCell,
    selectedGroup: NsColorGroup,
    showAllGroupIndicators: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val rot = cell.rotationInfo
    val selectedColor = selectedGroup.composeColor()

    val cellBackground = when {
        rot.isSelectedGroupRotatingNsDay -> selectedColor.copy(alpha = if (isDark) 0.30f else 0.16f)
        rot.isFixedSundayOff -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.32f else 0.45f)
        cell.holiday != null -> if (isDark) CalendarPalette.HolidayContainerDark else CalendarPalette.HolidayContainerLight
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)
    }

    val cellBorder = when {
        cell.isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        rot.isLongWeekendDay -> BorderStroke(1.5.dp, CalendarPalette.LongWeekendBorder)
        cell.isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        else -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val cellAlpha = if (cell.isInCurrentMonth) 1f else 0.42f

    Surface(
        modifier = modifier
            .height(74.dp)
            .alpha(cellAlpha)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = cellBackground,
        border = cellBorder,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Date number + Holiday star / Payday $
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            if (cell.isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = cell.date.dayOfMonth.toString(),
                        fontSize = 11.sp,
                        fontWeight = if (cell.isToday || cell.isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (cell.isToday) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (cell.holiday != null) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = cell.holiday.name,
                            tint = CalendarPalette.HolidayAccent,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                    if (cell.isPayday) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CalendarPalette.PaydayBadgeBg)
                                .padding(horizontal = 3.dp, vertical = 0.5.dp),
                        ) {
                            Text(
                                text = "$",
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CalendarPalette.PaydayBadgeText,
                            )
                        }
                    }
                }
            }

            // Middle: Rotating NS color indicator or OFF pill
            val indicatorGroup = rot.rotatingGroupForDate
            if (rot.isFixedSundayOff) {
                Text(
                    text = if (rot.isLongWeekendDay) "3-DAY" else "OFF",
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (rot.isLongWeekendDay) CalendarPalette.LongWeekendBorder else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            } else if (indicatorGroup != null && (showAllGroupIndicators || rot.isSelectedGroupRotatingNsDay)) {
                val pillBg = indicatorGroup.composeColor()
                val pillFg = indicatorGroup.composeOnColor()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (rot.isSelectedGroupRotatingNsDay) pillBg else pillBg.copy(alpha = 0.22f))
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (rot.isSelectedGroupRotatingNsDay) {
                            if (rot.isLongWeekendDay) "NS·3D" else "NS"
                        } else {
                            indicatorGroup.shortCode
                        },
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (rot.isSelectedGroupRotatingNsDay) pillFg else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Bottom: Logged shift / leave compact chip
            val entry = cell.shiftEntry
            if (entry != null && entry.hasAnyData) {
                val (badgeText, badgeColor) = when {
                    entry.penaltyOvertimeHours > 0.0 ->
                        ShiftHoursCalculator.formatHours(entry.totalPaidHours) to CalendarPalette.PotBadge
                    entry.overtimeHours > 0.0 ->
                        ShiftHoursCalculator.formatHours(entry.totalPaidHours) to CalendarPalette.OtBadge
                    entry.annualLeaveHours > 0.0 && entry.totalWorkedHours == 0.0 ->
                        "AL ${ShiftHoursCalculator.formatHours(entry.annualLeaveHours)}" to CalendarPalette.LeaveBadge
                    entry.sickLeaveHours > 0.0 && entry.totalWorkedHours == 0.0 ->
                        "SL ${ShiftHoursCalculator.formatHours(entry.sickLeaveHours)}" to CalendarPalette.LeaveBadge
                    entry.totalPaidHours > 0.0 ->
                        ShiftHoursCalculator.formatHours(entry.totalPaidHours) to MaterialTheme.colorScheme.primary
                    else -> "Note" to MaterialTheme.colorScheme.secondary
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeColor.copy(alpha = 0.18f))
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CalendarLegendRow(selectedGroup: NsColorGroup) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendDot(color = selectedGroup.composeColor(), label = "${selectedGroup.displayName} NS")
        LegendDot(color = CalendarPalette.LongWeekendBorder, label = "3-Day Wknd")
        LegendDot(color = CalendarPalette.PaydayBadgeBg, label = "$ Payday")
        LegendDot(color = CalendarPalette.HolidayAccent, label = "★ Holiday")
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
