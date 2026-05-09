package com.example.taskproject.ui.screens.projects

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.Project
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import com.example.taskproject.viewmodel.ProjectViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
    viewModel: ProjectViewModel,
    userId: String,
    onProjectClick: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }

    LaunchedEffect(userId) { viewModel.loadProjects(userId) }

    val activeProjects = uiState.projects.filter { !it.isArchived }
    val archivedProjects = uiState.projects.filter { it.isArchived }

    Scaffold(
        containerColor = BgBase,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = Gold,
                contentColor = BgBase
            ) { Icon(Icons.Default.Add, contentDescription = "Nouveau projet") }
        }
    ) { padding ->
        if (uiState.isLoading) {
            LoadingIndicator(Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column {
                        Text("Mes Projets", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("${activeProjects.size} projet(s) actif(s)", fontSize = 13.sp, color = TextSecondary)
                        Spacer(Modifier.height(16.dp))
                    }
                }

                if (activeProjects.isEmpty() && archivedProjects.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Default.FolderOpen,
                            title = "Aucun projet",
                            subtitle = "Créez votre premier projet",
                            action = { GoldButton("Créer un projet", onClick = { showCreateDialog = true }, icon = Icons.Default.Add) }
                        )
                    }
                }

                items(activeProjects, key = { it.id }) { project ->
                    AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
                        ProjectCard(
                            project = project,
                            onClick = { onProjectClick(project.id) },
                            onArchive = { viewModel.updateProject(project.id, isArchived = true) },
                            onDelete = { viewModel.deleteProject(project.id, userId) }
                        )
                    }
                }

                if (archivedProjects.isNotEmpty()) {
                    item {
                        TextButton(onClick = { showArchived = !showArchived }) {
                            Icon(
                                if (showArchived) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                null, tint = TextMuted, modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Archivés (${archivedProjects.size})", color = TextMuted, fontSize = 13.sp)
                        }
                    }

                    if (showArchived) {
                        items(archivedProjects, key = { it.id }) { project ->
                            ProjectCard(
                                project = project,
                                onClick = { onProjectClick(project.id) },
                                onUnarchive = { viewModel.updateProject(project.id, isArchived = false) },
                                onDelete = { viewModel.deleteProject(project.id, userId) },
                                isArchived = true
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, color ->
                viewModel.createProject(name, desc, color, userId)
                showCreateDialog = false
            }
        )
    }
}

@Composable
fun ProjectCard(
    project: Project,
    onClick: () -> Unit,
    onArchive: (() -> Unit)? = null,
    onUnarchive: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    isArchived: Boolean = false
) {
    var showMenu by remember { mutableStateOf(false) }
    val projectColor = try { Color(android.graphics.Color.parseColor(project.color)) } catch (e: Exception) { Gold }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderDefault)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(14.dp).background(projectColor, RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(10.dp))
                Text(project.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, modifier = Modifier.weight(1f))
                if (isArchived) {
                    Box(
                        modifier = Modifier.background(TextMuted.copy(alpha = 0.15f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                    ) { Text("Archivé", fontSize = 10.sp, color = TextMuted) }
                }
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.MoreVert, null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(BgElevated)
                    ) {
                        if (isArchived) {
                            DropdownMenuItem(
                                text = { Text("Désarchiver", color = TextPrimary) },
                                onClick = { showMenu = false; onUnarchive?.invoke() },
                                leadingIcon = { Icon(Icons.Default.Unarchive, null, tint = TextSecondary) }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Archiver", color = TextPrimary) },
                                onClick = { showMenu = false; onArchive?.invoke() },
                                leadingIcon = { Icon(Icons.Default.Archive, null, tint = TextSecondary) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Supprimer", color = PriorityCritical) },
                            onClick = { showMenu = false; onDelete?.invoke() },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = PriorityCritical) }
                        )
                    }
                }
            }

            if (!project.description.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(project.description, fontSize = 13.sp, color = TextSecondary, maxLines = 2)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.ConfirmationNumber, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                    Text("${project.ticketCount} ticket(s)", fontSize = 12.sp, color = TextMuted)
                }
                project.owner?.let { owner ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        UserAvatar(owner.username, owner.avatar, size = 16)
                        Text(owner.username, fontSize = 12.sp, color = TextMuted)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(DateUtils.formatDate(project.updatedAt), fontSize = 11.sp, color = TextMuted)
            }
        }
    }
}

@Composable
fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String?, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("#c9a84c") }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = { Text("Nouveau projet", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AppTextField(
                    value = name,
                    onValueChange = { name = it; nameError = null },
                    label = "Nom *",
                    isError = nameError != null,
                    errorMessage = nameError
                )
                AppTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description",
                    singleLine = false,
                    maxLines = 3
                )
                Column {
                    Text("Couleur", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    ColorPicker(selected = color, onSelect = { color = it })
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = "Créer",
                onClick = {
                    if (name.isBlank()) { nameError = "Nom requis"; return@GoldButton }
                    onCreate(name.trim(), description.ifBlank { null }, color)
                },
                icon = Icons.Default.Add
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = TextSecondary) }
        }
    )
}
