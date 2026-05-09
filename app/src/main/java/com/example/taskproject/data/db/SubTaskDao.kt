package com.example.taskproject.data.db

import com.example.taskproject.data.model.SubTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.util.UUID

object SubTaskDao {

    suspend fun getSubTasks(ticketId: String): List<SubTask> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn -> getSubTasksSync(ticketId, conn) }
    }

    fun getSubTasksSync(ticketId: String, conn: Connection): List<SubTask> {
        val ps = conn.prepareStatement(
            "SELECT id, title, isCompleted, `order`, ticketId, createdAt, updatedAt FROM sub_tasks WHERE ticketId=? ORDER BY `order` ASC"
        )
        ps.setString(1, ticketId)
        val rs = ps.executeQuery()
        val list = mutableListOf<SubTask>()
        while (rs.next()) {
            list.add(SubTask(
                id = rs.getString("id"), title = rs.getString("title"),
                isCompleted = rs.getBoolean("isCompleted"), order = rs.getInt("order"),
                ticketId = rs.getString("ticketId"),
                createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
                updatedAt = rs.getTimestamp("updatedAt")?.time ?: 0L
            ))
        }
        return list
    }

    suspend fun createSubTask(ticketId: String, title: String): SubTask = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val orderRs = conn.prepareStatement(
                "SELECT COALESCE(MAX(`order`), -1) + 1 FROM sub_tasks WHERE ticketId=?"
            ).also { it.setString(1, ticketId) }.executeQuery()
            val order = if (orderRs.next()) orderRs.getInt(1) else 0

            conn.prepareStatement(
                "INSERT INTO sub_tasks (id, title, isCompleted, `order`, ticketId, createdAt, updatedAt) VALUES (?,?,0,?,?,?,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, title); ps.setInt(3, order)
                ps.setString(4, ticketId)
                ps.setTimestamp(5, java.sql.Timestamp(now)); ps.setTimestamp(6, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            SubTask(id = id, title = title, isCompleted = false, order = order, ticketId = ticketId, createdAt = now, updatedAt = now)
        }
    }

    suspend fun updateSubTask(subTaskId: String, title: String? = null, isCompleted: Boolean? = null): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val fields = mutableListOf<String>()
            if (title != null) fields.add("title=?")
            if (isCompleted != null) fields.add("isCompleted=?")
            fields.add("updatedAt=?")
            conn.prepareStatement("UPDATE sub_tasks SET ${fields.joinToString(",")} WHERE id=?").use { ps ->
                var idx = 1
                if (title != null) ps.setString(idx++, title)
                if (isCompleted != null) ps.setBoolean(idx++, isCompleted)
                ps.setTimestamp(idx++, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(idx, subTaskId)
                ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteSubTask(subTaskId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM sub_tasks WHERE id=?").use { ps ->
                ps.setString(1, subTaskId); ps.executeUpdate() > 0
            }
        }
    }
}
