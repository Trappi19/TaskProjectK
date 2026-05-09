package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.PersonalTaskDao
import com.example.taskproject.data.model.PersonalTask
import com.example.taskproject.data.model.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PersonalTasksUiState(
    val tasks: List<PersonalTask> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class PersonalTaskViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PersonalTasksUiState())
    val uiState: StateFlow<PersonalTasksUiState> = _uiState.asStateFlow()

    fun loadTasks(userId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val tasks = PersonalTaskDao.getTasks(userId)
                _uiState.value = _uiState.value.copy(tasks = tasks, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun createTask(userId: String, title: String, priority: Priority, dueDate: Long?) {
        viewModelScope.launch {
            try {
                val task = PersonalTaskDao.createTask(userId, title, priority, dueDate)
                _uiState.value = _uiState.value.copy(tasks = _uiState.value.tasks + task)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun toggleTask(taskId: String, userId: String) {
        val task = _uiState.value.tasks.find { it.id == taskId } ?: return
        viewModelScope.launch {
            try {
                val newVal = !task.isCompleted
                PersonalTaskDao.updateTask(taskId, isCompleted = newVal)
                _uiState.value = _uiState.value.copy(
                    tasks = _uiState.value.tasks.map { if (it.id == taskId) it.copy(isCompleted = newVal) else it }
                )
            } catch (e: Exception) { }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            try {
                PersonalTaskDao.deleteTask(taskId)
                _uiState.value = _uiState.value.copy(tasks = _uiState.value.tasks.filter { it.id != taskId })
            } catch (e: Exception) { }
        }
    }

    fun linkTicket(taskId: String, ticketId: String?) {
        viewModelScope.launch {
            try {
                PersonalTaskDao.linkTicket(taskId, ticketId)
                _uiState.value = _uiState.value.copy(
                    tasks = _uiState.value.tasks.map {
                        if (it.id == taskId) it.copy(linkedTicketId = ticketId, linkedTicketTitle = if (ticketId == null) null else it.linkedTicketTitle) else it
                    }
                )
            } catch (e: Exception) { }
        }
    }

    fun reorder(userId: String, orderedIds: List<String>) {
        viewModelScope.launch {
            try {
                PersonalTaskDao.reorder(userId, orderedIds)
            } catch (e: Exception) { }
        }
    }
}
