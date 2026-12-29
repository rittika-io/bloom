package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BloomCatalogs
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomEmptyState
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(viewModel: BloomViewModel) {
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val events = (eventsState as? UiDataState.Success)?.data ?: emptyList()
    val tasks = (tasksState as? UiDataState.Success)?.data ?: emptyList()

    var viewMode by remember { mutableStateOf(0) } // 0 Monthly, 1 Weekly, 2 Daily
    var selectedDate by remember { mutableStateOf(BloomDateUtils.todayIso()) }
    var showAdd by remember { mutableStateOf(false) }

    val cal = remember { Calendar.getInstance() }
    val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = remember {
        val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        c.get(Calendar.DAY_OF_WEEK) - 1
    }

    val dayEvents = events.filter { it.date == selectedDate }
    val dayTasks = tasks.filter { it.dueDate == selectedDate }
    val overdueTasks = tasks.filter { !it.completed && !it.dueDate.isNullOrBlank() && it.dueDate < BloomDateUtils.todayIso() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Calendar & Planner",
                subtitle = monthTitle,
                actionLabel = "+ Event",
                onAction = { showAdd = true }
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Month", "Week", "Day").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = viewMode == idx,
                        onClick = { viewMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3),
                        label = { Text(label) }
                    )
                }
            }
        }

        if (viewMode == 0) {
            item {
                BloomCard(contentPadding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val cells = firstDayOffset + daysInMonth
                    val rows = (cells + 6) / 7
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0..6) {
                                val index = r * 7 + c
                                val dayNum = index - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNum)
                                    val isSel = iso == selectedDate
                                    val hasMarker = events.any { it.date == iso } || tasks.any { it.dueDate == iso }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable { selectedDate = iso },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                "$dayNum",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (iso == BloomDateUtils.todayIso()) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasMarker) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        } else if (viewMode == 1) {
            item {
                val weekDates = BloomDateUtils.lastNDates(7).drop(0).let {
                    (0..6).map { BloomDateUtils.offsetDateIso(it) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    weekDates.forEach { d ->
                        val sel = d == selectedDate
                        BloomCard(
                            modifier = Modifier.size(width = 76.dp, height = 84.dp),
                            containerColor = if (sel) MaterialTheme.colorScheme.primary else null,
                            contentPadding = 10.dp,
                            onClick = { selectedDate = d }
                        ) {
                            Text(
                                BloomDateUtils.shortDayLabel(d),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                d.takeLast(2),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            val count = events.count { it.date == d } + tasks.count { it.dueDate == d }
                            if (count > 0) {
                                Text(
                                    "$count item",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Agenda
        item {
            BloomSectionHeader(
                title = BloomDateUtils.shortMonthDay(selectedDate),
                subtitle = "${dayEvents.size} events · ${dayTasks.size} linked tasks"
            )
        }

        if (dayEvents.isEmpty() && dayTasks.isEmpty()) {
            item {
                BloomEmptyState(
                    emoji = "📖",
                    title = "An open page",
                    message = "Add classes, exams, assignments, labs, or personal plans for this day.",
                    actionLabel = "Add Event",
                    onAction = { showAdd = true }
                )
            }
        } else {
            items(dayEvents, key = { it.id }) { ev ->
                val c = parseHexColor(ev.colorHex, MaterialTheme.colorScheme.primary)
                BloomCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp, 40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(c)
                        )
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${ev.category} · ${ev.startTime ?: "All day"}${ev.location?.let { " · $it" }.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (ev.recurring) SoftBloomBadge("Recurring", c)
                        IconButton(onClick = { viewModel.deleteEvent(ev.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete event")
                        }
                    }
                }
            }
            items(dayTasks, key = { "task_${it.id}" }) { t ->
                BloomCard(contentPadding = 14.dp, onClick = { viewModel.toggleTaskComplete(t) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, style = MaterialTheme.typography.titleSmall)
                            Text("Task · ${t.estimatedMinutes} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SoftBloomBadge(if (t.completed) "Done" else "Due", MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        if (overdueTasks.isNotEmpty()) {
            item {
                BloomCard(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)) {
                    Text("Gently overdue (${overdueTasks.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(4.dp))
                    overdueTasks.take(3).forEach { t ->
                        Text("• ${t.title} (${BloomDateUtils.shortMonthDay(t.dueDate)})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            BloomPrimaryButton(
                text = "Add Calendar Event",
                icon = Icons.Rounded.Add,
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAdd) {
        AddEventDialog(
            initialDate = selectedDate,
            onDismiss = { showAdd = false },
            onSave = { title, cat, date, time, loc, color, rec ->
                viewModel.addEvent(title, cat, date, time, loc, color, rec)
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddEventDialog(
    initialDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?, String?, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("EXAM") }
    var date by remember { mutableStateOf(initialDate) }
    var time by remember { mutableStateOf("09:00") }
    var location by remember { mutableStateOf("") }
    var recurring by remember { mutableStateOf(false) }
    val colorForCat = when (category) {
        "EXAM", "VIVA" -> "#BA4949"
        "ASSIGNMENT", "PROJECT" -> "#B36D61"
        "LAB" -> "#3E6F8E"
        "CLASS" -> "#7E8B6E"
        else -> "#7E6BB2"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Academic / Personal Event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BloomCatalogs.eventCategories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Recurring event", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = recurring, onCheckedChange = { recurring = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(title, category, date, time, location, colorForCat, recurring)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
