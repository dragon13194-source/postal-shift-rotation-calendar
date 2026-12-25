package com.independent.postalshift.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.independent.postalshift.domain.NsColorGroup
import com.independent.postalshift.ui.theme.composeColor
import com.independent.postalshift.ui.theme.composeOnColor

@Composable
fun ColorGroupSelector(
    selectedGroup: NsColorGroup,
    showAllGroupIndicators: Boolean,
    onSelectGroup: (NsColorGroup) -> Unit,
    onToggleShowAllGroups: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "My NS Color Group",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilterChip(
                selected = showAllGroupIndicators,
                onClick = { onToggleShowAllGroups(!showAllGroupIndicators) },
                label = {
                    Text(
                        text = if (showAllGroupIndicators) "All 6 Colors" else "My Group Only",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NsColorGroup.entries.forEach { group ->
                val isSelected = group == selectedGroup
                val groupColor = group.composeColor()
                val onGroupColor = group.composeOnColor()

                Surface(
                    onClick = { onSelectGroup(group) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) groupColor else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) groupColor else MaterialTheme.colorScheme.outline,
                    ),
                    tonalElevation = if (isSelected) 2.dp else 0.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected ${group.displayName}",
                                tint = onGroupColor,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(groupColor),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = group.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) onGroupColor else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
