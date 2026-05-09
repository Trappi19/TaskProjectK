package com.example.taskproject.ui.screens.kanban

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.viewmodel.KanbanViewModel
import com.example.taskproject.viewmodel.ProjectViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanbanScreen(
    projectId: String,
    userId: String,
    kanbanViewModel: KanbanViewModel,
    projectViewModel: ProjectViewModel,
    onBack: () -> Unit
) {
    val uiState by kanbanViewModel.uiState.collectAsState()
    val selectedTicket by kanbanViewModel.selectedTicket.collectAsState()
    val project by projectViewModel.selectedProject.collectAsState()
    val members by projectViewModel.members.collectAsState()

    var showCreateTicket by remember { mutableStateOf(false) }
    var defaultColumnId by remember { mutableStateOf("") }
    var editingTicket by remember { mutableStateOf<Ticket?>(null) }
    var viewMode by remember { mutableStateOf(ViewMode.KANBAN) }
    var showFilters by remember { mutableStateOf(false) }
    var addingColumn by remember { mutableStateOf(false) }
    var newColumnName by remember { mutableStateOf("") }

    LaunchedEffect(projectId) {
        kanbanViewModel.loadData(projectId)
        projectViewModel.loadProject(projectId)
    }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {
        // ── Header ─────────────────────────────────────────────────────────────
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    project?.let { ColorDot(it.color, size = 12) }
                    Text(project?.name ?: "Kanban", color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = TextSecondary) }
            },
            actions = {
                // Toggle vue
                Row(
                    modifier = Modifier
                        .background(BgElevated, RoundedCornerShape(8.dp))
                        .border(1.dp, BorderDefault, RoundedCornerShape(8.dp))
                ) {
                    IconButton(
                        onClick = { viewMode = ViewMode.KANBAN },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.ViewKanban, null, tint = if (viewMode == ViewMode.KANBAN) Gold else TextMuted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { viewMode = ViewMode.LIST },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.List, null, tint = if (viewMode == ViewMode.LIST) Gold else TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
                // Filtres
                val filterCount = uiState.filters.activeCount
                IconButton(onClick = { showFilters = !showFilters }) {
                    BadgedBox(badge = {
                        if (filterCount > 0) Badge(containerColor = Gold, contentColor = BgBase) { Text("$filterCount", fontSize = 9.sp) }
                    }) {
                        Icon(Icons.Default.FilterList, null, tint = if (showFilters || filterCount > 0) Gold else TextSecondary)
                    }
                }
                // Nouveau ticket
                IconButton(onClick = { defaultColumnId = uiState.columns.firstOrNull()?.id ?: ""; showCreateTicket = true }) {
                    Icon(Icons.Default.Add, null, tint = Gold)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = BgSurface)
        )

        // ── Filtres ────────────────────────────────────────────────────────────
        AnimatedVisibility(visible = showFilters, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            FiltersBar(
                filters = uiState.filters,
                members = members,
                labels = project?.labels ?: emptyList(),
                onFiltersChange = { kanbanViewModel.setFilters(it) },
                onReset = { kanbanViewModel.resetFilters() }
            )
        }

        // ── Contenu ────────────────────────────────────────────────────────────
        if (uiState.isLoading) {
            LoadingIndicator(Modifier.weight(1f))
        } else when (viewMode) {
            ViewMode.KANBAN -> KanbanBoard(
                columns = uiState.columns,
                tickets = kanbanViewModel.getFilteredTickets(),
                isLoading = uiState.isLoading,
                addingColumn = addingColumn,
                newColumnName = newColumnName,
                onNewColumnNameChange = { newColumnName = it },
                onAddColumn = {
                    if (newColumnName.isNotBlank()) {
                        kanbanViewModel.createColumn(projectId, newColumnName)
                        newColumnName = ""
                        addingColumn = false
                    }
                },
                onStartAddColumn = { addingColumn = true },
                onCancelAddColumn = { addingColumn = false; newColumnName = "" },
                onAddTicket = { colId -> defaultColumnId = colId; showCreateTicket = true },
                onTicketClick = { ticket -> kanbanViewModel.loadTicketDetail(ticket.id) },
                onRenameColumn = { colId, name -> kanbanViewModel.updateColumn(colId, name = name, projectId = projectId) },
                onDeleteColumn = { colId -> kanbanViewModel.deleteColumn(colId, projectId) },
                onMoveTicket = { ticketId, newColId -> kanbanViewModel.moveTicket(ticketId, newColId, projectId) },
                onReorderColumns = { ids -> kanbanViewModel.reorderColumns(projectId, ids) }
            )
            ViewMode.LIST -> TicketListView(
                tickets = kanbanViewModel.getFilteredTickets(),
                columns = uiState.columns,
                onTicketClick = { ticket -> kanbanViewModel.loadTicketDetail(ticket.id) },
                onEditTicket = { editingTicket = it },
                onDeleteTicket = { kanbanViewModel.deleteTicket(it) }
            )
        }
    }

    // ── Dialogs ────────────────────────────────────────────────────────────────
    if (showCreateTicket) {
        TicketFormDialog(
            columns = uiState.columns,
            members = members,
            defaultColumnId = defaultColumnId,
            initialData = null,
            onDismiss = { showCreateTicket = false },
            onSubmit = { data ->
                kanbanViewModel.createTicket(
                    projectId, data.columnId, data.title, data.description,
                    data.status, data.priority, data.color, data.dueDate,
                    data.recurrence, data.assigneeId, userId, data.labelIds
                )
                showCreateTicket = false
            }
        )
    }

    editingTicket?.let { ticket ->
        TicketFormDialog(
            columns = uiState.columns,
            members = members,
            defaultColumnId = ticket.columnId ?: "",
            initialData = ticket,
            onDismiss = { editingTicket = null },
            onSubmit = { data ->
                kanbanViewModel.updateTicket(
                    ticket.id, data.title, data.description, data.status,
                    data.priority, data.color, data.dueDate, data.dueDate == null,
                    data.recurrence, data.assigneeId, data.assigneeId == null,
                    data.columnId, data.labelIds, projectId, userId
                )
                editingTicket = null
            }
        )
    }

    selectedTicket?.let { ticket ->
        TicketDetailSheet(
            ticket = ticket,
            projectId = projectId,
            userId = userId,
            kanbanViewModel = kanbanViewModel,
            members = members,
            onDismiss = { kanbanViewModel.clearSelectedTicket() },
            onEdit = { editingTicket = it; kanbanViewModel.clearSelectedTicket() },
            onDelete = { kanbanViewModel.deleteTicket(it); kanbanViewModel.clearSelectedTicket() }
        )
    }
}

enum class ViewMode { KANBAN, LIST }

// ── Kanban Board ───────────────────────────────────────────────────────────────

@Composable
fun KanbanBoard(
    columns: List<Column>,
    tickets: List<Ticket>,
    isLoading: Boolean,
    addingColumn: Boolean,
    newColumnName: String,
    onNewColumnNameChange: (String) -> Unit,
    onAddColumn: () -> Unit,
    onStartAddColumn: () -> Unit,
    onCancelAddColumn: () -> Unit,
    onAddTicket: (String) -> Unit,
    onTicketClick: (Ticket) -> Unit,
    onRenameColumn: (String, String) -> Unit,
    onDeleteColumn: (String) -> Unit,
    onMoveTicket: (String, String) -> Unit,
    onReorderColumns: (List<String>) -> Unit
) {
    val ticketsByColumn = remember(tickets, columns) {
        val map = mutableMapOf<String, MutableList<Ticket>>()
        columns.forEach { map[it.id] = mutableListOf() }
        val firstColId = columns.firstOrNull()?.id
        tickets.forEach { t ->
            val colId = if (t.columnId != null && map.containsKey(t.columnId)) t.columnId else firstColId
            if (colId != null) map.getOrPut(colId) { mutableListOf() }.add(t)
        }
        map
    }

    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        columns.forEach { column ->
            KanbanColumnView(
                column = column,
                tickets = ticketsByColumn[column.id] ?: emptyList(),
                onAddTicket = { onAddTicket(column.id) },
                onTicketClick = onTicketClick,
                onRename = { name -> onRenameColumn(column.id, name) },
                onDelete = { onDeleteColumn(column.id) },
                onMoveTicket = { ticketId -> onMoveTicket(ticketId, column.id) }
            )
        }

        // Ajouter colonne
        Column(modifier = Modifier.width(260.dp)) {
            AnimatedVisibility(visible = addingColumn) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = BgCard),
                    border = BorderStroke(1.dp, BorderDefault)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newColumnName,
                            onValueChange = onNewColumnNameChange,
                            placeholder = { Text("Nom de la colonne", color = TextMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold, unfocusedBorderColor = BorderDefault,
                                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldButton("Ajouter", onClick = onAddColumn, modifier = Modifier.weight(1f), icon = Icons.Default.Add)
                            IconButton(onClick = onCancelAddColumn) {
                                Icon(Icons.Default.Close, null, tint = TextMuted)
                            }
                        }
                    }
                }
            }
            if (!addingColumn) {
                OutlinedButton(
                    onClick = onStartAddColumn,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderDefault.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ajouter une colonne", fontSize = 13.sp)
                }
            }
        }
    }
}

// ── Column View ────────────────────────────────────────────────────────────────

@Composable
fun KanbanColumnView(
    column: Column,
    tickets: List<Ticket>,
    onAddTicket: () -> Unit,
    onTicketClick: (Ticket) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onMoveTicket: (String) -> Unit
) {
    var isRenaming by remember { mutableStateOf(false) }
    var renameValue by remember { mutableStateOf(column.name) }
    var showMenu by remember { mutableStateOf(false) }
    val colColor = try { Color(android.graphics.Color.parseColor(column.color)) } catch (e: Exception) { StatusBacklog }

    Card(
        modifier = Modifier.width(260.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BgSurface),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Header colonne
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.size(8.dp).background(colColor, RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(8.dp))
                if (isRenaming) {
                    OutlinedTextField(
                        value = renameValue,
                        onValueChange = { renameValue = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f).height(40.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                        )
                    )
                    IconButton(onClick = { onRename(renameValue); isRenaming = false }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Check, null, tint = Gold, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Text(
                        column.name, color = TextPrimary, fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp, modifier = Modifier.weight(1f)
                    )
                    Text("${tickets.size}", color = TextMuted, fontSize = 12.sp)
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.MoreVert, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(BgElevated)) {
                            DropdownMenuItem(
                                text = { Text("Renommer", color = TextPrimary) },
                                onClick = { showMenu = false; isRenaming = true; renameValue = column.name },
                                leadingIcon = { Icon(Icons.Default.Edit, null, tint = TextSecondary) }
                            )
                            DropdownMenuItem(
                                text = { Text("Supprimer", color = PriorityCritical) },
                                onClick = { showMenu = false; onDelete() },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = PriorityCritical) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Tickets
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 600.dp)
            ) {
                items(tickets, key = { it.id }) { ticket ->
                    TicketCard(ticket = ticket, onClick = { onTicketClick(ticket) })
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bouton ajouter ticket
            TextButton(
                onClick = onAddTicket,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = TextMuted)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ajouter un ticket", fontSize = 13.sp)
            }
        }
    }
}

// ── Ticket Card ────────────────────────────────────────────────────────────────

@Composable
fun TicketCard(ticket: Ticket, onClick: () -> Unit) {
    val ticketColor = ticket.color?.let {
        try { Color(android.graphics.Color.parseColor(it)) } catch (e: Exception) { null }
    }
    val priorityColor = priorityColor(ticket.priority)

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, ticketColor?.copy(alpha = 0.5f) ?: BorderDefault)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (ticketColor != null) Modifier.background(ticketColor.copy(alpha = 0.05f)) else Modifier)
                .padding(10.dp)
        ) {
            // Labels
            if (ticket.labels.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                    ticket.labels.take(3).forEach { label ->
                        val lColor = try { Color(android.graphics.Color.parseColor(label.color)) } catch (e: Exception) { Gold }
                        Box(
                            modifier = Modifier
                                .background(lColor.copy(alpha = 0.2f), RoundedCornerShape(3.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) { Text(label.name, fontSize = 9.sp, color = lColor, fontWeight = FontWeight.Medium) }
                    }
                }
            }

            Text(ticket.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)

            if (!ticket.description.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(ticket.description, color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                PriorityBadge(ticket.priority)
                Spacer(Modifier.weight(1f))

                if (ticket.dueDate != null) {
                    DueDateChip(ticket.dueDate, modifier = Modifier.padding(end = 6.dp))
                }

                if (ticket.commentCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.ChatBubbleOutline, null, tint = TextMuted, modifier = Modifier.size(11.dp))
                        Text("${ticket.commentCount}", color = TextMuted, fontSize = 10.sp)
                    }
                }

                ticket.assignee?.let {
                    Spacer(Modifier.width(6.dp))
                    UserAvatar(it.username, it.avatar, size = 20)
                }
            }
        }
    }
}

// ── List View ──────────────────────────────────────────────────────────────────

@Composable
fun TicketListView(
    tickets: List<Ticket>,
    columns: List<Column>,
    onTicketClick: (Ticket) -> Unit,
    onEditTicket: (Ticket) -> Unit,
    onDeleteTicket: (String) -> Unit
) {
    val columnMap = remember(columns) { columns.associateBy { it.id } }

    if (tickets.isEmpty()) {
        EmptyState(icon = Icons.Default.ConfirmationNumber, title = "Aucun ticket", subtitle = "Créez votre premier ticket")
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tickets, key = { it.id }) { ticket ->
                TicketListItem(
                    ticket = ticket,
                    columnName = columnMap[ticket.columnId]?.name,
                    onClick = { onTicketClick(ticket) },
                    onEdit = { onEditTicket(ticket) },
                    onDelete = { onDeleteTicket(ticket.id) }
                )
            }
        }
    }
}

@Composable
fun TicketListItem(
    ticket: Ticket,
    columnName: String?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(6.dp).background(priorityColor(ticket.priority), RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(ticket.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (columnName != null) Text(columnName, color = TextMuted, fontSize = 11.sp)
                    StatusBadge(ticket.status)
                    if (ticket.dueDate != null) DueDateChip(ticket.dueDate)
                }
            }
            ticket.assignee?.let { UserAvatar(it.username, size = 24) }
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.MoreVert, null, tint = TextMuted, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(BgElevated)) {
                    DropdownMenuItem(text = { Text("Modifier", color = TextPrimary) }, onClick = { showMenu = false; onEdit() }, leadingIcon = { Icon(Icons.Default.Edit, null, tint = TextSecondary) })
                    DropdownMenuItem(text = { Text("Supprimer", color = PriorityCritical) }, onClick = { showMenu = false; onDelete() }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = PriorityCritical) })
                }
            }
        }
    }
}
