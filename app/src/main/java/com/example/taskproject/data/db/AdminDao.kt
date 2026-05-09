package com.example.taskproject.data.db

import com.example.taskproject.data.model.AdminUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AdminDao {

    suspend fun getAllUsers(): List<AdminUser> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT u.id, u.email, u.username, u.avatar, u.bio, u.createdAt, u.isAdmin,
                       (SELECT COUNT(*) FROM projects WHERE ownerId = u.id) as ownedProjects,
                       (SELECT COUNT(*) FROM tickets WHERE creatorId = u.id) as createdTickets,
                       (SELECT COUNT(*) FROM comments WHERE authorId = u.id) as comments
                FROM users u
                ORDER BY u.createdAt DESC
            """)
            val rs = ps.executeQuery()
            val list = mutableListOf<AdminUser>()
            while (rs.next()) {
                list.add(AdminUser(
                    id = rs.getString("id"), email = rs.getString("email"),
                    username = rs.getString("username"), avatar = rs.getString("avatar"),
                    bio = rs.getString("bio"),
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
                    isAdmin = rs.getBoolean("isAdmin"),
                    ownedProjectsCount = rs.getInt("ownedProjects"),
                    createdTicketsCount = rs.getInt("createdTickets"),
                    commentsCount = rs.getInt("comments")
                ))
            }
            list
        }
    }

    suspend fun updateUser(userId: String, username: String?, email: String?): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val fields = mutableListOf<String>()
            if (username != null) fields.add("username=?")
            if (email != null) fields.add("email=?")
            if (fields.isEmpty()) return@use false
            fields.add("updatedAt=?")
            conn.prepareStatement("UPDATE users SET ${fields.joinToString(",")} WHERE id=?").use { ps ->
                var idx = 1
                if (username != null) ps.setString(idx++, username)
                if (email != null) ps.setString(idx++, email)
                ps.setTimestamp(idx++, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(idx, userId)
                ps.executeUpdate() > 0
            }
        }
    }

    suspend fun toggleAdmin(userId: String, isAdmin: Boolean): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE users SET isAdmin=? WHERE id=?").use { ps ->
                ps.setBoolean(1, isAdmin); ps.setString(2, userId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteUser(userId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM users WHERE id=?").use { ps ->
                ps.setString(1, userId); ps.executeUpdate() > 0
            }
        }
    }
}
