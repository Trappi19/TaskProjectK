package com.example.taskproject.data.db

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager

object DatabaseHelper {

    init {
        // Chargement du driver MariaDB
        Class.forName("org.mariadb.jdbc.Driver")
    }

    /**
     * Obtient une connexion JDBC.
     * TOUJOURS appelé depuis un dispatcher IO (Dispatchers.IO).
     */
    fun getConnection(): Connection = DriverManager.getConnection(
        DatabaseConfig.JDBC_URL,
        DatabaseConfig.USER,
        DatabaseConfig.PASSWORD
    )

    /**
     * Helper pour exécuter un bloc avec une connexion, toujours sur Dispatchers.IO.
     */
    suspend fun <T> withConnection(block: (Connection) -> T): T =
        withContext(Dispatchers.IO) {
            getConnection().use { conn -> block(conn) }
        }

    /**
     * Teste la connexion à la base de données.
     * @return true si la connexion est établie, false sinon.
     */
    suspend fun testConnection(): Boolean = try {
        withConnection { conn -> !conn.isClosed }
        true
    } catch (e: Exception) {
        false
    }

    /**
     * Initialise les tables si elles n'existent pas (utile pour premier lancement).
     */
    suspend fun initSchema() = withContext(Dispatchers.IO) {
        getConnection().use { conn ->
            conn.createStatement().use { stmt ->
                // Les tables sont déjà créées par Prisma côté serveur web.
                // Ce bloc est un no-op en production, mais peut servir de fallback.
                stmt.execute("SELECT 1") // simple ping
            }
        }
    }
}
