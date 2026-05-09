package com.example.taskproject.ui.screens.calendar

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskproject.data.model.*
import com.example.taskproject.ui.components.*
import com.example.taskproject.ui.theme.*
import com.example.taskproject.util.DateUtils
import com.example.taskproject.viewmodel.KanbanViewModel
import java.util.Calendar

@Composable
fun CalendarScreen(
    viewModel: KanbanViewModel,
    projectId: String
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(projectId) { viewModel.loadData(projectId) }

    val allTickets = uiState.tickets

    // Build a map of dayKey -> list of tickets with dueDate
    val ticketsByDay = remember(allTickets) {
        allTickets
            .filter { it.dueDate != null }
            .groupBy { DateUtils.calendarKey(it.dueDate!!) }
    }

    var currentMonth by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedDay by remember { mutableStateOf<String?>(null) }

    val selectedTickets = remember(selectedDay, ticketsByDay) {
        selectedDay?.let { ticketsByDay[it] } ?: emptyList()
    }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {
        // Month navigation
        MonthHeader(
            calendar = currentMonth,
            onPrev = {
                val c = currentMonth.clone() as Calendar
                c.add(Calendar.MONTH, -1)
                currentMonth = c
                selectedDay = null
            },
            onNext = {
                val c = currentMonth.clone() as Calendar
                c.add(Calendar.MONTH, 1)
                currentMonth = c
                selectedDay = null
            }
        )

        // Calendar grid
        CalendarGrid(
            calendar = currentMonth,
            ticketsByDay = ticketsByDay,
            selectedDay = selectedDay,
            onDayClick = { key -> selectedDay = if (selectedDay == key) null else key }
        )

        HorizontalDivider(color = BorderDefault)

        // Day detail
        if (selectedTickets.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("${selectedTickets.size} ticket(s) ce jour", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                items(selectedTickets) { ticket ->
                    CalendarTicketItem(ticket)
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        } else if (selectedDay != null) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Aucun ticket pour ce jour", fontSize = 14.sp, color = TextMuted)
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.CalendarToday, null, tint = TextMuted, modifier = Modifier.size(40.dp))
                    Text("Sélectionnez un jour pour voir les tickets", fontSize = 13.sp, color = TextMuted, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun MonthHeader(calendar: Calendar, onPrev: () -> Unit, onNext: () -> Unit) {
    val monthNames = listOf("Janvier","Février","Mars","Avril","Mai","Juin","Juillet","Août","Septembre","Octobre","Novembre","Décembre")
    val month = monthNames[calendar.get(Calendar.MONTH)]
    val year = calendar.get(Calendar.YEAR)

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev) { Icon(Icons.Default.ChevronLeft, null, tint = TextPrimary) }
        Text(
            "$month $year",
            fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary,
            modifier = Modifier.weight(1f), textAlign = TextAlign.Center
        )
        IconButton(onClick = onNext) { Icon(Icons.Default.ChevronRight, null, tint = TextPrimary) }
    }
}

@Composable
fun CalendarGrid(
    calendar: Calendar,
    ticketsByDay: Map<String, List<Ticket>>,
    selectedDay: String?,
    onDayClick: (String) -> Unit
) {
    val dayHeaders = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")

    val cal = calendar.clone() as Calendar
    cal.set(Calendar.DAY_OF_MONTH, 1)
    // Monday=1, so offset: MON=0 TUE=1 ... SUN=6
    val firstDayOfWeek = ((cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)

    val today = Calendar.getInstance()

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        // Headers
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { d ->
                Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(4.dp))

        val totalCells = firstDayOfWeek + daysInMonth
        val rows = (totalCells + 6) / 7

        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val day = cellIndex - firstDayOfWeek + 1
                    if (day < 1 || day > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(44.dp))
                    } else {
                        val c = Calendar.getInstance()
                        c.set(year, month, day, 0, 0, 0)
                        c.set(Calendar.MILLISECOND, 0)
                        val key = DateUtils.calendarKey(c.timeInMillis)
                        val hasTickets = ticketsByDay.containsKey(key)
                        val isToday = today.get(Calendar.YEAR) == year && today.get(Calendar.MONTH) == month && today.get(Calendar.DAY_OF_MONTH) == day
                        val isSelected = selectedDay == key

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> Gold.copy(alpha = 0.3f)
                                        isToday -> BgElevated
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isToday) 1.dp else 0.dp,
                                    color = if (isToday) Gold else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onDayClick(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    day.toString(),
                                    fontSize = 13.sp,
                                    color = if (isSelected) Gold else if (isToday) Gold else TextPrimary,
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (hasTickets) {
                                    val ticketCount = ticketsByDay[key]?.size ?: 0
                                    Box(
                                        modifier = Modifier.size(5.dp).background(
                                            if (isSelected) Gold else PriorityHigh, CircleShape
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun CalendarTicketItem(ticket: Ticket) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = BorderStroke(1.dp, BorderDefault)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(3.dp).height(40.dp).background(priorityColor(ticket.priority), RoundedCornerShape(2.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(ticket.title, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(ticket.status)
                    PriorityBadge(ticket.priority)
                }
            }
            ticket.assignee?.let { UserAvatar(it.username, it.avatar, size = 28) }
        }
    }
}
