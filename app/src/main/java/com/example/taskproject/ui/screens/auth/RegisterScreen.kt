package com.example.taskproject.ui.screens.auth

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.viewmodel.AuthState
import com.example.taskproject.viewmodel.AuthViewModel

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit,
    onRegisterSuccess: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val authState by viewModel.authState.collectAsState()

    LaunchedEffect(authState) {
        if (authState is AuthState.Success) {
            viewModel.resetState()
            onRegisterSuccess()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(BgBase),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(60.dp))

            AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(72.dp).background(GoldMuted, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("T", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Gold)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Créer un compte", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("Rejoignez votre équipe", fontSize = 14.sp, color = TextSecondary)
                }
            }

            Spacer(Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BgCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderDefault)
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    AppTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Email",
                        placeholder = "votre@email.com",
                        leadingIcon = { Icon(Icons.Default.Email, null, tint = TextMuted) }
                    )
                    AppTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = "Nom d'utilisateur",
                        placeholder = "johndoe",
                        leadingIcon = { Icon(Icons.Default.Person, null, tint = TextMuted) }
                    )
                    AppTextField(
                        value = password,
                        onValueChange = { password = it; passwordError = null },
                        label = "Mot de passe",
                        placeholder = "••••••••",
                        isPassword = true,
                        leadingIcon = { Icon(Icons.Default.Lock, null, tint = TextMuted) }
                    )
                    AppTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; passwordError = null },
                        label = "Confirmer le mot de passe",
                        placeholder = "••••••••",
                        isPassword = true,
                        leadingIcon = { Icon(Icons.Default.Lock, null, tint = TextMuted) },
                        isError = passwordError != null,
                        errorMessage = passwordError
                    )

                    AnimatedVisibility(visible = authState is AuthState.Error) {
                        if (authState is AuthState.Error) {
                            Text(
                                (authState as AuthState.Error).message,
                                color = PriorityCritical, fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    GoldButton(
                        text = "Créer mon compte",
                        onClick = {
                            if (password != confirmPassword) { passwordError = "Les mots de passe ne correspondent pas"; return@GoldButton }
                            if (password.length < 8) { passwordError = "Minimum 8 caractères"; return@GoldButton }
                            viewModel.register(email, username, password)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        isLoading = authState is AuthState.Loading
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Déjà un compte ?", color = TextSecondary, fontSize = 14.sp)
                Spacer(Modifier.width(4.dp))
                TextButton(onClick = onNavigateToLogin) {
                    Text("Se connecter", color = Gold, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}
