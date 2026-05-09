package com.example.taskproject.data.db

import com.example.taskproject.data.model.PersonalTask
import com.example.taskproject.data.model.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

object PersonalTaskDao {

    suspend fun getTasks(userId: String): List<PersonalTask> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT pt.id, pt.title, pt.isCompleted, pt.dueDate, pt.priority, pt.order,
                       pt.userId, pt.linkedTicketId, pt.createdAt, pt.updatedAt,
                       t.title as linkedTicketTitle, t.projectId as linkedTicketProjectId
                FROM personal_tasks pt
                LEFT JOIN tickets t ON t.id = pt.linkedTicketId
                WHERE pt.userId=?
                ORDER BY pt.order ASC, pt.createdAt DESC
            """)
            ps.setString(1, userId)
            val rs = ps.executeQuery()
            val list = mutableListOf<PersonalTask>()
            while (rs.next()) {
                list.add(PersonalTask(
                    id = rs.getString("id"), title = rs.getString("title"),
                    isCompleted = rs.getBoolean("isCompleted"),
                    dueDate = rs.getTimestamp("dueDate")?.time,
                    priority = try { Priority.valueOf(rs.getString("priority")) } catch (e: Exception) { Priority.MEDIUM },
                    order = rs.getInt("order"), userId = rs.getString("userId"),
                    linkedTicketId = rs.getString("linkedTicketId"),
                    linkedTicketTitle = rs.getString("linkedTicketTitle"),
                    linkedTicketProjectId = rs.getString("linkedTicketProjectId"),
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
                    updatedAt = rs.getTimestamp("updatedAt")?.time ?: 0L
                ))
            }
            list
        }
    }

    suspend fun createTask(
        userId: String, title: String, priority: Priority, dueDate: Long?
    ): PersonalTask = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val orderRs = conn.prepareStatement(
                "SELECT COALESCE(MAX(`order`), -1) + 1 FROM personal_tasks WHERE userId=?"
            ).also { it.setString(1, userId) }.executeQuery()
            val order = if (orderRs.next()) orderRs.getInt(1) else 0

            conn.prepareStatement("""
                INSERT INTO personal_tasks (id, title, isCompleted, dueDate, priority, `order`, userId, createdAt, updatedAt)
                VALUES (?,?,0,?,?,?,?,?,?)
            """).use { ps ->
                ps.setString(1, id); ps.setString(2, title)
                if (dueDate != null) ps.setTimestamp(3, java.sql.Timestamp(dueDate)) else ps.setNull(3, java.sql.Types.TIMESTAMP)
                ps.setString(4, priority.name); ps.setInt(5, order); ps.setString(6, userId)
                ps.setTimestamp(7, java.sql.Timestamp(now)); ps.setTimestamp(8, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            PersonalTask(id = id, title = title, priority = priority, dueDate = dueDate, order = order, userId = userId, createdAt = now, updatedAt = now)
        }
    }

    suspend fun updateTask(
        taskId: String, title: String? = null, isCompleted: Boolean? = null,
        dueDate: Long? = null, clearDueDate: Boolean = false, priority: Priority? = null
    ): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val fields = mutableListOf<String>()
            if (title != null) fields.add("title=?")
            if (isCompleted != null) fields.add("isCompleted=?")
            if (dueDate != null || clearDueDate) fields.add("dueDate=?")
            if (priority != null) fields.add("priority=?")
            fields.add("updatedAt=?")
            conn.prepareStatement("UPDATE personal_tasks SET ${fields.joinToString(",")} WHERE id=?").use { ps ->
                var idx = 1
                if (title != null) ps.setString(idx++, title)
                if (isCompleted != null) ps.setBoolean(idx++, isCompleted)
                if (dueDate != null) ps.setTimestamp(idx++, java.sql.Timestamp(dueDate))
                else if (clearDueDate) ps.setNull(idx++, java.sql.Types.TIMESTAMP)
                if (priority != null) ps.setString(idx++, priority.name)
                ps.setTimestamp(idx++, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(idx, taskId)
                ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteTask(taskId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM personal_tasks WHERE id=?").use { ps ->
                ps.setString(1, taskId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun linkTicket(taskId: String, ticketId: String?): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE personal_tasks SET linkedTicketId=?, updatedAt=? WHERE id=?").use { ps ->
                ps.setString(1, ticketId); ps.setTimestamp(2, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(3, taskId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun reorder(userId: String, orderedIds: List<String>): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.autoCommit = false
            try {
                orderedIds.forEachIndexed { idx, taskId ->
                    conn.prepareStatement("UPDATE personal_tasks SET `order`=? WHERE id=? AND userId=?").use { ps ->
                        ps.setInt(1, idx); ps.setString(2, taskId); ps.setString(3, userId)
                        ps.executeUpdate()
                    }
                }
                conn.commit(); true
            } catch (e: Exception) {
                conn.rollback(); false
            } finally {
                conn.autoCommit = true
            }
        }
    }
}
