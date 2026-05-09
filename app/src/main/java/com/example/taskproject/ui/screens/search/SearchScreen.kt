package com.example.taskproject.ui.screens.search

import androidx.compose.foundation.*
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.viewmodel.SearchViewModel

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    userId: String,
    onTicketClick: (String, String) -> Unit,
    onProjectClick: (String) -> Unit
) {
    val results by viewModel.results.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {
        // Search bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it; viewModel.search(it, userId) },
            placeholder = { Text("Rechercher tickets, projets…", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = if (query.isNotEmpty()) Gold else TextMuted) },
            trailingIcon = if (query.isNotEmpty()) {
                { IconButton(onClick = { query = ""; viewModel.clearResults() }) { Icon(Icons.Default.Clear, null, tint = TextMuted) } }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold, unfocusedBorderColor = BorderDefault,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, cursorColor = Gold
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp).focusRequester(focusRequester)
        )

        when {
            isLoading -> LoadingIndicator()

            query.isBlank() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Search, null, tint = TextMuted, modifier = Modifier.size(48.dp))
                        Text("Tapez pour rechercher", fontSize = 14.sp, color = TextMuted)
                    }
                }
            }

            results == null || (results!!.tickets.isEmpty() && results!!.projects.isEmpty()) -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(icon = Icons.Default.SearchOff, title = "Aucun résultat", subtitle = "Essayez d'autres mots-clés")
                }
            }

            else -> {
                val r = results!!
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (r.tickets.isNotEmpty()) {
                        item {
                            Text("Tickets (${r.tickets.size})", fontSize = 13.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
                        }
                        items(r.tickets, key = { "t-${it.id}" }) { ticket ->
                            SearchTicketItem(ticket = ticket, onClick = { onTicketClick(ticket.projectId, ticket.id) })
                        }
                    }

                    if (r.projects.isNotEmpty()) {
                        item {
                            Text("Projets (${r.projects.size})", fontSize = 13.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
                        }
                        items(r.projects, key = { "p-${it.id}" }) { project ->
                            SearchProjectItem(project = project, onClick = { onProjectClick(project.id) })
                        }
                    }

                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun SearchTicketItem(ticket: SearchTicket, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(3.dp).height(36.dp).background(priorityColor(ticket.priority), RoundedCornerShape(2.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(ticket.title, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(ticket.projectName, fontSize = 11.sp, color = Gold)
                    Text("•", fontSize = 11.sp, color = TextMuted)
                    StatusBadge(ticket.status)
                    PriorityBadge(ticket.priority)
                }
            }
            Icon(Icons.Default.ChevronRight, null, tint = TextMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun SearchProjectItem(project: SearchProject, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(BgElevated, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.FolderOpen, null, tint = Gold, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(project.name, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                Text("${project.ticketCount} ticket(s)", fontSize = 12.sp, color = TextMuted)
            }
            Icon(Icons.Default.ChevronRight, null, tint = TextMuted, modifier = Modifier.size(16.dp))
        }
    }
}
