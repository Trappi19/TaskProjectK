package com.example.taskproject.ui.screens.kanban

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.viewmodel.KanbanFilters

@Composable
fun FiltersBar(
    filters: KanbanFilters,
    members: List<ProjectMember>,
    labels: List<Label>,
    onFiltersChange: (KanbanFilters) -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgSurface)
            .border(BorderStroke(1.dp, BorderDefault))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Filtres", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (filters.activeCount > 0) {
                TextButton(onClick = onReset, contentPadding = PaddingValues(4.dp)) {
                    Text("Réinitialiser", color = PriorityCritical, fontSize = 12.sp)
                }
            }
        }

        // Priorités
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Priority.values().forEach { p ->
                val selected = p in filters.priorities
                FilterChip(
                    selected = selected,
                    onClick = {
                        val newList = if (selected) filters.priorities - p else filters.priorities + p
                        onFiltersChange(filters.copy(priorities = newList))
                    },
                    label = { Text(priorityLabel(p), fontSize = 11.sp) },
                    leadingIcon = if (selected) { { Icon(Icons.Default.Check, null, modifier = Modifier.size(12.dp)) } } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = priorityColor(p).copy(alpha = 0.2f),
                        selectedLabelColor = priorityColor(p)
                    )
                )
            }
        }

        // Statuts
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            TicketStatus.values().forEach { s ->
                val selected = s in filters.statuses
                FilterChip(
                    selected = selected,
                    onClick = {
                        val newList = if (selected) filters.statuses - s else filters.statuses + s
                        onFiltersChange(filters.copy(statuses = newList))
                    },
                    label = { Text(statusLabel(s), fontSize = 11.sp) },
                    leadingIcon = if (selected) { { Icon(Icons.Default.Check, null, modifier = Modifier.size(12.dp)) } } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = statusColor(s).copy(alpha = 0.2f),
                        selectedLabelColor = statusColor(s)
                    )
                )
            }
        }

        // Membres
        if (members.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                members.forEach { member ->
                    val user = member.user ?: return@forEach
                    val selected = user.id in filters.assigneeIds
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (selected) GoldMuted else BgElevated, androidx.compose.foundation.shape.CircleShape)
                            .border(1.dp, if (selected) Gold else BorderDefault, androidx.compose.foundation.shape.CircleShape)
                            .clickable {
                                val newList = if (selected) filters.assigneeIds - user.id else filters.assigneeIds + user.id
                                onFiltersChange(filters.copy(assigneeIds = newList))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(user.username.firstOrNull()?.uppercaseChar()?.toString() ?: "?", fontSize = 12.sp, color = if (selected) Gold else TextSecondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
