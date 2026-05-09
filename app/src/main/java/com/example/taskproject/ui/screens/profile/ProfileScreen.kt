package com.example.taskproject.ui.screens.profile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.User
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    user: User,
    onLogout: () -> Unit,
    onUserUpdated: (User) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Profil", "Mot de passe")

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {
        // Avatar header
        Box(
            modifier = Modifier.fillMaxWidth().background(BgCard).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(80.dp).clip(CircleShape).background(GoldMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        user.username.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                        fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Gold
                    )
                }
                Text(user.username, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(user.email, fontSize = 14.sp, color = TextSecondary)
                if (user.isAdmin) {
                    Box(
                        modifier = Modifier.background(Gold.copy(alpha = 0.15f), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
                    ) { Text("Administrateur", fontSize = 11.sp, color = Gold, fontWeight = FontWeight.SemiBold) }
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = BgSurface,
            contentColor = Gold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(color = Gold, modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]))
            }
        ) {
            tabs.forEachIndexed { i, title ->
                Tab(
                    selected = selectedTab == i,
                    onClick = { selectedTab = i },
                    text = { Text(title, fontSize = 13.sp, color = if (selectedTab == i) Gold else TextSecondary) }
                )
            }
        }

        when (selectedTab) {
            0 -> ProfileTab(user = user, viewModel = viewModel, onUserUpdated = onUserUpdated)
            1 -> PasswordTab(viewModel = viewModel, userId = user.id)
        }

        // Logout
        Spacer(Modifier.weight(1f))
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PriorityCritical),
                border = BorderStroke(1.dp, PriorityCritical)
            ) {
                Icon(Icons.Default.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Se déconnecter")
            }
        }
    }
}

@Composable
fun ProfileTab(user: User, viewModel: ProfileViewModel, onUserUpdated: (User) -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    var username by remember { mutableStateOf(user.username) }
    var email by remember { mutableStateOf(user.email) }
    var bio by remember { mutableStateOf(user.bio ?: "") }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AppTextField(value = username, onValueChange = { username = it }, label = "Nom d'utilisateur")
        AppTextField(value = email, onValueChange = { email = it }, label = "Email")
        AppTextField(value = bio, onValueChange = { bio = it }, label = "Bio", singleLine = false, maxLines = 4)

        uiState.successMessage?.let { msg ->
            Text(msg, color = StatusDone, fontSize = 13.sp)
        }
        uiState.error?.let { err ->
            Text(err, color = PriorityCritical, fontSize = 13.sp)
        }

        GoldButton(
            text = "Sauvegarder",
            onClick = {
                viewModel.updateProfile(
                    userId = user.id,
                    username = username.trim(),
                    bio = bio.ifBlank { null },
                    avatar = null,
                    onSuccess = { updatedUser -> onUserUpdated(updatedUser) }
                )
            },
            icon = Icons.Default.Save,
            modifier = Modifier.fillMaxWidth(),
            isLoading = uiState.isLoading
        )
    }
}

@Composable
fun PasswordTab(viewModel: ProfileViewModel, userId: String) {
    val uiState by viewModel.uiState.collectAsState()
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var confirmError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AppTextField(
            value = currentPassword,
            onValueChange = { currentPassword = it },
            label = "Mot de passe actuel",
            isPassword = true
        )
        AppTextField(
            value = newPassword,
            onValueChange = { newPassword = it },
            label = "Nouveau mot de passe",
            isPassword = true
        )
        AppTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; confirmError = null },
            label = "Confirmer le mot de passe",
            isPassword = true,
            isError = confirmError != null,
            errorMessage = confirmError
        )

        uiState.successMessage?.let { Text(it, color = StatusDone, fontSize = 13.sp) }
        uiState.error?.let { Text(it, color = PriorityCritical, fontSize = 13.sp) }

        GoldButton(
            text = "Changer le mot de passe",
            onClick = {
                if (newPassword != confirmPassword) {
                    confirmError = "Les mots de passe ne correspondent pas"
                    return@GoldButton
                }
                if (newPassword.length < 6) {
                    confirmError = "Minimum 6 caractères"
                    return@GoldButton
                }
                viewModel.updatePassword(userId, currentPassword, newPassword)
            },
            icon = Icons.Default.Lock,
            modifier = Modifier.fillMaxWidth(),
            isLoading = uiState.isLoading
        )
    }
}
