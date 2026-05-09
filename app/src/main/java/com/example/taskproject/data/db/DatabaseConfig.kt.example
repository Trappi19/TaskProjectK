package com.example.taskproject.data.db

/**
 * Configuration de la connexion MariaDB.
 * Remplacez ces valeurs par vos paramètres réels.
 */
object DatabaseConfig {
    const val HOST = "YOUR_HOST"
    const val PORT = 3306
    const val DATABASE = "YOUR_DB_NAME"
    const val USER = "YOUR_USER"
    const val PASSWORD = "YOUR_PASSWORD"

    val JDBC_URL: String
        get() = "jdbc:mariadb://$HOST:$PORT/$DATABASE?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=10000&socketTimeout=30000"
}
