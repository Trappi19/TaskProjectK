package com.example.taskproject.ui.screens.dashboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import com.example.taskproject.viewmodel.DashboardViewModel

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    userId: String
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(userId) { viewModel.loadDashboard(userId) }

    if (uiState.isLoading) {
        LoadingIndicator()
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgBase),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Tableau de bord", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text("Vue d'ensemble de vos projets", fontSize = 13.sp, color = TextSecondary)
        }

        // Stats cards
        uiState.stats?.let { stats ->
            val totalTickets = stats.byStatus.values.sum()
            val completedTickets = stats.byStatus[TicketStatus.DONE] ?: 0
            val totalProjects = stats.projectProgress.size

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.ConfirmationNumber,
                        label = "Total tickets",
                        value = totalTickets.toString(),
                        color = Gold
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.CheckCircle,
                        label = "Terminés",
                        value = completedTickets.toString(),
                        color = StatusDone
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.FolderOpen,
                        label = "Projets",
                        value = totalProjects.toString(),
                        color = PriorityHigh
                    )
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.CheckBox,
                        label = "En cours",
                        value = (stats.byStatus[TicketStatus.IN_PROGRESS] ?: 0).toString(),
                        color = StatusInProgress
                    )
                }
            }

            // By priority bar chart
            if (stats.byPriority.isNotEmpty()) {
                item {
                    SectionCard(title = "Tickets par priorité") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val total = stats.byPriority.values.sum().coerceAtLeast(1)
                            Priority.values().forEach { p ->
                                val count = stats.byPriority[p] ?: 0
                                val fraction = count.toFloat() / total
                                PriorityBar(label = priorityLabel(p), count = count, fraction = fraction, color = priorityColor(p))
                            }
                        }
                    }
                }
            }

            // By status
            if (stats.byStatus.isNotEmpty()) {
                item {
                    SectionCard(title = "Tickets par statut") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val total = stats.byStatus.values.sum().coerceAtLeast(1)
                            TicketStatus.values().forEach { s ->
                                val count = stats.byStatus[s] ?: 0
                                val fraction = count.toFloat() / total
                                PriorityBar(label = statusLabel(s), count = count, fraction = fraction, color = statusColor(s))
                            }
                        }
                    }
                }
            }

            // Project progress
            if (stats.projectProgress.isNotEmpty()) {
                item {
                    SectionCard(title = "Progression des projets") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            stats.projectProgress.forEach { progress ->
                                ProjectProgressRow(progress)
                            }
                        }
                    }
                }
            }
        }

        // Recent activity
        if (uiState.activity.isNotEmpty()) {
            item {
                Text("Activité récente", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            }
            items(uiState.activity.take(20)) { activity ->
                ActivityListItem(activity)
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(32.dp).background(color.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
                }
                Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
            }
            Text(label, fontSize = 12.sp, color = TextSecondary)
        }
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            content()
        }
    }
}

@Composable
fun PriorityBar(label: String, count: Int, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = TextSecondary)
            Text("$count", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
        }
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(BgElevated, RoundedCornerShape(3.dp))) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .background(color, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
fun ProjectProgressRow(progress: ProjectProgress) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(progress.name, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text("${progress.done}/${progress.total}", fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.width(8.dp))
            Text("${progress.percent}%", fontSize = 12.sp, color = Gold, fontWeight = FontWeight.SemiBold)
        }
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(BgElevated, RoundedCornerShape(3.dp))) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.percent / 100f)
                    .height(6.dp)
                    .background(Gold, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
fun ActivityListItem(activity: ActivityItem) {
    val icon = if (activity.type == "comment_added") Icons.Default.Comment else Icons.Default.Add
    val description = when (activity.type) {
        "comment_added" -> "${activity.user.username} a commenté sur «${activity.ticketTitle}»"
        else -> "${activity.user.username} a créé «${activity.ticketTitle}»"
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(BgElevated, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Gold, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(description, fontSize = 13.sp, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(activity.projectName, fontSize = 11.sp, color = Gold)
                Text(DateUtils.formatRelative(activity.date), fontSize = 11.sp, color = TextMuted)
            }
        }
    }
}
