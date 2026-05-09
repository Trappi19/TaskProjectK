package com.example.taskproject.data.db

import com.example.taskproject.data.model.Column
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

object ColumnDao {

    suspend fun getColumns(projectId: String): List<Column> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement(
                "SELECT id, name, color, `order`, projectId, createdAt, updatedAt FROM columns WHERE projectId=? ORDER BY `order` ASC"
            )
            ps.setString(1, projectId)
            val rs = ps.executeQuery()
            val cols = mutableListOf<Column>()
            while (rs.next()) {
                cols.add(Column(
                    id = rs.getString("id"), name = rs.getString("name"),
                    color = rs.getString("color") ?: "#64748b",
                    order = rs.getInt("order"), projectId = rs.getString("projectId"),
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
                    updatedAt = rs.getTimestamp("updatedAt")?.time ?: 0L
                ))
            }
            cols
        }
    }

    suspend fun createColumn(projectId: String, name: String, color: String = "#64748b"): Column = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            // Calcul ordre
            val orderRs = conn.prepareStatement(
                "SELECT COALESCE(MAX(`order`), -1) + 1 FROM columns WHERE projectId=?"
            ).also { it.setString(1, projectId) }.executeQuery()
            val order = if (orderRs.next()) orderRs.getInt(1) else 0

            conn.prepareStatement(
                "INSERT INTO columns (id, name, color, `order`, projectId, createdAt, updatedAt) VALUES (?,?,?,?,?,?,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, name); ps.setString(3, color)
                ps.setInt(4, order); ps.setString(5, projectId)
                ps.setTimestamp(6, java.sql.Timestamp(now)); ps.setTimestamp(7, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            Column(id = id, name = name, color = color, order = order, projectId = projectId, createdAt = now, updatedAt = now)
        }
    }

    suspend fun updateColumn(columnId: String, name: String? = null, color: String? = null): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val fields = mutableListOf<String>()
            if (name != null) fields.add("name=?")
            if (color != null) fields.add("color=?")
            fields.add("updatedAt=?")
            val sql = "UPDATE columns SET ${fields.joinToString(",")} WHERE id=?"
            conn.prepareStatement(sql).use { ps ->
                var idx = 1
                if (name != null) ps.setString(idx++, name)
                if (color != null) ps.setString(idx++, color)
                ps.setTimestamp(idx++, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(idx, columnId)
                ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteColumn(columnId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            // Les tickets auront columnId = NULL (ON DELETE SET NULL)
            conn.prepareStatement("DELETE FROM columns WHERE id=?").use { ps ->
                ps.setString(1, columnId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun reorderColumns(projectId: String, orderedIds: List<String>): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.autoCommit = false
            try {
                orderedIds.forEachIndexed { idx, colId ->
                    conn.prepareStatement("UPDATE columns SET `order`=? WHERE id=? AND projectId=?").use { ps ->
                        ps.setInt(1, idx); ps.setString(2, colId); ps.setString(3, projectId)
                        ps.executeUpdate()
                    }
                }
                conn.commit()
                true
            } catch (e: Exception) {
                conn.rollback(); false
            } finally {
                conn.autoCommit = true
            }
        }
    }
}
