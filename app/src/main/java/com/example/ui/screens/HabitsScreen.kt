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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BloomCatalogs
import com.example.data.Habit
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomEmptyState
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun HabitsScreen(
    viewModel: BloomViewModel,
    showAddDialogInitially: Boolean = false,
    onDismissInitialDialog: () -> Unit = {}
) {
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val habits = (habitsState as? UiDataState.Success)?.data ?: emptyList()
    var selectedCategory by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(showAddDialogInitially) }

    LaunchedEffect(showAddDialogInitially) {
        if (showAddDialogInitially) showAddDialog = true
    }

    val today = remember { BloomDateUtils.todayIso() }
    val last7 = remember { BloomDateUtils.lastNDates(7) }

    val filtered = remember(habits, selectedCategory) {
        if (selectedCategory == "All") habits else habits.filter { it.category == selectedCategory }
    }

    val doneToday = habits.count { today in it.completedDates }
    val dailyPct = if (habits.isEmpty()) 0f else doneToday.toFloat() / habits.size
    val weeklyCheckIns = habits.sumOf { h -> h.completedDates.count { it in last7 } }
    val weeklyPossible = (habits.size * 7).coerceAtLeast(1)
    val bestStreak = habits.maxOfOrNull { maxOf(it.longestStreak.toInt(), BloomDateUtils.computeHabitStreak(it.completedDates, it.restDates)) } ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "My Habit Garden",
                subtitle = "Flexible schedules, rest days, and gentle consistency",
                actionLabel = "+ New",
                onAction = { showAddDialog = true }
            )
        }

        // Analytics Overview Card
        item {
            BloomCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnimatedProgressRing(
                        progress = dailyPct,
                        size = 86.dp,
                        centerLabel = "${(dailyPct * 100).toInt()}%",
                        centerSubLabel = "today",
                        activeColor = MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "$doneToday of ${habits.size} tended today",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Weekly consistency: ${(weeklyCheckIns * 100 / weeklyPossible).coerceAtMost(100)}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Longest streak: $bestStreak days · Missing a day never breaks your garden.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Category Filter Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + BloomCatalogs.habitCategories).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                BloomEmptyState(
                    emoji = "🌷",
                    title = "Ready to plant something kind?",
                    message = "Create a daily or weekly habit with built-in rest days.",
                    actionLabel = "Add Habit",
                    onAction = { showAddDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { habit ->
                HabitDetailCard(
                    habit = habit,
                    today = today,
                    last7 = last7,
                    onToggleDone = { viewModel.toggleHabitToday(habit) },
                    onToggleRest = { viewModel.toggleHabitRestDay(habit) },
                    onDelete = { viewModel.deleteHabit(habit.id) }
                )
            }
        }

        item {
            BloomPrimaryButton(
                text = "Add New Habit",
                icon = Icons.Rounded.Add,
                onClick = { showAddDialog = true },
                modifier = Modifier.fillMaxWidth(),
                testTag = "add_habit_button"
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        AddHabitDialog(
            onDismiss = {
                showAddDialog = false
                onDismissInitialDialog()
            },
            onSave = { title, cat, colorHex, schedule, notes ->
                viewModel.addHabit(title, cat, colorHex, schedule, notes)
                showAddDialog = false
                onDismissInitialDialog()
            }
        )
    }
}

@Composable
private fun HabitDetailCard(
    habit: Habit,
    today: String,
    last7: List<String>,
    onToggleDone: () -> Unit,
    onToggleRest: () -> Unit,
    onDelete: () -> Unit
) {
    val doneToday = today in habit.completedDates
    val restToday = today in habit.restDates
    val accent = parseHexColor(habit.colorHex, MaterialTheme.colorScheme.primary)
    val streak = BloomDateUtils.computeHabitStreak(habit.completedDates, habit.restDates)

    BloomCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .clickable(onClick = onToggleDone),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Mark habit complete",
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(habit.title, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    SoftBloomBadge(habit.category, accent)
                    Text(
                        if (restToday) "Rest day" else "${habit.scheduleType.lowercase()} · ${streak}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onToggleRest) {
                Icon(
                    Icons.Rounded.Bedtime,
                    contentDescription = "Toggle rest day",
                    tint = if (restToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete habit",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!habit.notes.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                habit.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))
        // 7-day consistency dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            last7.forEach { d ->
                val done = d in habit.completedDates
                val rest = d in habit.restDates
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    done -> accent
                                    rest -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (done) "✿" else if (rest) "☾" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) Color.White else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        BloomDateUtils.shortDayLabel(d).take(1),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (d == today) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AddHabitDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(BloomCatalogs.habitCategories.first()) }
    var schedule by remember { mutableStateOf("DAILY") }
    var notes by remember { mutableStateOf("") }
    val paletteHexes = listOf("#B36D61", "#7E8B6E", "#7E6BB2", "#C96F8A", "#3E6F8E", "#C59B6D")
    var chosenColor by remember { mutableStateOf(paletteHexes.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Plant a new habit", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit name") },
                    placeholder = { Text("e.g. Read 10 pages before sleep") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BloomCatalogs.habitCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Text("Schedule", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DAILY", "WEEKLY", "CUSTOM").forEach { s ->
                        FilterChip(
                            selected = schedule == s,
                            onClick = { schedule = s },
                            label = { Text(s.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Text("Garden bloom color", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    paletteHexes.forEach { hex ->
                        val c = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { chosenColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (chosenColor == hex) {
                                Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Gentle note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onSave(title, category, chosenColor, schedule, notes) }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
