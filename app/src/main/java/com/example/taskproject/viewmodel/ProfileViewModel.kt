package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.AuthDao
import com.example.taskproject.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val error: String? = null
)

class ProfileViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun updateProfile(
        userId: String, username: String, bio: String?, avatar: String?,
        onSuccess: (User) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                AuthDao.updateProfile(userId, username, bio, avatar)
                val user = AuthDao.getUserById(userId)
                if (user != null) {
                    onSuccess(user)
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Profil mis à jour")
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = "Erreur lors de la mise à jour")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun updatePassword(userId: String, currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val success = AuthDao.updatePassword(userId, currentPassword, newPassword)
                if (success) {
                    _uiState.value = _uiState.value.copy(isLoading = false, successMessage = "Mot de passe mis à jour")
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = "Mot de passe actuel incorrect")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
