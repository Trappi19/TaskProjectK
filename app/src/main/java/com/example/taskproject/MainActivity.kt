package com.example.taskproject

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.taskproject.ui.navigation.AppNavigation
import com.example.taskproject.ui.theme.TaskProjectTheme
import com.example.taskproject.util.SessionManager
import com.example.taskproject.viewmodel.AuthViewModel
import com.example.taskproject.workers.ReminderWorker

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* permission result handled silently */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Restore session
        val session = SessionManager.getInstance(applicationContext)
        if (session.isLoggedIn) {
            authViewModel.restoreSession(session.currentUser!!)
            ReminderWorker.schedule(this)
        }

        setContent {
            TaskProjectTheme {
                val authState by authViewModel.authState.collectAsState()
                val currentUser by authViewModel.currentUser.collectAsState()
                val isLoggedIn = authViewModel.isLoggedIn || authState is com.example.taskproject.viewmodel.AuthState.Success

                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn) ReminderWorker.schedule(applicationContext)
                    else ReminderWorker.cancel(applicationContext)
                }

                AppNavigation(
                    authViewModel = authViewModel,
                    isLoggedIn = isLoggedIn,
                    currentUser = currentUser
                )
            }
        }
    }
}
