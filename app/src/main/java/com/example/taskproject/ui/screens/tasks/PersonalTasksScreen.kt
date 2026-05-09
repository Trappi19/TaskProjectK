package com.example.taskproject.ui.screens.tasks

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import com.example.taskproject.viewmodel.PersonalTaskViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalTasksScreen(
    viewModel: PersonalTaskViewModel,
    userId: String
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(userId) { viewModel.loadTasks(userId) }

    val activeTasks = uiState.tasks.filter { !it.isCompleted }
    val completedTasks = uiState.tasks.filter { it.isCompleted }

    val groupedActive = activeTasks.groupBy { it.priority }

    Scaffold(
        containerColor = BgBase,
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }, containerColor = Gold, contentColor = BgBase) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Tâches personnelles", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("${activeTasks.size} tâche(s) active(s)", fontSize = 13.sp, color = TextSecondary)
            }

            if (activeTasks.isEmpty() && completedTasks.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.CheckCircleOutline,
                        title = "Aucune tâche",
                        subtitle = "Ajoutez votre première tâche personnelle",
                        action = { GoldButton("Ajouter", onClick = { showCreateDialog = true }, icon = Icons.Default.Add) }
                    )
                }
            }

            // Active tasks by priority
            Priority.values().reversed().forEach { priority ->
                val tasks = groupedActive[priority] ?: emptyList()
                if (tasks.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).background(priorityColor(priority), RoundedCornerShape(2.dp)))
                            Text(priorityLabel(priority), fontSize = 12.sp, color = priorityColor(priority), fontWeight = FontWeight.SemiBold)
                            Text("(${tasks.size})", fontSize = 12.sp, color = TextMuted)
                        }
                    }
                    items(tasks, key = { it.id }) { task ->
                        PersonalTaskItem(
                            task = task,
                            onToggle = { viewModel.toggleTask(task.id, userId) },
                            onDelete = { viewModel.deleteTask(task.id) }
                        )
                    }
                }
            }

            // Completed section
            if (completedTasks.isNotEmpty()) {
                item {
                    TextButton(onClick = { showCompleted = !showCompleted }) {
                        Icon(
                            if (showCompleted) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            null, tint = TextMuted, modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Terminées (${completedTasks.size})", color = TextMuted, fontSize = 13.sp)
                    }
                }
                if (showCompleted) {
                    items(completedTasks, key = { it.id }) { task ->
                        PersonalTaskItem(
                            task = task,
                            onToggle = { viewModel.toggleTask(task.id, userId) },
                            onDelete = { viewModel.deleteTask(task.id) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showCreateDialog) {
        CreatePersonalTaskDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, priority, dueDate ->
                viewModel.createTask(userId, title, priority, dueDate)
                showCreateDialog = false
            }
        )
    }
}

@Composable
fun PersonalTaskItem(
    task: PersonalTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Gold,
                    uncheckedColor = BorderDefault,
                    checkmarkColor = BgBase
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    fontSize = 14.sp,
                    color = if (task.isCompleted) TextMuted else TextPrimary,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PriorityBadge(task.priority)
                    task.dueDate?.let { DueDateChip(it) }
                    task.linkedTicketId?.let {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Default.Link, null, tint = Gold, modifier = Modifier.size(11.dp))
                            Text("Ticket lié", fontSize = 10.sp, color = Gold)
                        }
                    }
                }
            }
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.MoreVert, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(BgElevated)) {
                    DropdownMenuItem(
                        text = { Text("Supprimer", color = PriorityCritical) },
                        onClick = { showMenu = false; onDelete() },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = PriorityCritical) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePersonalTaskDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Priority, Long?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(Priority.MEDIUM) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var dueDate by remember { mutableStateOf<Long?>(null) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueDate = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text("OK", color = Gold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Annuler", color = TextSecondary) } },
            colors = DatePickerDefaults.colors(containerColor = BgCard)
        ) {
            DatePicker(state = datePickerState, colors = DatePickerDefaults.colors(containerColor = BgCard, selectedDayContainerColor = Gold, todayDateBorderColor = Gold))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = { Text("Nouvelle tâche", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AppTextField(
                    value = title,
                    onValueChange = { title = it; titleError = null },
                    label = "Titre *",
                    isError = titleError != null,
                    errorMessage = titleError
                )
                Column {
                    Text("Priorité", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Priority.values().forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(priorityLabel(p), fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = priorityColor(p).copy(alpha = 0.2f),
                                    selectedLabelColor = priorityColor(p)
                                )
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (dueDate != null) Gold else TextSecondary),
                    border = BorderStroke(1.dp, if (dueDate != null) Gold else BorderDefault)
                ) {
                    Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(dueDate?.let { DateUtils.formatDate(it) } ?: "Échéance (optionnel)", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = "Créer",
                onClick = {
                    if (title.isBlank()) { titleError = "Titre requis"; return@GoldButton }
                    onCreate(title.trim(), priority, dueDate)
                },
                icon = Icons.Default.Add
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler", color = TextSecondary) } }
    )
}
