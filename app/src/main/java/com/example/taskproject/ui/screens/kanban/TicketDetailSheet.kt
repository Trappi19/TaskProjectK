package com.example.taskproject.ui.screens.kanban

import androidx.compose.animation.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import com.example.taskproject.viewmodel.KanbanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketDetailSheet(
    ticket: Ticket,
    projectId: String,
    userId: String,
    kanbanViewModel: KanbanViewModel,
    members: List<ProjectMember>,
    onDismiss: () -> Unit,
    onEdit: (Ticket) -> Unit,
    onDelete: (String) -> Unit
) {
    val activity by kanbanViewModel.activity.collectAsState()
    val reminders by kanbanViewModel.reminders.collectAsState()

    var commentText by remember { mutableStateOf("") }
    var newSubTaskTitle by remember { mutableStateOf("") }
    var showSubTaskInput by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(DetailTab.OVERVIEW) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(ticket.id) {
        kanbanViewModel.loadActivity(ticket.id)
        kanbanViewModel.loadReminders(ticket.id)
    }

    val ticketColor = ticket.color?.let {
        try { Color(android.graphics.Color.parseColor(it)) } catch (e: Exception) { null }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.97f).fillMaxHeight(0.95f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = BgCard),
            border = BorderStroke(1.dp, ticketColor?.copy(alpha = 0.4f) ?: BorderDefault)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ── Header ──────────────────────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ticketColor?.copy(alpha = 0.08f) ?: BgCard)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PriorityBadge(ticket.priority)
                                StatusBadge(ticket.status)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(ticket.title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Row {
                            IconButton(onClick = { onEdit(ticket) }) {
                                Icon(Icons.Default.Edit, null, tint = Gold, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Default.Delete, null, tint = PriorityCritical, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, null, tint = TextMuted, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Meta infos
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ticket.assignee?.let { assignee ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UserAvatar(assignee.username, assignee.avatar, size = 22)
                                Text(assignee.username, color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                        ticket.dueDate?.let { due ->
                            DueDateChip(due)
                        }
                        if (ticket.recurrence != Recurrence.NONE) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Repeat, null, tint = StatusInProgress, modifier = Modifier.size(13.dp))
                                Text(recurrenceLabel(ticket.recurrence), color = StatusInProgress, fontSize = 11.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Person, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                            Text(ticket.creator?.username ?: "", color = TextMuted, fontSize = 11.sp)
                        }
                    }

                    // Labels
                    if (ticket.labels.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ticket.labels.forEach { label ->
                                val lColor = try { Color(android.graphics.Color.parseColor(label.color)) } catch (e: Exception) { Gold }
                                Box(
                                    modifier = Modifier
                                        .background(lColor.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) { Text(label.name, color = lColor, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
                            }
                        }
                    }
                }

                // ── Tabs ──────────────────────────────────────────────────────
                ScrollableTabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = BgSurface,
                    contentColor = Gold,
                    edgePadding = 0.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab.ordinal]),
                            color = Gold
                        )
                    }
                ) {
                    DetailTab.values().forEach { tab ->
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            text = { Text(tab.label, fontSize = 13.sp) },
                            selectedContentColor = Gold,
                            unselectedContentColor = TextMuted
                        )
                    }
                }

                HorizontalDivider(color = BorderDefault)

                // ── Content ────────────────────────────────────────────────────
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        DetailTab.OVERVIEW -> {
                            // Description
                            if (!ticket.description.isNullOrBlank()) {
                                item {
                                    Column {
                                        SectionHeader("Description")
                                        Text(ticket.description, color = TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                                    }
                                }
                            }

                            // Sous-tâches
                            item {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        SectionHeader("Sous-tâches", modifier = Modifier.weight(1f))
                                        val done = ticket.subTasks.count { it.isCompleted }
                                        Text("$done/${ticket.subTasks.size}", color = TextMuted, fontSize = 12.sp)
                                        IconButton(onClick = { showSubTaskInput = !showSubTaskInput }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Add, null, tint = Gold, modifier = Modifier.size(16.dp))
                                        }
                                    }

                                    // Progress bar
                                    if (ticket.subTasks.isNotEmpty()) {
                                        val progress = ticket.subTasks.count { it.isCompleted }.toFloat() / ticket.subTasks.size
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier.fillMaxWidth().height(4.dp),
                                            color = Gold,
                                            trackColor = BgElevated
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }

                                    AnimatedVisibility(visible = showSubTaskInput) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                                            OutlinedTextField(
                                                value = newSubTaskTitle,
                                                onValueChange = { newSubTaskTitle = it },
                                                placeholder = { Text("Nouvelle sous-tâche", color = TextMuted) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Gold, unfocusedBorderColor = BorderDefault,
                                                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                                )
                                            )
                                            IconButton(onClick = {
                                                if (newSubTaskTitle.isNotBlank()) {
                                                    kanbanViewModel.createSubTask(ticket.id, newSubTaskTitle.trim())
                                                    newSubTaskTitle = ""
                                                    showSubTaskInput = false
                                                }
                                            }) { Icon(Icons.Default.Check, null, tint = Gold) }
                                        }
                                    }
                                }
                            }

                            items(ticket.subTasks, key = { it.id }) { sub ->
                                SubTaskRow(
                                    subTask = sub,
                                    onToggle = { kanbanViewModel.toggleSubTask(sub.id, ticket.id, !sub.isCompleted) },
                                    onDelete = { kanbanViewModel.deleteSubTask(sub.id, ticket.id) }
                                )
                            }
                        }

                        DetailTab.COMMENTS -> {
                            items(ticket.comments, key = { it.id }) { comment ->
                                CommentRow(
                                    comment = comment,
                                    currentUserId = userId,
                                    onDelete = { kanbanViewModel.deleteComment(comment.id, ticket.id) }
                                )
                            }

                            if (ticket.comments.isEmpty()) {
                                item {
                                    EmptyState(icon = Icons.Default.ChatBubbleOutline, title = "Aucun commentaire")
                                }
                            }
                        }

                        DetailTab.ACTIVITY -> {
                            items(activity, key = { it.id }) { log ->
                                ActivityRow(log = log)
                            }
                            if (activity.isEmpty()) {
                                item { EmptyState(icon = Icons.Default.History, title = "Aucune activité") }
                            }
                        }

                        DetailTab.REMINDERS -> {
                            items(reminders, key = { it.id }) { reminder ->
                                ReminderRow(
                                    reminder = reminder,
                                    onDelete = { kanbanViewModel.deleteReminder(reminder.id) }
                                )
                            }
                            if (reminders.isEmpty()) {
                                item { EmptyState(icon = Icons.Default.Notifications, title = "Aucun rappel") }
                            }
                            item {
                                AddReminderSection(
                                    onAdd = { date, type -> kanbanViewModel.createReminder(ticket.id, userId, date, type) }
                                )
                            }
                        }
                    }
                }

                // ── Comment input (visible dans tab Comments) ──────────────────
                AnimatedVisibility(visible = activeTab == DetailTab.COMMENTS) {
                    Column {
                        HorizontalDivider(color = BorderDefault)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { commentText = it },
                                placeholder = { Text("Ajouter un commentaire…", color = TextMuted, fontSize = 13.sp) },
                                modifier = Modifier.weight(1f),
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Gold, unfocusedBorderColor = BorderDefault,
                                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                )
                            )
                            IconButton(
                                onClick = {
                                    if (commentText.isNotBlank()) {
                                        kanbanViewModel.createComment(ticket.id, userId, commentText.trim())
                                        commentText = ""
                                    }
                                },
                                enabled = commentText.isNotBlank()
                            ) {
                                Icon(Icons.Default.Send, null, tint = if (commentText.isNotBlank()) Gold else TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation suppression
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = BgCard,
            title = { Text("Supprimer ce ticket ?", color = TextPrimary) },
            text = { Text("Cette action est irréversible.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { onDelete(ticket.id); showDeleteConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PriorityCritical)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Annuler", color = TextSecondary) }
            }
        )
    }
}

enum class DetailTab(val label: String) {
    OVERVIEW("Aperçu"),
    COMMENTS("Commentaires"),
    ACTIVITY("Activité"),
    REMINDERS("Rappels")
}

private fun recurrenceLabel(rec: Recurrence) = when (rec) {
    Recurrence.NONE -> "Aucune"
    Recurrence.DAILY -> "Quotidien"
    Recurrence.WEEKLY -> "Hebdomadaire"
    Recurrence.MONTHLY -> "Mensuel"
}

// ── SubTask Row ────────────────────────────────────────────────────────────────

@Composable
fun SubTaskRow(subTask: SubTask, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = subTask.isCompleted,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = Gold, uncheckedColor = TextMuted)
        )
        Text(
            subTask.title,
            color = if (subTask.isCompleted) TextMuted else TextPrimary,
            fontSize = 14.sp,
            textDecoration = if (subTask.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Close, null, tint = TextMuted, modifier = Modifier.size(14.dp))
        }
    }
}

// ── Comment Row ────────────────────────────────────────────────────────────────

@Composable
fun CommentRow(comment: Comment, currentUserId: String, onDelete: () -> Unit) {
    val isOwn = comment.authorId == currentUserId
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOwn) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isOwn) {
            UserAvatar(comment.author?.username ?: "?", size = 28)
            Spacer(Modifier.width(8.dp))
        }
        Column(horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start) {
            Text(comment.author?.username ?: "", color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .background(
                        if (isOwn) GoldMuted else BgElevated,
                        RoundedCornerShape(
                            topStart = if (isOwn) 12.dp else 4.dp,
                            topEnd = if (isOwn) 4.dp else 12.dp,
                            bottomStart = 12.dp, bottomEnd = 12.dp
                        )
                    )
                    .padding(10.dp)
            ) {
                Text(comment.content, color = TextPrimary, fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(DateUtils.formatRelative(comment.createdAt), color = TextMuted, fontSize = 10.sp)
                if (isOwn) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Delete, null, tint = TextMuted, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
        if (isOwn) {
            Spacer(Modifier.width(8.dp))
            UserAvatar(comment.author?.username ?: "?", size = 28)
        }
    }
}

// ── Activity Row ───────────────────────────────────────────────────────────────

@Composable
fun ActivityRow(log: ActivityLog) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(BgElevated, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                when (log.action) {
                    ActivityAction.CREATED -> Icons.Default.Add
                    ActivityAction.COMMENTED -> Icons.Default.ChatBubble
                    ActivityAction.STATUS_CHANGED -> Icons.Default.SwapHoriz
                    ActivityAction.PRIORITY_CHANGED -> Icons.Default.Flag
                    ActivityAction.ASSIGNED -> Icons.Default.PersonAdd
                    ActivityAction.ATTACHMENT_ADDED -> Icons.Default.AttachFile
                },
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                buildString {
                    append(log.user?.username ?: "")
                    append(" ")
                    append(when (log.action) {
                        ActivityAction.CREATED -> "a créé le ticket"
                        ActivityAction.COMMENTED -> "a commenté"
                        ActivityAction.STATUS_CHANGED -> "a changé le statut → ${log.newValue ?: ""}"
                        ActivityAction.PRIORITY_CHANGED -> "a changé la priorité → ${log.newValue ?: ""}"
                        ActivityAction.ASSIGNED -> "a assigné à ${log.newValue ?: ""}"
                        ActivityAction.ATTACHMENT_ADDED -> "a ajouté une pièce jointe"
                    })
                },
                color = TextSecondary, fontSize = 13.sp
            )
            Text(DateUtils.formatRelative(log.createdAt), color = TextMuted, fontSize = 11.sp)
        }
    }
}

// ── Reminder Row ───────────────────────────────────────────────────────────────

@Composable
fun ReminderRow(reminder: Reminder, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgElevated, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Default.Notifications, null, tint = if (reminder.sent) TextMuted else Gold, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(DateUtils.formatDateTime(reminder.reminderDate), color = TextPrimary, fontSize = 13.sp)
            Text(
                buildString {
                    append(if (reminder.type == ReminderType.PUSH) "Notification" else "Email")
                    if (reminder.sent) append(" · Envoyé")
                },
                color = TextMuted, fontSize = 11.sp
            )
        }
        if (!reminder.sent) {
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, null, tint = TextMuted, modifier = Modifier.size(14.dp))
            }
        }
    }
}

// ── Add Reminder ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderSection(onAdd: (Long, ReminderType) -> Unit) {
    var selectedType by remember { mutableStateOf(ReminderType.PUSH) }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgElevated, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader("Ajouter un rappel")

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReminderType.values().forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(if (type == ReminderType.PUSH) "Notification" else "Email", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldMuted, selectedLabelColor = Gold
                    )
                )
            }
        }

        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, BorderDefault),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
        ) {
            Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                datePickerState.selectedDateMillis?.let { DateUtils.formatDate(it) } ?: "Choisir une date",
                fontSize = 13.sp
            )
        }

        GoldButton(
            text = "Créer le rappel",
            onClick = {
                val date = datePickerState.selectedDateMillis ?: return@GoldButton
                onAdd(date, selectedType)
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Default.NotificationAdd
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("OK", color = Gold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuler", color = TextSecondary) }
            },
            colors = DatePickerDefaults.colors(containerColor = BgCard)
        ) {
            DatePicker(state = datePickerState, colors = DatePickerDefaults.colors(
                containerColor = BgCard,
                titleContentColor = TextPrimary,
                headlineContentColor = TextPrimary,
                weekdayContentColor = TextMuted,
                subheadContentColor = TextSecondary,
                navigationContentColor = TextSecondary,
                yearContentColor = TextPrimary,
                currentYearContentColor = Gold,
                selectedYearContainerColor = Gold,
                selectedYearContentColor = BgBase,
                selectedDayContainerColor = Gold,
                selectedDayContentColor = BgBase,
                todayContentColor = Gold,
                todayDateBorderColor = Gold,
                dayContentColor = TextPrimary
            ))
        }
    }
}

@Composable
private fun Modifier.tabIndicatorOffset(tabPosition: TabPosition): Modifier {
    return this.then(
        Modifier.wrapContentSize(Alignment.BottomStart)
            .offset(x = tabPosition.left)
            .width(tabPosition.width)
            .height(2.dp)
    )
}
