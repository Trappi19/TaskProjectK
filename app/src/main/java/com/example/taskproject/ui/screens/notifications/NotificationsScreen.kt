package com.example.taskproject.ui.screens.notifications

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import com.example.taskproject.viewmodel.NotificationViewModel

@Composable
fun NotificationsScreen(
    viewModel: NotificationViewModel,
    userId: String
) {
    val notifications by viewModel.notifications.collectAsState()

    LaunchedEffect(userId) { viewModel.load(userId) }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Notifications", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            if (viewModel.unreadCount > 0) {
                TextButton(onClick = { viewModel.markAllRead(userId) }) {
                    Text("Tout lire", color = Gold, fontSize = 13.sp)
                }
            }
        }

        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Default.Notifications,
                    title = "Aucune notification",
                    subtitle = "Vous êtes à jour !"
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    NotificationItem(
                        notification = notif,
                        onMarkRead = { if (!notif.isRead) viewModel.markRead(notif.id) },
                        onDelete = { viewModel.delete(notif.id) }
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
fun NotificationItem(
    notification: Notification,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onMarkRead),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!notification.isRead) GoldMuted.copy(alpha = 0.3f) else BgCard
        ),
        border = BorderStroke(1.dp, if (!notification.isRead) Gold.copy(alpha = 0.3f) else BorderDefault)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(
                    notifColor(notification.type).copy(alpha = 0.15f), RoundedCornerShape(8.dp)
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(notifIcon(notification.type), null, tint = notifColor(notification.type), modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(notifLabel(notification.type), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(notification.message, fontSize = 13.sp, color = TextSecondary, maxLines = 2)
                Text(DateUtils.formatRelative(notification.createdAt), fontSize = 11.sp, color = TextMuted)
            }
            Row {
                if (!notification.isRead) {
                    Box(modifier = Modifier.size(8.dp).background(Gold, androidx.compose.foundation.shape.CircleShape))
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, null, tint = TextMuted, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

fun notifLabel(type: NotificationType) = when (type) {
    NotificationType.TICKET_ASSIGNED -> "Ticket assigné"
    NotificationType.TICKET_COMMENTED -> "Nouveau commentaire"
    NotificationType.TICKET_MENTIONED -> "Mention"
    NotificationType.REMINDER -> "Rappel"
}

fun notifIcon(type: NotificationType): ImageVector = when (type) {
    NotificationType.TICKET_ASSIGNED -> Icons.Default.AssignmentInd
    NotificationType.TICKET_COMMENTED -> Icons.Default.Comment
    NotificationType.TICKET_MENTIONED -> Icons.Default.AlternateEmail
    NotificationType.REMINDER -> Icons.Default.Alarm
}

fun notifColor(type: NotificationType) = when (type) {
    NotificationType.TICKET_ASSIGNED -> PriorityHigh
    NotificationType.TICKET_COMMENTED -> StatusInProgress
    NotificationType.TICKET_MENTIONED -> PriorityMedium
    NotificationType.REMINDER -> Gold
}
