package com.example.taskproject.ui.screens.admin

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.AdminUser
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import com.example.taskproject.viewmodel.AdminViewModel

@Composable
fun AdminScreen(viewModel: AdminViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadUsers() }

    val filteredUsers = uiState.users.filter { user ->
        searchQuery.isEmpty() ||
        user.username.contains(searchQuery, ignoreCase = true) ||
        user.email.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Administration", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier.background(Gold.copy(alpha = 0.15f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp)
            ) { Text("${uiState.users.size} utilisateurs", fontSize = 12.sp, color = Gold) }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Rechercher un utilisateur…", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = TextMuted) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                { IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null, tint = TextMuted) } }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold, unfocusedBorderColor = BorderDefault,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                cursorColor = Gold
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(8.dp))

        uiState.successMessage?.let { msg ->
            Text(msg, color = StatusDone, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
        }
        uiState.error?.let { err ->
            Text(err, color = PriorityCritical, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
        }

        if (uiState.isLoading) {
            LoadingIndicator()
        } else if (filteredUsers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucun utilisateur trouvé", color = TextMuted, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredUsers, key = { it.id }) { user ->
                    AdminUserCard(
                        user = user,
                        onToggleAdmin = { viewModel.toggleAdmin(user.id, !user.isAdmin) },
                        onDelete = { viewModel.deleteUser(user.id) }
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
fun AdminUserCard(
    user: AdminUser,
    onToggleAdmin: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = BgCard,
            title = { Text("Supprimer l'utilisateur", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Supprimer ${user.username} ? Cette action est irréversible.", color = TextSecondary) },
            confirmButton = {
                Button(onClick = { showDeleteConfirm = false; onDelete() }, colors = ButtonDefaults.buttonColors(containerColor = PriorityCritical)) {
                    Text("Supprimer")
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Annuler", color = TextSecondary) } }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier.size(44.dp).background(GoldMuted, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(user.username.firstOrNull()?.uppercaseChar()?.toString() ?: "?", fontSize = 18.sp, color = Gold, fontWeight = FontWeight.Bold)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(user.username, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    if (user.isAdmin) {
                        Box(modifier = Modifier.background(Gold.copy(alpha = 0.15f), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp)) {
                            Text("Admin", fontSize = 10.sp, color = Gold)
                        }
                    }
                }
                Text(user.email, fontSize = 12.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${user.ownedProjectsCount} projets", fontSize = 11.sp, color = TextMuted)
                    Text("${user.createdTicketsCount} tickets", fontSize = 11.sp, color = TextMuted)
                    Text("Inscrit ${DateUtils.formatRelative(user.createdAt)}", fontSize = 11.sp, color = TextMuted)
                }
            }

            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.MoreVert, null, tint = TextMuted, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(BgElevated)) {
                    DropdownMenuItem(
                        text = { Text(if (user.isAdmin) "Retirer admin" else "Rendre admin", color = TextPrimary) },
                        onClick = { showMenu = false; onToggleAdmin() },
                        leadingIcon = { Icon(if (user.isAdmin) Icons.Default.PersonOff else Icons.Default.AdminPanelSettings, null, tint = Gold) }
                    )
                    DropdownMenuItem(
                        text = { Text("Supprimer", color = PriorityCritical) },
                        onClick = { showMenu = false; showDeleteConfirm = true },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = PriorityCritical) }
                    )
                }
            }
        }
    }
}
