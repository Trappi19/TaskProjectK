package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.*
import com.example.taskproject.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Filtres appliqués sur la vue Kanban (tous optionnels, combinables)
data class KanbanFilters(
    val assigneeIds: List<String> = emptyList(),
    val priorities: List<Priority> = emptyList(),
    val statuses: List<TicketStatus> = emptyList(),
    val labelIds: List<String> = emptyList(),
    val dueBefore: Long? = null,
    val dueAfter: Long? = null
) {
    // Nombre de filtres actifs — utilisé pour afficher le badge sur le bouton Filtres
    val activeCount: Int get() = assigneeIds.size + priorities.size + statuses.size + labelIds.size +
            (if (dueBefore != null) 1 else 0) + (if (dueAfter != null) 1 else 0)
}

// État UI complet du Kanban (colonnes + tickets + filtres + loading/error)
data class KanbanUiState(
    val tickets: List<Ticket> = emptyList(),
    val columns: List<Column> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val filters: KanbanFilters = KanbanFilters()
)

/**
 * ViewModel du Kanban — instancié avec une clé unique par projet (voir AppNavigation).
 * Gère : tickets, colonnes, sous-tâches, commentaires, rappels, activité, filtres.
 */
class KanbanViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(KanbanUiState())
    val uiState: StateFlow<KanbanUiState> = _uiState.asStateFlow()

    // Ticket ouvert dans le BottomSheet de détail
    private val _selectedTicket = MutableStateFlow<Ticket?>(null)
    val selectedTicket: StateFlow<Ticket?> = _selectedTicket.asStateFlow()

    fun loadData(projectId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val columns = ColumnDao.getColumns(projectId)
                val tickets = TicketDao.getTickets(projectId)
                _uiState.value = _uiState.value.copy(columns = columns, tickets = tickets, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun loadTicketDetail(ticketId: String) {
        viewModelScope.launch {
            try {
                _selectedTicket.value = TicketDao.getTicket(ticketId)
            } catch (e: Exception) { }
        }
    }

    fun clearSelectedTicket() { _selectedTicket.value = null }

    fun createTicket(
        projectId: String, columnId: String?, title: String, description: String?,
        status: TicketStatus, priority: Priority, color: String?, dueDate: Long?,
        recurrence: Recurrence, assigneeId: String?, creatorId: String,
        labelIds: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            try {
                val ticket = TicketDao.createTicket(
                    projectId, columnId, title, description, status, priority,
                    color, dueDate, recurrence, assigneeId, creatorId, labelIds
                )
                _uiState.value = _uiState.value.copy(tickets = _uiState.value.tickets + ticket)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun updateTicket(
        ticketId: String, title: String? = null, description: String? = null,
        status: TicketStatus? = null, priority: Priority? = null, color: String? = null,
        dueDate: Long? = null, clearDueDate: Boolean = false,
        recurrence: Recurrence? = null, assigneeId: String? = null, clearAssignee: Boolean = false,
        columnId: String? = null, labelIds: List<String>? = null,
        projectId: String, updatedBy: String = ""
    ) {
        viewModelScope.launch {
            try {
                TicketDao.updateTicket(ticketId, title, description, status, priority, color,
                    dueDate, clearDueDate, recurrence, assigneeId, clearAssignee, columnId, labelIds, updatedBy)
                // Refresh
                val tickets = TicketDao.getTickets(projectId)
                _uiState.value = _uiState.value.copy(tickets = tickets)
                // Refresh detail si ouvert
                if (_selectedTicket.value?.id == ticketId) loadTicketDetail(ticketId)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun moveTicket(ticketId: String, newColumnId: String, projectId: String) {
        viewModelScope.launch {
            try {
                TicketDao.updateTicket(ticketId, columnId = newColumnId)
                // Optimistic update : on met à jour l'UI immédiatement sans attendre le rechargement
                _uiState.value = _uiState.value.copy(
                    tickets = _uiState.value.tickets.map { if (it.id == ticketId) it.copy(columnId = newColumnId) else it }
                )
            } catch (e: Exception) { }
        }
    }

    fun deleteTicket(ticketId: String) {
        viewModelScope.launch {
            try {
                TicketDao.deleteTicket(ticketId)
                _uiState.value = _uiState.value.copy(
                    tickets = _uiState.value.tickets.filter { it.id != ticketId }
                )
            } catch (e: Exception) { }
        }
    }

    // ── Colonnes ──────────────────────────────────────────────────────────────

    fun createColumn(projectId: String, name: String) {
        viewModelScope.launch {
            try {
                val col = ColumnDao.createColumn(projectId, name)
                _uiState.value = _uiState.value.copy(columns = _uiState.value.columns + col)
            } catch (e: Exception) { }
        }
    }

    fun updateColumn(columnId: String, name: String? = null, color: String? = null, projectId: String) {
        viewModelScope.launch {
            try {
                ColumnDao.updateColumn(columnId, name, color)
                val cols = ColumnDao.getColumns(projectId)
                _uiState.value = _uiState.value.copy(columns = cols)
            } catch (e: Exception) { }
        }
    }

    fun deleteColumn(columnId: String, projectId: String) {
        viewModelScope.launch {
            try {
                ColumnDao.deleteColumn(columnId)
                _uiState.value = _uiState.value.copy(columns = _uiState.value.columns.filter { it.id != columnId })
            } catch (e: Exception) { }
        }
    }

    fun reorderColumns(projectId: String, orderedIds: List<String>) {
        viewModelScope.launch {
            try {
                ColumnDao.reorderColumns(projectId, orderedIds)
                val cols = ColumnDao.getColumns(projectId)
                _uiState.value = _uiState.value.copy(columns = cols)
            } catch (e: Exception) { }
        }
    }

    // ── Filtres ───────────────────────────────────────────────────────────────

    fun setFilters(filters: KanbanFilters) {
        _uiState.value = _uiState.value.copy(filters = filters)
    }

    fun resetFilters() {
        _uiState.value = _uiState.value.copy(filters = KanbanFilters())
    }

    // Filtre la liste de tickets en mémoire selon les critères actifs — pas de nouveau call DB
    fun getFilteredTickets(): List<Ticket> {
        val f = _uiState.value.filters
        return _uiState.value.tickets.filter { t ->
            (f.assigneeIds.isEmpty() || (t.assigneeId != null && t.assigneeId in f.assigneeIds)) &&
            (f.priorities.isEmpty() || t.priority in f.priorities) &&
            (f.statuses.isEmpty() || t.status in f.statuses) &&
            (f.labelIds.isEmpty() || t.labels.any { it.id in f.labelIds }) &&
            (f.dueAfter == null || (t.dueDate != null && t.dueDate >= f.dueAfter)) &&
            (f.dueBefore == null || (t.dueDate != null && t.dueDate <= f.dueBefore))
        }
    }

    // ── SubTasks ──────────────────────────────────────────────────────────────

    fun createSubTask(ticketId: String, title: String) {
        viewModelScope.launch {
            try {
                val sub = SubTaskDao.createSubTask(ticketId, title)
                val ticket = _selectedTicket.value
                if (ticket?.id == ticketId) {
                    _selectedTicket.value = ticket.copy(subTasks = ticket.subTasks + sub)
                }
            } catch (e: Exception) { }
        }
    }

    fun toggleSubTask(subTaskId: String, ticketId: String, isCompleted: Boolean) {
        viewModelScope.launch {
            try {
                SubTaskDao.updateSubTask(subTaskId, isCompleted = isCompleted)
                val ticket = _selectedTicket.value
                if (ticket?.id == ticketId) {
                    _selectedTicket.value = ticket.copy(
                        subTasks = ticket.subTasks.map { if (it.id == subTaskId) it.copy(isCompleted = isCompleted) else it }
                    )
                }
            } catch (e: Exception) { }
        }
    }

    fun deleteSubTask(subTaskId: String, ticketId: String) {
        viewModelScope.launch {
            try {
                SubTaskDao.deleteSubTask(subTaskId)
                val ticket = _selectedTicket.value
                if (ticket?.id == ticketId) {
                    _selectedTicket.value = ticket.copy(subTasks = ticket.subTasks.filter { it.id != subTaskId })
                }
            } catch (e: Exception) { }
        }
    }

    // ── Comments ──────────────────────────────────────────────────────────────

    fun createComment(ticketId: String, authorId: String, content: String) {
        viewModelScope.launch {
            try {
                val comment = CommentDao.createComment(ticketId, authorId, content)
                val ticket = _selectedTicket.value
                if (ticket?.id == ticketId) {
                    _selectedTicket.value = ticket.copy(comments = ticket.comments + comment)
                }
            } catch (e: Exception) { }
        }
    }

    fun deleteComment(commentId: String, ticketId: String) {
        viewModelScope.launch {
            try {
                CommentDao.deleteComment(commentId)
                val ticket = _selectedTicket.value
                if (ticket?.id == ticketId) {
                    _selectedTicket.value = ticket.copy(comments = ticket.comments.filter { it.id != commentId })
                }
            } catch (e: Exception) { }
        }
    }

    // ── Activity ──────────────────────────────────────────────────────────────

    private val _activity = MutableStateFlow<List<ActivityLog>>(emptyList())
    val activity: StateFlow<List<ActivityLog>> = _activity.asStateFlow()

    fun loadActivity(ticketId: String) {
        viewModelScope.launch {
            try {
                _activity.value = ActivityDao.getActivity(ticketId)
            } catch (e: Exception) { }
        }
    }

    // ── Reminders ─────────────────────────────────────────────────────────────

    private val _reminders = MutableStateFlow<List<Reminder>>(emptyList())
    val reminders: StateFlow<List<Reminder>> = _reminders.asStateFlow()

    fun loadReminders(ticketId: String) {
        viewModelScope.launch {
            try {
                _reminders.value = ReminderDao.getReminders(ticketId)
            } catch (e: Exception) { }
        }
    }

    fun createReminder(ticketId: String, userId: String, reminderDate: Long, type: ReminderType) {
        viewModelScope.launch {
            try {
                val reminder = ReminderDao.createReminder(ticketId, userId, reminderDate, type)
                _reminders.value = _reminders.value + reminder
            } catch (e: Exception) { }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            try {
                ReminderDao.deleteReminder(reminderId)
                _reminders.value = _reminders.value.filter { it.id != reminderId }
            } catch (e: Exception) { }
        }
    }

    fun clearError() { _uiState.value = _uiState.value.copy(error = null) }
}
