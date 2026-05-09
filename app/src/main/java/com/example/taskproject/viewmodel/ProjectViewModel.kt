package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.ProjectDao
import com.example.taskproject.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProjectsUiState(
    val projects: List<Project> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class ProjectViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectsUiState())
    val uiState: StateFlow<ProjectsUiState> = _uiState.asStateFlow()

    private val _selectedProject = MutableStateFlow<Project?>(null)
    val selectedProject: StateFlow<Project?> = _selectedProject.asStateFlow()

    private val _members = MutableStateFlow<List<ProjectMember>>(emptyList())
    val members: StateFlow<List<ProjectMember>> = _members.asStateFlow()

    fun loadProjects(userId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val projects = ProjectDao.getProjectsForUser(userId)
                _uiState.value = _uiState.value.copy(projects = projects, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun loadProject(projectId: String) {
        viewModelScope.launch {
            try {
                val project = ProjectDao.getProject(projectId)
                _selectedProject.value = project
                project?.let { loadMembers(it.id) }
            } catch (e: Exception) { /* ignore */ }
        }
    }

    fun loadMembers(projectId: String) {
        viewModelScope.launch {
            try {
                _members.value = ProjectDao.getMembers(projectId)
            } catch (e: Exception) { }
        }
    }

    fun createProject(name: String, description: String?, color: String, ownerId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val project = ProjectDao.createProject(name, description, color, ownerId)
                _uiState.value = _uiState.value.copy(
                    projects = listOf(project) + _uiState.value.projects
                )
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun updateProject(projectId: String, name: String? = null, description: String? = null, color: String? = null, isArchived: Boolean? = null) {
        viewModelScope.launch {
            try {
                ProjectDao.updateProject(projectId, name, description, color, isArchived)
                val currentId = _selectedProject.value?.id
                if (currentId == projectId) loadProject(projectId)
                _uiState.value.projects.firstOrNull { it.id == projectId }?.let {
                    loadProjects(it.ownerId)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun deleteProject(projectId: String, userId: String) {
        viewModelScope.launch {
            try {
                ProjectDao.deleteProject(projectId)
                _uiState.value = _uiState.value.copy(
                    projects = _uiState.value.projects.filter { it.id != projectId }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = e.message)
            }
        }
    }

    fun addMember(projectId: String, email: String, role: MemberRole) {
        viewModelScope.launch {
            try {
                val member = ProjectDao.addMember(projectId, email, role)
                if (member != null) {
                    _members.value = _members.value + member
                }
            } catch (e: Exception) { }
        }
    }

    fun updateMemberRole(memberId: String, role: MemberRole, projectId: String) {
        viewModelScope.launch {
            try {
                ProjectDao.updateMemberRole(memberId, role)
                loadMembers(projectId)
            } catch (e: Exception) { }
        }
    }

    fun removeMember(memberId: String) {
        viewModelScope.launch {
            try {
                ProjectDao.removeMember(memberId)
                _members.value = _members.value.filter { it.id != memberId }
            } catch (e: Exception) { }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun getUserRole(projectId: String, userId: String): MemberRole? {
        return _members.value.find { it.userId == userId }?.role
    }
}
