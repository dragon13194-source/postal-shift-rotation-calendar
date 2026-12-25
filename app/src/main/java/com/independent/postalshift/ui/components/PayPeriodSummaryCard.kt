package com.independent.postalshift.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.independent.postalshift.domain.PayPeriodSummary
import com.independent.postalshift.domain.ShiftHoursCalculator
import com.independent.postalshift.domain.WeekHoursTotals
import com.independent.postalshift.ui.theme.CalendarPalette
import java.time.format.DateTimeFormatter

private val SHORT_RANGE_FMT = DateTimeFormatter.ofPattern("MMM d")
private val PAYDAY_FMT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")

@Composable
fun PayPeriodSummaryCard(
    summary: PayPeriodSummary,
    onPreviousPayPeriod: () -> Unit,
    onNextPayPeriod: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val period = summary.payPeriod

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header with Previous / Next Pay Period navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onPreviousPayPeriod,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous pay period",
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Pay Period Summary · ${period.formattedCode}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Sat ${period.startDate.format(SHORT_RANGE_FMT)} – Fri ${period.endDate.format(SHORT_RANGE_FMT)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onNextPayPeriod,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next pay period",
                    )
                }
            }

            // Payday + Total Paid banner
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CalendarPalette.PaydayBadgeBg.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = null,
                            tint = CalendarPalette.PaydayBadgeBg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Payday: ${period.payday.format(PAYDAY_FMT)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = CalendarPalette.PaydayBadgeBg,
                        )
                    }
                }

                Text(
                    text = "${summary.loggedDays}d logged",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 6 KPI tiles in 2 rows of 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryStatTile(
                    label = "Regular",
                    value = ShiftHoursCalculator.formatHours(summary.regularHours),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                SummaryStatTile(
                    label = "Overtime",
                    value = ShiftHoursCalculator.formatHours(summary.overtimeHours),
                    accent = CalendarPalette.OtBadge,
                    modifier = Modifier.weight(1f),
                )
                SummaryStatTile(
                    label = "Penalty OT",
                    value = ShiftHoursCalculator.formatHours(summary.penaltyOvertimeHours),
                    accent = CalendarPalette.PotBadge,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryStatTile(
                    label = "Annual (AL)",
                    value = ShiftHoursCalculator.formatHours(summary.annualLeaveHours),
                    accent = CalendarPalette.LeaveBadge,
                    modifier = Modifier.weight(1f),
                )
                SummaryStatTile(
                    label = "Sick (SL)",
                    value = ShiftHoursCalculator.formatHours(summary.sickLeaveHours),
                    accent = CalendarPalette.LeaveBadge,
                    modifier = Modifier.weight(1f),
                )
                SummaryStatTile(
                    label = "Total Paid",
                    value = ShiftHoursCalculator.formatHours(summary.totalPaidHours),
                    accent = CalendarPalette.PaydayBadgeBg,
                    emphasized = true,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider()

            // Week 1 / Week 2 compact breakdown table
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Week",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.6f),
                    )
                    TableHeaderCell("Reg", Modifier.weight(1f))
                    TableHeaderCell("OT", Modifier.weight(1f))
                    TableHeaderCell("POT", Modifier.weight(1f))
                    TableHeaderCell("AL/SL", Modifier.weight(1.1f))
                    TableHeaderCell("Total", Modifier.weight(1.1f))
                }

                WeekBreakdownRow(
                    label = "Wk 1 (${period.week1Start.format(SHORT_RANGE_FMT)})",
                    totals = summary.week1,
                )
                WeekBreakdownRow(
                    label = "Wk 2 (${period.week2Start.format(SHORT_RANGE_FMT)})",
                    totals = summary.week2,
                )
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    accent: Color,
    emphasized: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (emphasized) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = modifier,
    )
}

@Composable
private fun WeekBreakdownRow(
    label: String,
    totals: WeekHoursTotals,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1.6f),
        )
        TableValueCell(ShiftHoursCalculator.formatHours(totals.regularHours), Modifier.weight(1f))
        TableValueCell(ShiftHoursCalculator.formatHours(totals.overtimeHours), Modifier.weight(1f))
        TableValueCell(ShiftHoursCalculator.formatHours(totals.penaltyOvertimeHours), Modifier.weight(1f))
        TableValueCell(ShiftHoursCalculator.formatHours(totals.totalLeaveHours), Modifier.weight(1.1f))
        TableValueCell(
            text = ShiftHoursCalculator.formatHours(totals.totalPaidHours),
            modifier = Modifier.weight(1.1f),
            bold = true,
        )
    }
}

@Composable
private fun TableValueCell(
    text: String,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.End,
        modifier = modifier,
    )
}
