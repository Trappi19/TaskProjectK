package com.example.taskproject.data.db

import com.example.taskproject.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.util.UUID

/**
 * DAO pour les projets, labels et membres.
 * Un user voit les projets dont il est owner OU membre (DISTINCT pour éviter les doublons).
 */
object ProjectDao {

    // Projets accessibles à l'user : owner direct OU via project_members
    suspend fun getProjectsForUser(userId: String): List<Project> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            // DISTINCT car l'user peut apparaître comme owner ET membre du même projet
            val ps = conn.prepareStatement("""
                SELECT DISTINCT p.id, p.name, p.description, p.color, p.isArchived, p.ownerId,
                       p.createdAt, p.updatedAt,
                       u.username as ownerUsername, u.avatar as ownerAvatar,
                       (SELECT COUNT(*) FROM tickets t WHERE t.projectId = p.id) as ticketCount
                FROM projects p
                JOIN users u ON u.id = p.ownerId
                LEFT JOIN project_members pm ON pm.projectId = p.id
                WHERE p.ownerId = ? OR pm.userId = ?
                ORDER BY p.createdAt DESC
            """)
            ps.setString(1, userId); ps.setString(2, userId)
            val rs = ps.executeQuery()
            val projects = mutableListOf<Project>()
            while (rs.next()) {
                projects.add(mapProject(rs, conn))
            }
            projects
        }
    }

    suspend fun getProject(projectId: String): Project? = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT p.id, p.name, p.description, p.color, p.isArchived, p.ownerId,
                       p.createdAt, p.updatedAt,
                       u.username as ownerUsername, u.avatar as ownerAvatar,
                       (SELECT COUNT(*) FROM tickets t WHERE t.projectId = p.id) as ticketCount
                FROM projects p
                JOIN users u ON u.id = p.ownerId
                WHERE p.id = ?
            """)
            ps.setString(1, projectId)
            val rs = ps.executeQuery()
            if (rs.next()) mapProject(rs, conn) else null
        }
    }

    suspend fun createProject(
        name: String, description: String?, color: String, ownerId: String
    ): Project = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            conn.prepareStatement(
                "INSERT INTO projects (id, name, description, color, isArchived, ownerId, createdAt, updatedAt) VALUES (?,?,?,?,0,?,?,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, name); ps.setString(3, description)
                ps.setString(4, color); ps.setString(5, ownerId)
                ps.setTimestamp(6, java.sql.Timestamp(now)); ps.setTimestamp(7, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            // L'owner est automatiquement ajouté comme membre OWNER (nécessaire pour les requêtes de membres)
            val memberId = UUID.randomUUID().toString()
            conn.prepareStatement(
                "INSERT INTO project_members (id, projectId, userId, role, joinedAt) VALUES (?,?,?,'OWNER',?)"
            ).use { ps ->
                ps.setString(1, memberId); ps.setString(2, id); ps.setString(3, ownerId)
                ps.setTimestamp(4, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            getProject(id)!!
        }
    }

    suspend fun updateProject(
        projectId: String, name: String?, description: String?, color: String?, isArchived: Boolean?
    ): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val fields = mutableListOf<String>()
            if (name != null) fields.add("name=?")
            if (description != null) fields.add("description=?")
            if (color != null) fields.add("color=?")
            if (isArchived != null) fields.add("isArchived=?")
            fields.add("updatedAt=?")
            val sql = "UPDATE projects SET ${fields.joinToString(",")} WHERE id=?"
            conn.prepareStatement(sql).use { ps ->
                var idx = 1
                if (name != null) ps.setString(idx++, name)
                if (description != null) ps.setString(idx++, description)
                if (color != null) ps.setString(idx++, color)
                if (isArchived != null) ps.setBoolean(idx++, isArchived)
                ps.setTimestamp(idx++, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(idx, projectId)
                ps.executeUpdate() > 0
            }
        }
    }

    suspend fun deleteProject(projectId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM projects WHERE id=?").use { ps ->
                ps.setString(1, projectId)
                ps.executeUpdate() > 0
            }
        }
    }

    // ── Labels ─────────────────────────────────────────────────────────────────

    suspend fun getLabels(projectId: String): List<Label> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("SELECT id, name, color, projectId FROM labels WHERE projectId=?")
            ps.setString(1, projectId)
            val rs = ps.executeQuery()
            val labels = mutableListOf<Label>()
            while (rs.next()) {
                labels.add(Label(rs.getString("id"), rs.getString("name"), rs.getString("color"), rs.getString("projectId")))
            }
            labels
        }
    }

    suspend fun createLabel(projectId: String, name: String, color: String): Label = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val id = UUID.randomUUID().toString()
            conn.prepareStatement("INSERT INTO labels (id, name, color, projectId) VALUES (?,?,?,?)").use { ps ->
                ps.setString(1, id); ps.setString(2, name); ps.setString(3, color); ps.setString(4, projectId)
                ps.executeUpdate()
            }
            Label(id, name, color, projectId)
        }
    }

    suspend fun deleteLabel(labelId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM labels WHERE id=?").use { ps ->
                ps.setString(1, labelId); ps.executeUpdate() > 0
            }
        }
    }

    // ── Members ────────────────────────────────────────────────────────────────

    suspend fun getMembers(projectId: String): List<ProjectMember> = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val ps = conn.prepareStatement("""
                SELECT pm.id, pm.projectId, pm.userId, pm.role, pm.joinedAt,
                       u.username, u.avatar, u.email
                FROM project_members pm
                JOIN users u ON u.id = pm.userId
                WHERE pm.projectId=?
            """)
            ps.setString(1, projectId)
            val rs = ps.executeQuery()
            val members = mutableListOf<ProjectMember>()
            while (rs.next()) {
                members.add(ProjectMember(
                    id = rs.getString("id"), projectId = rs.getString("projectId"),
                    userId = rs.getString("userId"),
                    role = MemberRole.valueOf(rs.getString("role")),
                    joinedAt = rs.getTimestamp("joinedAt")?.time ?: 0L,
                    user = UserLight(rs.getString("userId"), rs.getString("username"), rs.getString("avatar"), rs.getString("email"))
                ))
            }
            members
        }
    }

    // Invite un membre par email. Retourne null si email inconnu ou déjà membre.
    suspend fun addMember(projectId: String, email: String, role: MemberRole): ProjectMember? = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            // Recherche l'user par email (on invite par email, pas par ID)
            val userPs = conn.prepareStatement("SELECT id, username, avatar FROM users WHERE email=? LIMIT 1")
            userPs.setString(1, email)
            val userRs = userPs.executeQuery()
            if (!userRs.next()) return@use null // Email non trouvé

            val userId = userRs.getString("id")
            val username = userRs.getString("username")
            val avatar = userRs.getString("avatar")

            // Empêche les doublons dans project_members
            val checkPs = conn.prepareStatement("SELECT id FROM project_members WHERE projectId=? AND userId=?")
            checkPs.setString(1, projectId); checkPs.setString(2, userId)
            if (checkPs.executeQuery().next()) return@use null

            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            conn.prepareStatement(
                "INSERT INTO project_members (id, projectId, userId, role, joinedAt) VALUES (?,?,?,?,?)"
            ).use { ps ->
                ps.setString(1, id); ps.setString(2, projectId); ps.setString(3, userId)
                ps.setString(4, role.name); ps.setTimestamp(5, java.sql.Timestamp(now))
                ps.executeUpdate()
            }
            ProjectMember(id = id, projectId = projectId, userId = userId, role = role, joinedAt = now,
                user = UserLight(userId, username, avatar, email))
        }
    }

    suspend fun updateMemberRole(memberId: String, role: MemberRole): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("UPDATE project_members SET role=? WHERE id=?").use { ps ->
                ps.setString(1, role.name); ps.setString(2, memberId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun removeMember(memberId: String): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("DELETE FROM project_members WHERE id=?").use { ps ->
                ps.setString(1, memberId); ps.executeUpdate() > 0
            }
        }
    }

    suspend fun getUserRole(projectId: String, userId: String): MemberRole? = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement("SELECT role FROM project_members WHERE projectId=? AND userId=?").use { ps ->
                ps.setString(1, projectId); ps.setString(2, userId)
                val rs = ps.executeQuery()
                if (rs.next()) MemberRole.valueOf(rs.getString("role")) else null
            }
        }
    }

    // ── Helper ─────────────────────────────────────────────────────────────────

    private fun mapProject(rs: java.sql.ResultSet, conn: Connection): Project {
        val id = rs.getString("id")
        return Project(
            id = id,
            name = rs.getString("name"),
            description = rs.getString("description"),
            color = rs.getString("color") ?: "#c9a84c",
            isArchived = rs.getBoolean("isArchived"),
            ownerId = rs.getString("ownerId"),
            createdAt = rs.getTimestamp("createdAt")?.time ?: 0L,
            updatedAt = rs.getTimestamp("updatedAt")?.time ?: 0L,
            owner = UserLight(rs.getString("ownerId"), rs.getString("ownerUsername"), rs.getString("ownerAvatar")),
            ticketCount = rs.getInt("ticketCount")
        )
    }
}
