package com.example.taskproject.data.db

import com.example.taskproject.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SearchDao {

    suspend fun search(query: String, userId: String): SearchResults = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val q = "%$query%"

            // Tickets
            val ticketPs = conn.prepareStatement("""
                SELECT t.id, t.title, t.description, t.status, t.priority,
                       p.id as projectId, p.name as projectName, p.color as projectColor,
                       a.id as assigneeId, a.username as assigneeUsername, a.avatar as assigneeAvatar
                FROM tickets t
                JOIN projects p ON p.id = t.projectId
                LEFT JOIN project_members pm ON pm.projectId = p.id
                LEFT JOIN users a ON a.id = t.assigneeId
                WHERE (p.ownerId=? OR pm.userId=?)
                  AND (t.title LIKE ? OR t.description LIKE ?)
                ORDER BY t.updatedAt DESC
                LIMIT 20
            """)
            ticketPs.setString(1, userId); ticketPs.setString(2, userId)
            ticketPs.setString(3, q); ticketPs.setString(4, q)
            val ticketRs = ticketPs.executeQuery()
            val tickets = mutableListOf<SearchTicket>()
            val seen = mutableSetOf<String>()
            while (ticketRs.next()) {
                val id = ticketRs.getString("id")
                if (id in seen) continue; seen.add(id)
                val assigneeId = ticketRs.getString("assigneeId")
                tickets.add(SearchTicket(
                    id = id, title = ticketRs.getString("title"),
                    description = ticketRs.getString("description"),
                    status = try { TicketStatus.valueOf(ticketRs.getString("status")) } catch (e: Exception) { TicketStatus.BACKLOG },
                    priority = try { Priority.valueOf(ticketRs.getString("priority")) } catch (e: Exception) { Priority.MEDIUM },
                    projectId = ticketRs.getString("projectId"), projectName = ticketRs.getString("projectName"),
                    projectColor = ticketRs.getString("projectColor") ?: "#c9a84c",
                    assignee = if (assigneeId != null) UserLight(assigneeId, ticketRs.getString("assigneeUsername") ?: "", ticketRs.getString("assigneeAvatar")) else null
                ))
            }

            // Projets
            val projPs = conn.prepareStatement("""
                SELECT DISTINCT p.id, p.name, p.description, p.color,
                       (SELECT COUNT(*) FROM tickets t WHERE t.projectId = p.id) as ticketCount
                FROM projects p
                LEFT JOIN project_members pm ON pm.projectId = p.id
                WHERE (p.ownerId=? OR pm.userId=?)
                  AND (p.name LIKE ? OR p.description LIKE ?)
                  AND p.isArchived=0
                ORDER BY p.updatedAt DESC
                LIMIT 10
            """)
            projPs.setString(1, userId); projPs.setString(2, userId)
            projPs.setString(3, q); projPs.setString(4, q)
            val projRs = projPs.executeQuery()
            val projects = mutableListOf<SearchProject>()
            while (projRs.next()) {
                projects.add(SearchProject(
                    id = projRs.getString("id"), name = projRs.getString("name"),
                    description = projRs.getString("description"),
                    color = projRs.getString("color") ?: "#c9a84c",
                    ticketCount = projRs.getInt("ticketCount")
                ))
            }

            SearchResults(tickets = tickets, projects = projects)
        }
    }
}
