package com.example.taskproject.data.db

import com.example.taskproject.data.model.Reminder
import com.example.taskproject.data.model.ReminderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

object ReminderDao {

    suspend fun getReminders(ticketId: String): List<Reminder> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement(
                "SELECT id, ticketId, userId, reminderDate, type, sent, createdAt FROM reminders WHERE ticketId=? ORDER BY reminderDate ASC"
            )
            ps.setString(1, ticketId)
            val rs = ps.executeQuery()
            val list = mutableListOf<Reminder>()
            while (rs.next()) {
                list.add(Reminder(
                    id = rs.getString("id"), ticketId = rs.getString("ticketId"),
                    userId = rs.getString("userId"),
                    reminderDate = rs.getTimestamp("reminderDate")?.time ?: 0L,
                    type = try { ReminderType.valueOf(rs.getString("type")) } catch (e: Exception) { ReminderType.PUSH },
                    sent = rs.getBoolean("sent"),
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L
                ))
            }
            list
        }
    }

    suspend fun getPendingRemindersByUser(userId: String): List<Reminder> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement(
                "SELECT id, ticketId, userId, reminderDate, type, sent, createdAt FROM reminders WHERE userId = ? AND sent = 0 AND reminderDate > NOW() ORDER BY reminderDate ASC"
            )
            ps.setString(1, userId)
            val rs = ps.executeQuery()
            val list = mutableListOf<Reminder>()
            while (rs.next()) {
                list.add(Reminder(
                    id = rs.getString("id"), ticketId = rs.getString("ticketId"),
                    userId = rs.getString("userId"),
                    reminderDate = rs.getTimestamp("reminderDate")?.time ?: 0L,
                    type = try { ReminderType.valueOf(rs.getString("type")) } catch (e: Exception) { ReminderType.PUSH },
                    sent = false,
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L
                ))
            }
            list
        }
    }

    suspend fun getPendingReminders(): List<Reminder> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement(
                "SELECT id, ticketId, userId, reminderDate, type, sent, createdAt FROM reminders WHERE sent=0 AND reminderDate <= ? ORDER BY reminderDate ASC"
            )
            ps.setTimestamp(1, java.sql.Timestamp(System.currentTimeMillis()))
            val rs = ps.executeQuery()
            val list = mutableListOf<Reminder>()
            while (rs.next()) {
                list.add(Reminder(
                    id = rs.getString("id"), ticketId = rs.getString("ticketId"),
                    userId = rs.getString("userId"),
                    reminderDate = rs.getTimestamp("reminderDate")?.time ?: 0L,
                    type = try { ReminderType.valueOf(rs.getString("type")) } catch (e: Exception) { ReminderType.PUSH },
                    sent = false,
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L
                ))
            }
            list
        }
    }

    suspend fun createReminder(
        ticketId: String, userId: String, reminderDate: Long, type: ReminderType
    ): Reminder = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            conn.prepareStatement(
                "INSERT INTO reminders (id, ticketId, userId, reminderDate, type, sent, createdAt) VALUES (?,?,?,?,?,0,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, ticketId); ps.setString(3, userId)
                ps.setTimestamp(4, java.sql.Timestamp(reminderDate)); ps.setString(5, type.name)
                ps.setTimestamp(6, java.sql.Timestamp(now)); ps.executeUpdate()
            }
            Reminder(id = id, ticketId = ticketId, userId = userId, reminderDate = reminderDate, type = type, createdAt = now)
        }
    }

    suspend fun markSent(reminderId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE reminders SET sent=1 WHERE id=?").use { ps ->
                ps.setString(1, reminderId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteReminder(reminderId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM reminders WHERE id=?").use { ps ->
                ps.setString(1, reminderId); ps.executeUpdate() > 0
            }
        }
    }
}
