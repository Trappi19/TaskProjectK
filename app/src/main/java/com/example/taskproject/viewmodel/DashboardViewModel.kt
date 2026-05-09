package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.ActivityDao
import com.example.taskproject.data.db.DashboardDao
import com.example.taskproject.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DashboardUiState(
    val stats: DashboardStats? = null,
    val activity: List<ActivityItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class DashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun loadDashboard(userId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val stats = DashboardDao.getStats(userId)
                val rawActivity = ActivityDao.getDashboardActivity(userId)
                val activity = rawActivity.mapNotNull { map ->
                    val action = map["action"] as? String ?: return@mapNotNull null
                    val type = when (action) {
                        "COMMENTED" -> "comment_added"
                        else -> "ticket_created"
                    }
                    ActivityItem(
                        id = map["id"] as? String ?: return@mapNotNull null,
                        type = type,
                        date = (map["createdAt"] as? Long) ?: 0L,
                        user = UserLight(
                            id = map["userId"] as? String ?: "",
                            username = map["username"] as? String ?: "",
                            avatar = map["avatar"] as? String
                        ),
                        projectId = map["projectId"] as? String ?: "",
                        projectName = map["projectName"] as? String ?: "",
                        ticketId = map["ticketId"] as? String ?: "",
                        ticketTitle = map["ticketTitle"] as? String ?: "",
                        excerpt = map["newValue"] as? String
                    )
                }
                _uiState.value = _uiState.value.copy(stats = stats, activity = activity, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }
}
