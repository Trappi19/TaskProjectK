package com.example.taskproject.data.db

import com.example.taskproject.data.model.Comment
import com.example.taskproject.data.model.UserLight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.util.UUID

object CommentDao {

    suspend fun getComments(ticketId: String): List<Comment> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn -> getCommentsSync(ticketId, conn) }
    }

    fun getCommentsSync(ticketId: String, conn: Connection): List<Comment> {
        val ps = conn.prepareStatement("""
            SELECT c.id, c.content, c.ticketId, c.authorId, c.createdAt, c.updatedAt,
                   u.username, u.avatar
            FROM comments c
            JOIN users u ON u.id = c.authorId
            WHERE c.ticketId=?
            ORDER BY c.createdAt ASC
        """)
        ps.setString(1, ticketId)
        val rs = ps.executeQuery()
        val list = mutableListOf<Comment>()
        while (rs.next()) {
            list.add(Comment(
                id = rs.getString("id"), content = rs.getString("content"),
                ticketId = rs.getString("ticketId"), authorId = rs.getString("authorId"),
                createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
                updatedAt = rs.getTimestamp("updatedAt")?.time ?: 0L,
                author = UserLight(rs.getString("authorId"), rs.getString("username"), rs.getString("avatar"))
            ))
        }
        return list
    }

    suspend fun createComment(ticketId: String, authorId: String, content: String): Comment = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            conn.prepareStatement(
                "INSERT INTO comments (id, content, ticketId, authorId, createdAt, updatedAt) VALUES (?,?,?,?,?,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, content); ps.setString(3, ticketId)
                ps.setString(4, authorId)
                ps.setTimestamp(5, java.sql.Timestamp(now)); ps.setTimestamp(6, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            // Log activité
            ActivityDao.logSync(conn, ticketId, authorId, com.example.taskproject.data.model.ActivityAction.COMMENTED, null, content.take(100))

            // Récupérer username de l'auteur
            val userRs = conn.prepareStatement("SELECT username, avatar FROM users WHERE id=?")
                .also { it.setString(1, authorId) }.executeQuery()
            val author = if (userRs.next()) UserLight(authorId, userRs.getString("username"), userRs.getString("avatar")) else UserLight(authorId, "")

            Comment(id = id, content = content, ticketId = ticketId, authorId = authorId, createdAt = now, updatedAt = now, author = author)
        }
    }

    suspend fun updateComment(commentId: String, content: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE comments SET content=?, updatedAt=? WHERE id=?").use { ps ->
                ps.setString(1, content); ps.setTimestamp(2, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(3, commentId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteComment(commentId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM comments WHERE id=?").use { ps ->
                ps.setString(1, commentId); ps.executeUpdate() > 0
            }
        }
    }
}
