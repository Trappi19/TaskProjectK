package com.example.taskproject.data.db

import com.example.taskproject.data.model.ActivityAction
import com.example.taskproject.data.model.ActivityLog
import com.example.taskproject.data.model.UserLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.util.UUID

object ActivityDao {

    suspend fun getActivity(ticketId: String): List<ActivityLog> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT al.id, al.ticketId, al.userId, al.action, al.oldValue, al.newValue, al.createdAt,
                       u.username, u.avatar
                FROM activity_logs al
                JOIN users u ON u.id = al.userId
                WHERE al.ticketId=?
                ORDER BY al.createdAt DESC
            """)
            ps.setString(1, ticketId)
            val rs = ps.executeQuery()
            val list = mutableListOf<ActivityLog>()
            while (rs.next()) {
                list.add(ActivityLog(
                    id = rs.getString("id"), ticketId = rs.getString("ticketId"),
                    userId = rs.getString("userId"),
                    action = try { ActivityAction.valueOf(rs.getString("action")) } catch (e: Exception) { ActivityAction.CREATED },
                    oldValue = rs.getString("oldValue"), newValue = rs.getString("newValue"),
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
                    user = UserLight(rs.getString("userId"), rs.getString("username"), rs.getString("avatar"))
                ))
            }
            list
        }
    }

    suspend fun getDashboardActivity(userId: String, limit: Int = 20): List<Map<String, Any?>> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT al.id, al.action, al.createdAt, al.newValue,
                       u.id as userId, u.username, u.avatar,
                       t.id as ticketId, t.title as ticketTitle, t.status,
                       p.id as projectId, p.name as projectName
                FROM activity_logs al
                JOIN users u ON u.id = al.userId
                JOIN tickets t ON t.id = al.ticketId
                JOIN projects p ON p.id = t.projectId
                JOIN project_members pm ON pm.projectId = p.id AND pm.userId = ?
                ORDER BY al.createdAt DESC
                LIMIT ?
            """)
            ps.setString(1, userId); ps.setInt(2, limit)
            val rs = ps.executeQuery()
            val list = mutableListOf<Map<String, Any?>>()
            while (rs.next()) {
                list.add(mapOf(
                    "id" to rs.getString("id"),
                    "action" to rs.getString("action"),
                    "createdAt" to (rs.getTimestamp("createdAt")?.time ?: 0L),
                    "newValue" to rs.getString("newValue"),
                    "userId" to rs.getString("userId"),
                    "username" to rs.getString("username"),
                    "avatar" to rs.getString("avatar"),
                    "ticketId" to rs.getString("ticketId"),
                    "ticketTitle" to rs.getString("ticketTitle"),
                    "projectId" to rs.getString("projectId"),
                    "projectName" to rs.getString("projectName")
                ))
            }
            list
        }
    }

    fun logSync(conn: Connection, ticketId: String, userId: String, action: ActivityAction, oldValue: String?, newValue: String?) {
        try {
            val id = UUID.randomUUID().toString()
            conn.prepareStatement(
                "INSERT INTO activity_logs (id, ticketId, userId, action, oldValue, newValue, createdAt) VALUES (?,?,?,?,?,?,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, ticketId); ps.setString(3, userId)
                ps.setString(4, action.name); ps.setString(5, oldValue); ps.setString(6, newValue)
                ps.setTimestamp(7, java.sql.Timestamp(System.currentTimeMillis()))
                ps.executeUpdate()
            }
        } catch (e: Exception) {
            // Non bloquant
        }
    }
}
