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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Desk
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BloomCatalogs
import com.example.data.BloomTask
import com.example.data.MoodType
import com.example.data.TaskPriority
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomEmptyState
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.BloomStatTile
import com.example.ui.components.SoftBloomBadge
import com.example.ui.navigation.BloomRoute
import com.example.ui.theme.LocalBloomStyle
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun HomeScreen(
    viewModel: BloomViewModel,
    onNavigate: (BloomRoute) -> Unit,
    onOpenQuickAddTask: () -> Unit,
    onOpenQuickAddHabit: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val journalState by viewModel.journalState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiDataState.Success)?.data
    val habits = (habitsState as? UiDataState.Success)?.data ?: emptyList()
    val tasks = (tasksState as? UiDataState.Success)?.data ?: emptyList()
    val events = (eventsState as? UiDataState.Success)?.data ?: emptyList()
    val sessions = (sessionsState as? UiDataState.Success)?.data ?: emptyList()
    val journal = (journalState as? UiDataState.Success)?.data ?: emptyList()

    val today = remember { BloomDateUtils.todayIso() }
    val motivation = remember(today) {
        val idx = (today.hashCode().let { if (it < 0) -it else it }) % BloomCatalogs.motivations.size
        BloomCatalogs.motivations[idx]
    }

    val completedTasks = tasks.count { it.completed }
    val pendingTasks = tasks.count { !it.completed }
    val habitsDoneToday = habits.count { today in it.completedDates }
    val focusMinutesToday = sessions.filter { it.date == today }.sumOf { it.durationMinutes }
    val bestStreak = habits.maxOfOrNull { BloomDateUtils.computeHabitStreak(it.completedDates, it.restDates) } ?: 0

    val totalUnits = (habits.size + tasks.size).coerceAtLeast(1)
    val doneUnits = habitsDoneToday + completedTasks
    val completionPct = (doneUnits.toFloat() / totalUnits.toFloat()).coerceIn(0f, 1f)

    val topPriorities = remember(tasks) {
        tasks.filter { !it.completed }
            .sortedWith(
                compareByDescending<BloomTask> { TaskPriority.fromRaw(it.priority).rank }
                    .thenBy { it.dueDate ?: "9999-12-31" }
            )
            .take(3)
    }

    val upcomingEvents = remember(events, today) {
        events.filter { it.date >= today }.sortedBy { it.date }.take(3)
    }

    val todayMood = journal.firstOrNull { it.date == today }?.let { MoodType.fromRaw(it.mood) }
    val style = LocalBloomStyle.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
    ) {
        // Editorial Welcome Hero
        item {
            BloomCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                contentPadding = 22.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            BloomDateUtils.prettyToday().uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            BloomDateUtils.currentGreeting(profile?.displayName ?: "Friend"),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            profile?.dailyIntention?.ifBlank { motivation } ?: motivation,
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    AnimatedProgressRing(
                        progress = completionPct,
                        size = 82.dp,
                        strokeWidth = 7.dp,
                        centerLabel = "${(completionPct * 100).toInt()}%",
                        centerSubLabel = "today",
                        activeColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                    )
                }

                Spacer(Modifier.height(16.dp))
                // Signature "I'm overwhelmed" calming button
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.openOverwhelm() }
                        .testTag("im_overwhelmed_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surface,
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.SelfImprovement,
                                contentDescription = "I'm overwhelmed reset",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "I’m overwhelmed",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Brain dump → one calm 5-minute step",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Daily Stats Bento Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BloomStatTile(
                        label = "Tasks done",
                        value = "$completedTasks / ${completedTasks + pendingTasks}",
                        icon = Icons.Rounded.CheckCircle,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    BloomStatTile(
                        label = "Habits",
                        value = "$habitsDoneToday / ${habits.size}",
                        icon = Icons.Rounded.Spa,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BloomStatTile(
                        label = "Focus today",
                        value = "${focusMinutesToday}m",
                        icon = Icons.Rounded.Timer,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    BloomStatTile(
                        label = "Points · Streak",
                        value = "${profile?.points ?: 0} · ${bestStreak}d",
                        icon = Icons.Rounded.Star,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BloomSectionHeader(title = "Quick actions")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill("Add task", Icons.Rounded.AddTask) { onOpenQuickAddTask() }
                    QuickActionPill("Add habit", Icons.Rounded.LocalFlorist) { onOpenQuickAddHabit() }
                    QuickActionPill("Focus", Icons.Rounded.Timer) { onNavigate(BloomRoute.FOCUS) }
                    QuickActionPill("Study deck", Icons.Rounded.Desk) { onNavigate(BloomRoute.STUDY_DECK) }
                    QuickActionPill("Journal", Icons.Rounded.Book) { onNavigate(BloomRoute.JOURNAL) }
                    QuickActionPill("Sunday Reset", Icons.Rounded.Whatshot) { onNavigate(BloomRoute.SUNDAY_RESET) }
                }
            }
        }

        // Today's Top 3 Priorities
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BloomSectionHeader(
                    title = "Today’s priorities",
                    subtitle = "Just three gentle anchors",
                    actionLabel = "All tasks",
                    onAction = { onNavigate(BloomRoute.TASKS) }
                )
                if (topPriorities.isEmpty()) {
                    BloomEmptyState(
                        emoji = "🌼",
                        title = "A quiet, open list",
                        message = "Add one tiny thing you'd like to begin today.",
                        actionLabel = "Add a task",
                        onAction = onOpenQuickAddTask
                    )
                } else {
                    BloomCard(contentPadding = 12.dp) {
                        topPriorities.forEachIndexed { idx, task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.toggleTaskComplete(task) }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle task",
                                    tint = if (task.completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${task.category} · ${task.estimatedMinutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SoftBloomBadge(
                                    text = "5m",
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.width(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { viewModel.openFiveMinStart(task) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        "Start",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            if (idx < topPriorities.lastIndex) {
                                Spacer(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Habit Garden Snapshot
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BloomSectionHeader(
                    title = "Habit garden",
                    subtitle = "$habitsDoneToday of ${habits.size} tended today",
                    actionLabel = "View garden",
                    onAction = { onNavigate(BloomRoute.GARDEN) }
                )
                if (habits.isEmpty()) {
                    BloomEmptyState(
                        emoji = "🌱",
                        title = "Plant your first habit",
                        message = "Every gentle check-in helps your garden bloom.",
                        actionLabel = "New habit",
                        onAction = onOpenQuickAddHabit
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        habits.take(6).forEach { habit ->
                            val done = today in habit.completedDates
                            val rest = today in habit.restDates
                            BloomCard(
                                modifier = Modifier.width(156.dp),
                                containerColor = if (done) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f) else null,
                                contentPadding = 14.dp,
                                onClick = { viewModel.toggleHabitToday(habit) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (done) "🌸" else if (rest) "🌙" else "🌿", style = MaterialTheme.typography.titleLarge)
                                    Icon(
                                        if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Complete habit",
                                        tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    habit.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (rest) "Rest day" else "${BloomDateUtils.computeHabitStreak(habit.completedDates, habit.restDates)}d streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Mood Check-In
        item {
            BloomCard {
                Text("How is your heart today?", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (todayMood != null) "Checked in as ${todayMood.emoji} ${todayMood.label}" else "Tap to record today's mood in your journal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MoodType.entries.forEach { mood ->
                        val selected = todayMood == mood
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.logQuickMood(mood) }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(42.dp)
                            ) {
                                Text(mood.emoji, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    mood.label.take(5),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Deadlines
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BloomSectionHeader(
                    title = "Upcoming deadlines",
                    actionLabel = "Calendar",
                    onAction = { onNavigate(BloomRoute.CALENDAR) }
                )
                if (upcomingEvents.isEmpty()) {
                    BloomCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                "No upcoming exams or events yet — enjoy the clear horizon.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    upcomingEvents.forEach { ev ->
                        BloomCard(contentPadding = 14.dp, onClick = { onNavigate(BloomRoute.CALENDAR) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${ev.category} · ${ev.startTime ?: "All day"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SoftBloomBadge(BloomDateUtils.shortMonthDay(ev.date), MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }
        }

        // Sunday Reset Highlight Banner
        item {
            BloomCard(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                onClick = { onNavigate(BloomRoute.SUNDAY_RESET) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("🕯️", style = MaterialTheme.typography.headlineMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (BloomDateUtils.isSunday()) "It’s Sunday Reset day" else "Sunday Reset ritual",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Reflect gently on your week and pick three priorities ahead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickActionPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
