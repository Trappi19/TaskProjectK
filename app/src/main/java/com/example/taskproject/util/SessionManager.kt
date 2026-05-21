package com.example.taskproject.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.taskproject.data.model.User

/**
 * Gestion de la session utilisateur persistée via EncryptedSharedPreferences (AES-256).
 * Singleton — utiliser getInstance() pour récupérer l'instance.
 */
class SessionManager(context: Context) {

    // Clé maître AES-256-GCM stockée dans le Android Keystore
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    // Stockage chiffré ; fallback en clair si EncryptedSharedPreferences échoue (ex: reset de clés)
    private val prefs: SharedPreferences = try {
        EncryptedSharedPreferences.create(
            context, "task_session_secure", masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback si le chiffrement échoue (premier lancement / reset)
        context.getSharedPreferences("task_session_fallback", Context.MODE_PRIVATE)
    }

    companion object {
        // Clés des préférences stockées
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USERNAME = "user_username"
        private const val KEY_AVATAR = "user_avatar"
        private const val KEY_BIO = "user_bio"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_CREATED_AT = "user_created_at"

        // Double-check locking pour le singleton thread-safe
        @Volatile private var instance: SessionManager? = null

        fun getInstance(context: Context): SessionManager =
            instance ?: synchronized(this) {
                instance ?: SessionManager(context.applicationContext).also { instance = it }
            }
    }

    val isLoggedIn: Boolean get() = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    val currentUserId: String? get() = prefs.getString(KEY_USER_ID, null)

    // Reconstruit un objet User depuis les préférences (sans passwordHash — non stocké)
    val currentUser: User?
        get() {
            val id = prefs.getString(KEY_USER_ID, null) ?: return null
            return User(
                id = id,
                email = prefs.getString(KEY_USER_EMAIL, "") ?: "",
                username = prefs.getString(KEY_USERNAME, "") ?: "",
                avatar = prefs.getString(KEY_AVATAR, null),
                bio = prefs.getString(KEY_BIO, null),
                createdAt = prefs.getLong(KEY_CREATED_AT, 0L)
            )
        }

    // Persiste toutes les infos de session après login/register
    fun saveSession(user: User) {
        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .putString(KEY_USER_ID, user.id)
            .putString(KEY_USER_EMAIL, user.email)
            .putString(KEY_USERNAME, user.username)
            .putString(KEY_AVATAR, user.avatar)
            .putString(KEY_BIO, user.bio)
            .putLong(KEY_CREATED_AT, user.createdAt)
            .apply()
    }

    // Mise à jour partielle (profil modifié) — ne touche pas à KEY_IS_LOGGED_IN ni KEY_USER_ID
    fun updateUser(user: User) {
        prefs.edit()
            .putString(KEY_USER_EMAIL, user.email)
            .putString(KEY_USERNAME, user.username)
            .putString(KEY_AVATAR, user.avatar)
            .putString(KEY_BIO, user.bio)
            .apply()
    }

    // Supprime toutes les données de session (logout)
    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
