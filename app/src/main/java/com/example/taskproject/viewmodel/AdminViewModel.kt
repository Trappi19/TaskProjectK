package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.AdminDao
import com.example.taskproject.data.model.AdminUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AdminUiState(
    val users: List<AdminUser> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

class AdminViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val users = AdminDao.getAllUsers()
                _uiState.value = _uiState.value.copy(users = users, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun updateUser(userId: String, username: String?, email: String?) {
        viewModelScope.launch {
            try {
                AdminDao.updateUser(userId, username, email)
                loadUsers()
                _uiState.value = _uiState.value.copy(successMessage = "Utilisateur modifié")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun toggleAdmin(userId: String, isAdmin: Boolean) {
        viewModelScope.launch {
            try {
                AdminDao.toggleAdmin(userId, isAdmin)
                _uiState.value = _uiState.value.copy(
                    users = _uiState.value.users.map { if (it.id == userId) it.copy(isAdmin = isAdmin) else it },
                    successMessage = if (isAdmin) "Droits admin accordés" else "Droits admin retirés"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            try {
                AdminDao.deleteUser(userId)
                _uiState.value = _uiState.value.copy(
                    users = _uiState.value.users.filter { it.id != userId },
                    successMessage = "Utilisateur supprimé"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
