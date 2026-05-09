package com.example.taskproject.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.NotificationDao
import com.example.taskproject.data.model.Notification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotificationViewModel : ViewModel() {

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    val notifications: StateFlow<List<Notification>> = _notifications.asStateFlow()

    val unreadCount: Int get() = _notifications.value.count { !it.isRead }

    fun load(userId: String) {
        viewModelScope.launch {
            try {
                _notifications.value = NotificationDao.getNotifications(userId)
            } catch (e: Exception) { }
        }
    }

    fun markRead(notificationId: String) {
        viewModelScope.launch {
            try {
                NotificationDao.markRead(notificationId)
                _notifications.value = _notifications.value.map {
                    if (it.id == notificationId) it.copy(isRead = true) else it
                }
            } catch (e: Exception) { }
        }
    }

    fun markAllRead(userId: String) {
        viewModelScope.launch {
            try {
                NotificationDao.markAllRead(userId)
                _notifications.value = _notifications.value.map { it.copy(isRead = true) }
            } catch (e: Exception) { }
        }
    }

    fun delete(notificationId: String) {
        viewModelScope.launch {
            try {
                NotificationDao.deleteNotification(notificationId)
                _notifications.value = _notifications.value.filter { it.id != notificationId }
            } catch (e: Exception) { }
        }
    }
}
