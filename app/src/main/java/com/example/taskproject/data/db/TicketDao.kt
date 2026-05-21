package com.example.taskproject.data.db

import com.example.taskproject.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.ResultSet
import java.util.UUID

/**
 * DAO pour les tickets Kanban.
 * Les requêtes SQL font des JOIN pour charger assignee/creator en une seule requête.
 * Labels, sous-tâches et commentaires sont chargés séparément (uniquement pour getTicket).
 */
object TicketDao {

    // Récupère tous les tickets d'un projet avec assignee, creator et compteurs (comments, subtasks)
    suspend fun getTickets(projectId: String): List<Ticket> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT t.id, t.title, t.description, t.status, t.priority, t.color,
                       t.dueDate, t.order, t.recurrence, t.projectId, t.columnId,
                       t.assigneeId, t.creatorId, t.createdAt, t.updatedAt,
                       a.username as assigneeUsername, a.avatar as assigneeAvatar,
                       cr.username as creatorUsername, cr.avatar as creatorAvatar,
                       (SELECT COUNT(*) FROM comments c WHERE c.ticketId = t.id) as commentCount,
                       (SELECT COUNT(*) FROM sub_tasks s WHERE s.ticketId = t.id) as subTaskCount
                FROM tickets t
                LEFT JOIN users a ON a.id = t.assigneeId
                LEFT JOIN users cr ON cr.id = t.creatorId
                WHERE t.projectId = ?
                ORDER BY t.order ASC, t.createdAt DESC
            """)
            ps.setString(1, projectId)
            val rs = ps.executeQuery()
            val tickets = mutableListOf<Ticket>()
            while (rs.next()) {
                tickets.add(mapTicket(rs, conn))
            }
            tickets
        }
    }

    // Charge un ticket en détail avec labels, sous-tâches et commentaires (pour le BottomSheet)
    suspend fun getTicket(ticketId: String): Ticket? = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT t.id, t.title, t.description, t.status, t.priority, t.color,
                       t.dueDate, t.order, t.recurrence, t.projectId, t.columnId,
                       t.assigneeId, t.creatorId, t.createdAt, t.updatedAt,
                       a.username as assigneeUsername, a.avatar as assigneeAvatar,
                       cr.username as creatorUsername, cr.avatar as creatorAvatar,
                       (SELECT COUNT(*) FROM comments c WHERE c.ticketId = t.id) as commentCount,
                       (SELECT COUNT(*) FROM sub_tasks s WHERE s.ticketId = t.id) as subTaskCount
                FROM tickets t
                LEFT JOIN users a ON a.id = t.assigneeId
                LEFT JOIN users cr ON cr.id = t.creatorId
                WHERE t.id = ?
            """)
            ps.setString(1, ticketId)
            val rs = ps.executeQuery()
            if (rs.next()) {
                val ticket = mapTicket(rs, conn)
                // Charger labels, sous-tâches, commentaires
                ticket.copy(
                    labels = getTicketLabels(ticketId, conn),
                    subTasks = SubTaskDao.getSubTasksSync(ticketId, conn),
                    comments = CommentDao.getCommentsSync(ticketId, conn)
                )
            } else null
        }
    }

    suspend fun createTicket(
        projectId: String, columnId: String?, title: String, description: String?,
        status: TicketStatus, priority: Priority, color: String?, dueDate: Long?,
        recurrence: Recurrence, assigneeId: String?, creatorId: String,
        labelIds: List<String> = emptyList()
    ): Ticket = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            // Calcul de l'ordre (dernier + 1)
            val orderPs = conn.prepareStatement("SELECT COALESCE(MAX(`order`), -1) + 1 FROM tickets WHERE projectId=?")
            orderPs.setString(1, projectId)
            val orderRs = orderPs.executeQuery()
            val order = if (orderRs.next()) orderRs.getInt(1) else 0

            conn.prepareStatement("""
                INSERT INTO tickets (id, title, description, status, priority, color, dueDate, `order`, recurrence,
                projectId, columnId, assigneeId, creatorId, createdAt, updatedAt)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """).use { ps ->
                ps.setString(1, id); ps.setString(2, title); ps.setString(3, description)
                ps.setString(4, status.name); ps.setString(5, priority.name)
                ps.setString(6, color)
                if (dueDate != null) ps.setTimestamp(7, java.sql.Timestamp(dueDate)) else ps.setNull(7, java.sql.Types.TIMESTAMP)
                ps.setInt(8, order); ps.setString(9, recurrence.name)
                ps.setString(10, projectId); ps.setString(11, columnId); ps.setString(12, assigneeId)
                ps.setString(13, creatorId)
                ps.setTimestamp(14, java.sql.Timestamp(now)); ps.setTimestamp(15, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            // Liens labels
            for (labelId in labelIds) {
                conn.prepareStatement("INSERT IGNORE INTO _TicketLabels (A, B) VALUES (?,?)").use { ps ->
                    ps.setString(1, labelId); ps.setString(2, id); ps.executeUpdate()
                }
            }
            // Log activité
            ActivityDao.logSync(conn, id, creatorId, ActivityAction.CREATED, null, title)
            getTicket(id)!!
        }
    }

    /**
     * Met à jour un ticket de façon partielle (seuls les champs non-null sont modifiés).
     * clearDueDate/clearAssignee permettent de passer NULL explicitement (sinon un null = "pas de changement").
     */
    suspend fun updateTicket(
        ticketId: String, title: String? = null, description: String? = null,
        status: TicketStatus? = null, priority: Priority? = null, color: String? = null,
        dueDate: Long? = null, clearDueDate: Boolean = false,
        recurrence: Recurrence? = null, assigneeId: String? = null, clearAssignee: Boolean = false,
        columnId: String? = null, labelIds: List<String>? = null,
        updatedBy: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            // Construction dynamique du SQL selon les champs fournis
            val fields = mutableListOf<String>()
            if (title != null) fields.add("title=?")
            if (description != null) fields.add("description=?")
            if (status != null) fields.add("status=?")
            if (priority != null) fields.add("priority=?")
            if (color != null) fields.add("color=?")
            if (dueDate != null || clearDueDate) fields.add("dueDate=?")
            if (recurrence != null) fields.add("recurrence=?")
            if (assigneeId != null || clearAssignee) fields.add("assigneeId=?")
            if (columnId != null) fields.add("columnId=?")
            fields.add("updatedAt=?")

            if (fields.size <= 1) return@use true // seulement updatedAt

            val sql = "UPDATE tickets SET ${fields.joinToString(",")} WHERE id=?"
            conn.prepareStatement(sql).use { ps ->
                var idx = 1
                if (title != null) ps.setString(idx++, title)
                if (description != null) ps.setString(idx++, description)
                if (status != null) ps.setString(idx++, status.name)
                if (priority != null) ps.setString(idx++, priority.name)
                if (color != null) ps.setString(idx++, color)
                if (dueDate != null) ps.setTimestamp(idx++, java.sql.Timestamp(dueDate))
                else if (clearDueDate) ps.setNull(idx++, java.sql.Types.TIMESTAMP)
                if (recurrence != null) ps.setString(idx++, recurrence.name)
                if (assigneeId != null) ps.setString(idx++, assigneeId)
                else if (clearAssignee) ps.setNull(idx++, java.sql.Types.VARCHAR)
                if (columnId != null) ps.setString(idx++, columnId)
                ps.setTimestamp(idx++, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(idx, ticketId)
                ps.executeUpdate()
            }

            // Update labels
            if (labelIds != null) {
                conn.prepareStatement("DELETE FROM _TicketLabels WHERE B=?").use { ps ->
                    ps.setString(1, ticketId); ps.executeUpdate()
                }
                for (labelId in labelIds) {
                    conn.prepareStatement("INSERT IGNORE INTO _TicketLabels (A, B) VALUES (?,?)").use { ps ->
                        ps.setString(1, labelId); ps.setString(2, ticketId); ps.executeUpdate()
                    }
                }
            }
            true
        }
    }

    suspend fun deleteTicket(ticketId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM tickets WHERE id=?").use { ps ->
                ps.setString(1, ticketId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun reorderTicket(ticketId: String, newOrder: Int, columnId: String?): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE tickets SET `order`=?, columnId=?, updatedAt=? WHERE id=?").use { ps ->
                ps.setInt(1, newOrder); ps.setString(2, columnId)
                ps.setTimestamp(3, java.sql.Timestamp(System.currentTimeMillis())); ps.setString(4, ticketId)
                ps.executeUpdate() > 0
            }
        }
    }

    private fun getTicketLabels(ticketId: String, conn: Connection): List<Label> {
        val ps = conn.prepareStatement("""
            SELECT l.id, l.name, l.color, l.projectId
            FROM labels l
            JOIN _TicketLabels tl ON tl.A = l.id
            WHERE tl.B = ?
        """)
        ps.setString(1, ticketId)
        val rs = ps.executeQuery()
        val labels = mutableListOf<Label>()
        while (rs.next()) {
            labels.add(Label(rs.getString("id"), rs.getString("name"), rs.getString("color"), rs.getString("projectId")))
        }
        return labels
    }

    // Mappe un ResultSet SQL vers un objet Ticket (sans labels/subTasks/comments — chargés séparément)
    private fun mapTicket(rs: ResultSet, conn: Connection): Ticket {
        val id = rs.getString("id")
        val assigneeId = rs.getString("assigneeId")
        val creatorId = rs.getString("creatorId")
        return Ticket(
            id = id,
            title = rs.getString("title"),
            description = rs.getString("description"),
            status = TicketStatus.valueOf(rs.getString("status")),
            priority = Priority.valueOf(rs.getString("priority")),
            color = rs.getString("color"),
            dueDate = rs.getTimestamp("dueDate")?.time,
            order = rs.getInt("order"),
            // try/catch au cas où une valeur inconnue est en BDD (ex: migration incomplète)
            recurrence = try { Recurrence.valueOf(rs.getString("recurrence") ?: "NONE") } catch (e: Exception) { Recurrence.NONE },
            projectId = rs.getString("projectId"),
            columnId = rs.getString("columnId"),
            assigneeId = assigneeId,
            creatorId = creatorId,
            createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
            updatedAt = rs.getTimestamp("updatedAt")?.time ?: 0L,
            assignee = if (assigneeId != null) UserLight(assigneeId, rs.getString("assigneeUsername") ?: "", rs.getString("assigneeAvatar")) else null,
            creator = UserLight(creatorId, rs.getString("creatorUsername") ?: "", rs.getString("creatorAvatar")),
            commentCount = rs.getInt("commentCount"),
            subTaskCount = rs.getInt("subTaskCount")
        )
    }
}
