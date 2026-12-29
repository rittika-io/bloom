package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BloomTask
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomEmptyState
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun TasksScreen(
    viewModel: BloomViewModel,
    showAddDialogInitially: Boolean = false,
    onDismissInitialDialog: () -> Unit = {}
) {
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val tasks = (tasksState as? UiDataState.Success)?.data ?: emptyList()

    var viewMode by remember { mutableStateOf(0) } // 0 List, 1 Kanban, 2 Calendar
    var filterTab by remember { mutableStateOf("Pending") } // All, Pending, Overdue, Done
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(showAddDialogInitially) }

    LaunchedEffect(showAddDialogInitially) {
        if (showAddDialogInitially) showAdd = true
    }

    val today = remember { BloomDateUtils.todayIso() }
    val filtered = remember(tasks, filterTab, query, today) {
        tasks.filter { t ->
            val matchQuery = query.isBlank() || t.title.contains(query, true) || t.category.contains(query, true)
            val matchFilter = when (filterTab) {
                "Pending" -> !t.completed
                "Done" -> t.completed
                "Overdue" -> !t.completed && !t.dueDate.isNullOrBlank() && t.dueDate < today
                else -> true
            }
            matchQuery && matchFilter
        }.sortedWith(
            compareBy<BloomTask> { it.completed }
                .thenByDescending { TaskPriority.fromRaw(it.priority).rank }
                .thenBy { it.dueDate ?: "9999-12-31" }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Tasks",
                subtitle = "${tasks.count { !it.completed }} pending · ${tasks.count { it.completed }} done",
                actionLabel = "+ Add",
                onAction = { showAdd = true }
            )
        }

        // View Switcher (List / Board / Dates)
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("List", "Kanban", "Dates").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = viewMode == idx,
                        onClick = { viewMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3),
                        label = { Text(label) }
                    )
                }
            }
        }

        // Search & Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search tasks or categories...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Pending", "All", "Overdue", "Done").forEach { tab ->
                        FilterChip(
                            selected = filterTab == tab,
                            onClick = { filterTab = tab },
                            label = { Text(tab) }
                        )
                    }
                }
            }
        }

        when (viewMode) {
            0 -> {
                if (filtered.isEmpty()) {
                    item {
                        BloomEmptyState(
                            emoji = "🕊️",
                            title = "Nothing waiting here",
                            message = "Add a task or tap “Help me start” on any existing task to take a 5-minute step.",
                            actionLabel = "Add Task",
                            onAction = { showAdd = true }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { task ->
                        TaskItemCard(
                            task = task,
                            onToggle = { viewModel.toggleTaskComplete(task) },
                            onHelpStart = { viewModel.openFiveMinStart(task) },
                            onToggleSubtask = { i -> viewModel.toggleTaskSubtask(task, i) },
                            onPostpone = { viewModel.rescheduleTaskTomorrow(task) },
                            onDuplicate = { viewModel.duplicateTask(task) },
                            onDelete = { viewModel.deleteTask(task.id) }
                        )
                    }
                }
            }

            1 -> {
                // Kanban Columns stacked cleanly for mobile scrolling
                TaskStatus.entries.forEach { status ->
                    val colTasks = tasks.filter { TaskStatus.fromRaw(it.status) == status }
                    item(key = "kanban_${status.name}") {
                        BloomCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(status.label, style = MaterialTheme.typography.titleMedium)
                                SoftBloomBadge("${colTasks.size}")
                            }
                            Spacer(Modifier.height(10.dp))
                            if (colTasks.isEmpty()) {
                                Text(
                                    "Empty column",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                colTasks.forEach { t ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(t.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                                Text("${t.priority} · ${t.estimatedMinutes}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            val nextStatus = when (status) {
                                                TaskStatus.TODO -> TaskStatus.IN_PROGRESS
                                                TaskStatus.IN_PROGRESS -> TaskStatus.DONE
                                                TaskStatus.DONE -> TaskStatus.TODO
                                            }
                                            TextButton(onClick = { viewModel.updateTaskStatus(t, nextStatus) }) {
                                                Text(
                                                    when (nextStatus) {
                                                        TaskStatus.IN_PROGRESS -> "Start"
                                                        TaskStatus.DONE -> "Done"
                                                        TaskStatus.TODO -> "Reopen"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val grouped = filtered.groupBy { it.dueDate?.takeIf { d -> d.isNotBlank() } ?: "Unscheduled" }
                    .toSortedMap()
                if (grouped.isEmpty()) {
                    item {
                        BloomEmptyState("📅", "No dated tasks yet", "Assign due dates when creating tasks to see your timeline.")
                    }
                } else {
                    grouped.forEach { (dateKey, dayTasks) ->
                        item(key = "date_$dateKey") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    if (dateKey == "Unscheduled") "Unscheduled" else BloomDateUtils.shortMonthDay(dateKey),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                dayTasks.forEach { task ->
                                    TaskItemCard(
                                        task = task,
                                        onToggle = { viewModel.toggleTaskComplete(task) },
                                        onHelpStart = { viewModel.openFiveMinStart(task) },
                                        onToggleSubtask = { i -> viewModel.toggleTaskSubtask(task, i) },
                                        onPostpone = { viewModel.rescheduleTaskTomorrow(task) },
                                        onDuplicate = { viewModel.duplicateTask(task) },
                                        onDelete = { viewModel.deleteTask(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BloomPrimaryButton(
                text = "New Task",
                icon = Icons.Rounded.Add,
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth(),
                testTag = "add_task_button"
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAdd) {
        AddTaskDialog(
            onDismiss = {
                showAdd = false
                onDismissInitialDialog()
            },
            onSave = { title, cat, prio, due, mins, desc, subs ->
                viewModel.addTask(
                    title = title,
                    category = cat,
                    priority = prio,
                    dueDate = due,
                    estimatedMinutes = mins,
                    description = desc,
                    subtasks = subs
                )
                showAdd = false
                onDismissInitialDialog()
            }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: BloomTask,
    onToggle: () -> Unit,
    onHelpStart: () -> Unit,
    onToggleSubtask: (Int) -> Unit,
    onPostpone: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val prio = TaskPriority.fromRaw(task.priority)
    val prioColor = when (prio) {
        TaskPriority.URGENT -> MaterialTheme.colorScheme.error
        TaskPriority.HIGH -> MaterialTheme.colorScheme.primary
        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondary
        TaskPriority.LOW -> MaterialTheme.colorScheme.tertiary
    }
    BloomCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            IconButton(onClick = onToggle) {
                Icon(
                    if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Complete task",
                    tint = if (task.completed) MaterialTheme.colorScheme.secondary else prioColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                    )
                )
                if (!task.description.isNullOrBlank()) {
                    Text(
                        task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    SoftBloomBadge(prio.label, prioColor)
                    SoftBloomBadge(task.category, MaterialTheme.colorScheme.secondary)
                    SoftBloomBadge("${task.estimatedMinutes} min", MaterialTheme.colorScheme.tertiary)
                    if (!task.dueDate.isNullOrBlank()) {
                        SoftBloomBadge(BloomDateUtils.shortMonthDay(task.dueDate), MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (task.subtasks.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            task.subtasks.forEachIndexed { idx, raw ->
                val done = raw.startsWith("1|")
                val label = raw.substringAfter("|", raw)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleSubtask(idx) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Toggle subtask",
                        tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                        )
                    )
                }
            }
        }

        if (!task.tinyFirstStep.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "✨ First step: ${task.tinyFirstStep}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onHelpStart)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Help me start", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Row {
                IconButton(onClick = onPostpone) {
                    Icon(Icons.Rounded.Schedule, contentDescription = "Move to tomorrow", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate task", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, TaskPriority, String?, Int, String?, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Academics") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var dueDate by remember { mutableStateOf(BloomDateUtils.todayIso()) }
    var minsText by remember { mutableStateOf("25") }
    var description by remember { mutableStateOf("") }
    var subtasksRaw by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a new task", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task title") },
                    placeholder = { Text("e.g. Study Discrete Mathematics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Academics", "Coding", "Personal", "Health", "Project", "Errands").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtasksRaw,
                    onValueChange = { subtasksRaw = it },
                    label = { Text("Subtasks (one per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) {
                    val mins = minsText.toIntOrNull()?.coerceIn(1, 600) ?: 25
                    val subs = subtasksRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
                    onSave(title, category, priority, dueDate.takeIf { it.isNotBlank() }, mins, description, subs)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
