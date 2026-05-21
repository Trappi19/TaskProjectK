package com.example.taskproject.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskproject.data.db.AuthDao
import com.example.taskproject.data.model.User
import com.example.taskproject.util.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// États possibles pendant le flux d'authentification
sealed class AuthState {
    object Idle : AuthState()      // Aucune action en cours
    object Loading : AuthState()   // Requête en cours
    data class Success(val user: User) : AuthState()    // Connecté
    data class Error(val message: String) : AuthState() // Erreur (bad creds, DB, etc.)
}

/**
 * ViewModel d'authentification — partagé dans toute l'app via MainActivity.
 * Utilise AndroidViewModel pour accéder au Context (SessionManager).
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager.getInstance(application)

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    // Initialisé depuis la session persistée (si déjà connecté au lancement)
    private val _currentUser = MutableStateFlow<User?>(sessionManager.currentUser)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    val isLoggedIn: Boolean get() = sessionManager.isLoggedIn

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val user = AuthDao.login(email.trim(), password)
                if (user != null) {
                    sessionManager.saveSession(user) // Persiste la session chiffrée
                    _currentUser.value = user
                    _authState.value = AuthState.Success(user)
                } else {
                    _authState.value = AuthState.Error("Email ou mot de passe incorrect")
                }
            } catch (e: Exception) {
                // Distingue les erreurs réseau/DB des autres erreurs
                _authState.value = AuthState.Error(
                    when {
                        e.message?.contains("Communications link failure") == true -> "Impossible de se connecter à la base de données"
                        e.message?.contains("Access denied") == true -> "Accès refusé à la base de données"
                        else -> "Erreur : ${e.message}"
                    }
                )
            }
        }
    }

    fun register(email: String, username: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val user = AuthDao.register(email.trim(), username.trim(), password)
                if (user != null) {
                    sessionManager.saveSession(user)
                    _currentUser.value = user
                    _authState.value = AuthState.Success(user)
                } else {
                    // null = email ou username déjà pris (vérifié dans AuthDao)
                    _authState.value = AuthState.Error("Cet email ou nom d'utilisateur est déjà utilisé")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error("Erreur : ${e.message}")
            }
        }
    }

    fun logout() {
        sessionManager.clearSession() // Efface les SharedPreferences chiffrées
        _currentUser.value = null
        _authState.value = AuthState.Idle
    }

    // Remet l'état à Idle (ex: après fermeture d'un dialog d'erreur)
    fun resetState() {
        _authState.value = AuthState.Idle
    }

    // Met à jour l'user dans la session ET dans le flow (ex: après modif de profil)
    fun updateCurrentUser(user: User) {
        sessionManager.updateUser(user)
        _currentUser.value = user
    }

    // Appelé au démarrage si une session valide existe déjà → pas de nouvel appel DB
    fun restoreSession(user: User) {
        _currentUser.value = user
        _authState.value = AuthState.Success(user)
    }
}
