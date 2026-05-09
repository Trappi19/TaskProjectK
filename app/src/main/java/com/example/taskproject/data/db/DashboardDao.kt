package com.example.taskproject.data.db

import com.example.taskproject.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DashboardDao {

    suspend fun getStats(userId: String): DashboardStats = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            // Tickets par statut (projets de l'user)
            val statusMap = mutableMapOf(
                TicketStatus.BACKLOG to 0, TicketStatus.IN_PROGRESS to 0,
                TicketStatus.REVIEW to 0, TicketStatus.DONE to 0
            )
            val statusPs = conn.prepareStatement("""
                SELECT t.status, COUNT(*) as cnt
                FROM tickets t
                JOIN projects p ON p.id = t.projectId
                LEFT JOIN project_members pm ON pm.projectId = p.id
                WHERE p.ownerId=? OR pm.userId=?
                GROUP BY t.status
            """)
            statusPs.setString(1, userId); statusPs.setString(2, userId)
            val statusRs = statusPs.executeQuery()
            while (statusRs.next()) {
                try { statusMap[TicketStatus.valueOf(statusRs.getString("status"))] = statusRs.getInt("cnt") } catch (e: Exception) {}
            }

            // Tickets par priorité
            val priorityMap = mutableMapOf(
                Priority.LOW to 0, Priority.MEDIUM to 0, Priority.HIGH to 0, Priority.CRITICAL to 0
            )
            val priorityPs = conn.prepareStatement("""
                SELECT t.priority, COUNT(*) as cnt
                FROM tickets t
                JOIN projects p ON p.id = t.projectId
                LEFT JOIN project_members pm ON pm.projectId = p.id
                WHERE p.ownerId=? OR pm.userId=?
                GROUP BY t.priority
            """)
            priorityPs.setString(1, userId); priorityPs.setString(2, userId)
            val priorityRs = priorityPs.executeQuery()
            while (priorityRs.next()) {
                try { priorityMap[Priority.valueOf(priorityRs.getString("priority"))] = priorityRs.getInt("cnt") } catch (e: Exception) {}
            }

            // Progression des projets
            val progressPs = conn.prepareStatement("""
                SELECT p.id, p.name, p.color,
                       COUNT(t.id) as total,
                       SUM(CASE WHEN t.status='DONE' THEN 1 ELSE 0 END) as done
                FROM projects p
                LEFT JOIN tickets t ON t.projectId = p.id
                LEFT JOIN project_members pm ON pm.projectId = p.id
                WHERE (p.ownerId=? OR pm.userId=?) AND p.isArchived=0
                GROUP BY p.id, p.name, p.color
                ORDER BY p.createdAt DESC
                LIMIT 10
            """)
            progressPs.setString(1, userId); progressPs.setString(2, userId)
            val progressRs = progressPs.executeQuery()
            val progress = mutableListOf<ProjectProgress>()
            while (progressRs.next()) {
                val total = progressRs.getInt("total")
                val done = progressRs.getInt("done")
                val percent = if (total > 0) (done * 100 / total) else 0
                progress.add(ProjectProgress(
                    id = progressRs.getString("id"), name = progressRs.getString("name"),
                    color = progressRs.getString("color") ?: "#c9a84c",
                    total = total, done = done, percent = percent
                ))
            }

            DashboardStats(byStatus = statusMap, byPriority = priorityMap, projectProgress = progress)
        }
    }
}
