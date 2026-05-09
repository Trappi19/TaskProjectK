package com.example.taskproject.data.db

import com.example.taskproject.data.model.Notification
import com.example.taskproject.data.model.NotificationType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

object NotificationDao {

    suspend fun getNotifications(userId: String): List<Notification> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT n.id, n.userId, n.type, n.message, n.isRead, n.ticketId, n.createdAt,
                       t.title as ticketTitle, t.projectId as ticketProjectId
                FROM notifications n
                LEFT JOIN tickets t ON t.id = n.ticketId
                WHERE n.userId=?
                ORDER BY n.createdAt DESC
                LIMIT 100
            """)
            ps.setString(1, userId)
            val rs = ps.executeQuery()
            val list = mutableListOf<Notification>()
            while (rs.next()) {
                list.add(Notification(
                    id = rs.getString("id"), userId = rs.getString("userId"),
                    type = try { NotificationType.valueOf(rs.getString("type")) } catch (e: Exception) { NotificationType.TICKET_ASSIGNED },
                    message = rs.getString("message"),
                    isRead = rs.getBoolean("isRead"),
                    ticketId = rs.getString("ticketId"),
                    ticketTitle = rs.getString("ticketTitle"),
                    ticketProjectId = rs.getString("ticketProjectId"),
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L
                ))
            }
            list
        }
    }

    suspend fun markRead(notificationId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE notifications SET isRead=1 WHERE id=?").use { ps ->
                ps.setString(1, notificationId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun markAllRead(userId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE notifications SET isRead=1 WHERE userId=?").use { ps ->
                ps.setString(1, userId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteNotification(notificationId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM notifications WHERE id=?").use { ps ->
                ps.setString(1, notificationId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun createNotification(
        userId: String, type: NotificationType, message: String, ticketId: String? = null
    ): Notification = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            conn.prepareStatement(
                "INSERT INTO notifications (id, userId, type, message, isRead, ticketId, createdAt) VALUES (?,?,?,?,0,?,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, userId); ps.setString(3, type.name)
                ps.setString(4, message); ps.setString(5, ticketId)
                ps.setTimestamp(6, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            Notification(id = id, userId = userId, type = type, message = message, ticketId = ticketId, createdAt = now)
        }
    }
}
