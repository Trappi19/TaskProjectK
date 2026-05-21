package com.example.taskproject.data.db

import com.example.taskproject.data.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.sql.Connection
import java.util.UUID

/**
 * DAO pour l'authentification et la gestion du profil utilisateur.
 * Le hash des mots de passe est BCrypt (compatible avec le serveur web Node.js).
 */
object AuthDao {

    /**
     * Tente un login : récupère l'user par email puis vérifie le hash BCrypt.
     * @return User si succès, null si email introuvable ou mot de passe incorrect.
     */
    suspend fun login(email: String, password: String): User? =
        withContext(Dispatchers.IO) {
            DatabaseHelper.getConnection().use { conn ->
                val user = findByEmail(conn, email) ?: return@use null
                // Vérification BCrypt — compatible avec le hash stocké par le serveur web
                if (verifyBcrypt(password, user.passwordHash)) user else null
            }
        }

    /**
     * Crée un compte. Vérifie l'unicité email + username avant insertion.
     * @return User créé, ou null si email/username déjà pris.
     */
    suspend fun register(
        email: String,
        username: String,
        password: String
    ): User? = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            // Vérifie unicité avant d'insérer
            val existingEmail = findByEmail(conn, email)
            val existingUsername = findByUsername(conn, username)
            if (existingEmail != null || existingUsername != null) return@use null

            val id = UUID.randomUUID().toString()
            val hash = hashBcrypt(password)
            val now = System.currentTimeMillis()

            conn.prepareStatement(
                "INSERT INTO users (id, email, username, password, createdAt, updatedAt) VALUES (?,?,?,?,?,?)"
            ).use { ps ->
                ps.setString(1, id)
                ps.setString(2, email)
                ps.setString(3, username)
                ps.setString(4, hash)
                ps.setTimestamp(5, java.sql.Timestamp(now))
                ps.setTimestamp(6, java.sql.Timestamp(now))
                ps.executeUpdate()
            }

            User(
                id = id,
                email = email,
                username = username,
                passwordHash = hash,
                createdAt = now
            )
        }
    }

    fun findByEmail(conn: Connection, email: String): User? {
        val ps = conn.prepareStatement(
            "SELECT id, email, username, password, avatar, bio, isAdmin, createdAt FROM users WHERE email = ? LIMIT 1"
        )
        ps.setString(1, email)
        val rs = ps.executeQuery()
        return if (rs.next()) {
            User(
                id = rs.getString("id"),
                email = rs.getString("email"),
                username = rs.getString("username"),
                passwordHash = rs.getString("password"),
                avatar = rs.getString("avatar"),
                bio = rs.getString("bio"),
                isAdmin = rs.getBoolean("isAdmin"),
                createdAt = rs.getTimestamp("createdAt")?.time ?: 0L
            )
        } else null
    }

    fun findByUsername(conn: Connection, username: String): User? {
        val ps = conn.prepareStatement(
            "SELECT id FROM users WHERE username = ? LIMIT 1"
        )
        ps.setString(1, username)
        val rs = ps.executeQuery()
        return if (rs.next()) User(
            id = rs.getString("id"), email = "", username = username, passwordHash = ""
        ) else null
    }

    suspend fun getUserById(userId: String): User? = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement(
                "SELECT id, email, username, password, avatar, bio, isAdmin, createdAt FROM users WHERE id = ? LIMIT 1"
            ).use { ps ->
                ps.setString(1, userId)
                val rs = ps.executeQuery()
                if (rs.next()) User(
                    id = rs.getString("id"),
                    email = rs.getString("email"),
                    username = rs.getString("username"),
                    passwordHash = rs.getString("password"),
                    avatar = rs.getString("avatar"),
                    bio = rs.getString("bio"),
                    isAdmin = rs.getBoolean("isAdmin"),
                    createdAt = rs.getTimestamp("createdAt")?.time ?: 0L
                ) else null
            }
        }
    }

    suspend fun updateProfile(
        userId: String,
        username: String,
        bio: String?,
        avatar: String?
    ): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            conn.prepareStatement(
                "UPDATE users SET username=?, bio=?, avatar=?, updatedAt=? WHERE id=?"
            ).use { ps ->
                ps.setString(1, username)
                ps.setString(2, bio)
                ps.setString(3, avatar)
                ps.setTimestamp(4, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(5, userId)
                ps.executeUpdate() > 0
            }
        }
    }

    suspend fun updatePassword(
        userId: String,
        currentPassword: String,
        newPassword: String
    ): Boolean = withContext(Dispatchers.IO) {
        DatabaseHelper.getConnection().use { conn ->
            val user = conn.prepareStatement(
                "SELECT password FROM users WHERE id=?"
            ).use { ps ->
                ps.setString(1, userId)
                val rs = ps.executeQuery()
                if (rs.next()) rs.getString("password") else null
            } ?: return@use false

            if (!verifyBcrypt(currentPassword, user)) return@use false

            val newHash = hashBcrypt(newPassword)
            conn.prepareStatement(
                "UPDATE users SET password=?, updatedAt=? WHERE id=?"
            ).use { ps ->
                ps.setString(1, newHash)
                ps.setTimestamp(2, java.sql.Timestamp(System.currentTimeMillis()))
                ps.setString(3, userId)
                ps.executeUpdate() > 0
            }
        }
    }

    // ── BCrypt helpers ────────────────────────────────────────────────────────
    // BCrypt.kt est inclus directement dans le projet (pas de dépendance externe)
    // cost factor 12 = bon compromis sécurité/perf sur mobile

    private fun hashBcrypt(password: String): String {
        return BCrypt.hashpw(password, BCrypt.gensalt(12))
    }

    // Attrape les exceptions si le hash stocké est malformé
    private fun verifyBcrypt(password: String, hash: String): Boolean = try {
        BCrypt.checkpw(password, hash)
    } catch (e: Exception) {
        false
    }
}
