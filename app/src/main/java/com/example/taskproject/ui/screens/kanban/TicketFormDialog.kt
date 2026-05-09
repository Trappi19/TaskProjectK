package com.example.taskproject.ui.screens.kanban

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import java.util.Calendar

data class TicketFormData(
    val title: String,
    val description: String?,
    val status: TicketStatus,
    val priority: Priority,
    val color: String?,
    val dueDate: Long?,
    val recurrence: Recurrence,
    val assigneeId: String?,
    val columnId: String?,
    val labelIds: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketFormDialog(
    columns: List<Column>,
    members: List<ProjectMember>,
    defaultColumnId: String,
    initialData: Ticket?,
    onDismiss: () -> Unit,
    onSubmit: (TicketFormData) -> Unit
) {
    var title by remember { mutableStateOf(initialData?.title ?: "") }
    var description by remember { mutableStateOf(initialData?.description ?: "") }
    var status by remember { mutableStateOf(initialData?.status ?: TicketStatus.BACKLOG) }
    var priority by remember { mutableStateOf(initialData?.priority ?: Priority.MEDIUM) }
    var color by remember { mutableStateOf(initialData?.color ?: "") }
    var dueDate by remember { mutableStateOf(initialData?.dueDate) }
    var recurrence by remember { mutableStateOf(initialData?.recurrence ?: Recurrence.NONE) }
    var assigneeId by remember { mutableStateOf(initialData?.assigneeId) }
    var columnId by remember { mutableStateOf(initialData?.columnId ?: defaultColumnId) }
    var selectedLabelIds by remember { mutableStateOf(initialData?.labels?.map { it.id }?.toSet() ?: emptySet<String>()) }
    var titleError by remember { mutableStateOf<String?>(null) }

    val isEdit = initialData != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.9f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = BgCard),
            border = BorderStroke(1.dp, BorderDefault)
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isEdit) "Modifier le ticket" else "Nouveau ticket",
                        color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, null, tint = TextMuted) }
                }

                HorizontalDivider(color = BorderDefault)

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Titre
                    AppTextField(
                        value = title,
                        onValueChange = { title = it; titleError = null },
                        label = "Titre *",
                        isError = titleError != null,
                        errorMessage = titleError
                    )

                    // Description
                    AppTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = "Description",
                        singleLine = false,
                        maxLines = 4
                    )

                    // Statut + Priorité (row)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            SectionHeader("Statut")
                            EnumDropdown(
                                selected = status,
                                options = TicketStatus.values().toList(),
                                label = { statusLabel(it) },
                                color = { statusColor(it) },
                                onSelect = { status = it }
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            SectionHeader("Priorité")
                            EnumDropdown(
                                selected = priority,
                                options = Priority.values().toList(),
                                label = { priorityLabel(it) },
                                color = { priorityColor(it) },
                                onSelect = { priority = it }
                            )
                        }
                    }

                    // Colonne
                    if (columns.isNotEmpty()) {
                        Column {
                            SectionHeader("Colonne")
                            var expanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                                OutlinedTextField(
                                    value = columns.find { it.id == columnId }?.name ?: "Aucune",
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Gold, unfocusedBorderColor = BorderDefault,
                                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(BgElevated)) {
                                    columns.forEach { col ->
                                        DropdownMenuItem(
                                            text = { Text(col.name, color = TextPrimary) },
                                            onClick = { columnId = col.id; expanded = false }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Assigné
                    if (members.isNotEmpty()) {
                        Column {
                            SectionHeader("Assigné à")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // None
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (assigneeId == null) GoldMuted else BgElevated)
                                        .border(1.dp, if (assigneeId == null) Gold else BorderDefault, CircleShape)
                                        .clickable { assigneeId = null },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PersonOff, null, tint = if (assigneeId == null) Gold else TextMuted, modifier = Modifier.size(18.dp))
                                }
                                members.forEach { member ->
                                    val user = member.user ?: return@forEach
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (assigneeId == user.id) GoldMuted else BgElevated)
                                            .border(1.dp, if (assigneeId == user.id) Gold else BorderDefault, CircleShape)
                                            .clickable { assigneeId = if (assigneeId == user.id) null else user.id },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(user.username.firstOrNull()?.uppercaseChar()?.toString() ?: "?", color = if (assigneeId == user.id) Gold else TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Récurrence
                    Column {
                        SectionHeader("Récurrence")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Recurrence.values().forEach { rec ->
                                FilterChip(
                                    selected = recurrence == rec,
                                    onClick = { recurrence = rec },
                                    label = { Text(recurrenceLabel(rec), fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldMuted,
                                        selectedLabelColor = Gold
                                    )
                                )
                            }
                        }
                    }

                    // Couleur
                    Column {
                        SectionHeader("Couleur du ticket (optionnel)")
                        ColorPicker(selected = color, onSelect = { color = if (color == it) "" else it })
                    }
                }

                HorizontalDivider(color = BorderDefault)

                // Footer actions
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) { Text("Annuler", color = TextSecondary) }
                    GoldButton(
                        text = if (isEdit) "Sauvegarder" else "Créer",
                        onClick = {
                            if (title.isBlank()) { titleError = "Titre requis"; return@GoldButton }
                            onSubmit(TicketFormData(
                                title = title.trim(),
                                description = description.ifBlank { null },
                                status = status, priority = priority,
                                color = color.ifBlank { null },
                                dueDate = dueDate, recurrence = recurrence,
                                assigneeId = assigneeId, columnId = columnId.ifBlank { null },
                                labelIds = selectedLabelIds.toList()
                            ))
                        },
                        icon = if (isEdit) Icons.Default.Save else Icons.Default.Add
                    )
                }
            }
        }
    }
}

private fun recurrenceLabel(rec: Recurrence) = when (rec) {
    Recurrence.NONE -> "Aucune"
    Recurrence.DAILY -> "Quotidien"
    Recurrence.WEEKLY -> "Hebdo"
    Recurrence.MONTHLY -> "Mensuel"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> EnumDropdown(
    selected: T,
    options: List<T>,
    label: (T) -> String,
    color: (T) -> Color,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label(selected),
            onValueChange = {},
            readOnly = true,
            leadingIcon = { Box(modifier = Modifier.size(10.dp).background(color(selected), RoundedCornerShape(2.dp))) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold, unfocusedBorderColor = BorderDefault,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(BgElevated)) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(8.dp).background(color(option), RoundedCornerShape(2.dp)))
                            Text(label(option), color = TextPrimary)
                        }
                    },
                    onClick = { onSelect(option); expanded = false }
                )
            }
        }
    }
}
