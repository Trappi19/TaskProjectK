package com.example.taskproject.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.Priority
import com.example.taskproject.data.model.TicketStatus
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils

// ── Avatar ─────────────────────────────────────────────────────────────────────

@Composable
fun UserAvatar(
    username: String,
    avatarUrl: String? = null,
    size: Int = 32,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(GoldMuted)
            .border(1.dp, BorderGold, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = username.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
            color = Gold,
            fontSize = (size / 2.5f).sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ── Priority Badge ─────────────────────────────────────────────────────────────

fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.LOW -> PriorityLow
    Priority.MEDIUM -> PriorityMedium
    Priority.HIGH -> PriorityHigh
    Priority.CRITICAL -> PriorityCritical
}

fun priorityLabel(priority: Priority): String = when (priority) {
    Priority.LOW -> "Faible"
    Priority.MEDIUM -> "Moyen"
    Priority.HIGH -> "Élevé"
    Priority.CRITICAL -> "Critique"
}

fun statusColor(status: TicketStatus): Color = when (status) {
    TicketStatus.BACKLOG -> StatusBacklog
    TicketStatus.IN_PROGRESS -> StatusInProgress
    TicketStatus.REVIEW -> StatusReview
    TicketStatus.DONE -> StatusDone
}

fun statusLabel(status: TicketStatus): String = when (status) {
    TicketStatus.BACKLOG -> "Backlog"
    TicketStatus.IN_PROGRESS -> "En cours"
    TicketStatus.REVIEW -> "Révision"
    TicketStatus.DONE -> "Terminé"
}

@Composable
fun PriorityBadge(priority: Priority, modifier: Modifier = Modifier) {
    val color = priorityColor(priority)
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(priorityLabel(priority), color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatusBadge(status: TicketStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(statusLabel(status), color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ── Card ───────────────────────────────────────────────────────────────────────

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val mod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Card(
        modifier = mod,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderDefault),
        content = { Column(modifier = Modifier.padding(16.dp), content = content) }
    )
}

// ── Button ─────────────────────────────────────────────────────────────────────

@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        enabled = enabled && !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgBase),
        shape = RoundedCornerShape(10.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = BgBase, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

// ── Input ──────────────────────────────────────────────────────────────────────

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    trailingIcon: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    var passwordVisible by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder, color = TextMuted) },
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else maxLines,
            isError = isError,
            visualTransformation = if (isPassword && !passwordVisible)
                androidx.compose.ui.text.input.PasswordVisualTransformation()
            else
                androidx.compose.ui.text.input.VisualTransformation.None,
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    }
                }
            } else trailingIcon,
            leadingIcon = leadingIcon,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold,
                unfocusedBorderColor = BorderDefault,
                focusedLabelColor = Gold,
                unfocusedLabelColor = TextMuted,
                cursorColor = Gold,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                errorBorderColor = PriorityCritical,
                errorLabelColor = PriorityCritical
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (isError && errorMessage != null) {
            Text(errorMessage, color = PriorityCritical, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
        }
    }
}

// ── Empty State ────────────────────────────────────────────────────────────────

@Composable
fun EmptyState(
    icon: ImageVector = Icons.Default.Inbox,
    title: String,
    subtitle: String? = null,
    action: @Composable (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, color = TextSecondary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = TextMuted, fontSize = 13.sp)
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

// ── Loading ────────────────────────────────────────────────────────────────────

@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Gold)
    }
}

// ── Section Header ─────────────────────────────────────────────────────────────

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = modifier.padding(bottom = 8.dp)
    )
}

// ── Color Dot ──────────────────────────────────────────────────────────────────

@Composable
fun ColorDot(colorHex: String, size: Int = 12, modifier: Modifier = Modifier) {
    val color = try { Color(android.graphics.Color.parseColor(colorHex)) } catch (e: Exception) { Gold }
    Box(
        modifier = modifier.size(size.dp).clip(CircleShape).background(color)
    )
}

// ── Due Date chip ──────────────────────────────────────────────────────────────

@Composable
fun DueDateChip(dueDate: Long, modifier: Modifier = Modifier) {
    val isOverdue = DateUtils.isOverdue(dueDate)
    val color = if (isOverdue) PriorityCritical else TextMuted
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
        Text(DateUtils.formatDate(dueDate), color = color, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

// ── Snackbar helper ────────────────────────────────────────────────────────────

@Composable
fun ErrorSnackbar(message: String?, onDismiss: () -> Unit) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        if (message != null) {
            Snackbar(
                modifier = Modifier.padding(16.dp),
                action = { TextButton(onClick = onDismiss) { Text("OK", color = Gold) } },
                containerColor = BgElevated,
                contentColor = TextPrimary
            ) { Text(message, color = PriorityCritical) }
        }
    }
}

// ── Color picker ───────────────────────────────────────────────────────────────

val PROJECT_COLORS = listOf(
    "#c9a84c", "#ef4444", "#f97316", "#f59e0b", "#22c55e",
    "#06b6d4", "#3b82f6", "#8b5cf6", "#ec4899", "#64748b"
)

@Composable
fun ColorPicker(selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PROJECT_COLORS.forEach { hex ->
            val color = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Gold }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        if (selected == hex) 2.dp else 0.dp,
                        Color.White, CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}
