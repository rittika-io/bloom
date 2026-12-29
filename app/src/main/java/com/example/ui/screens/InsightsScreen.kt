package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun InsightsScreen(viewModel: BloomViewModel) {
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()

    val habits = (habitsState as? UiDataState.Success)?.data ?: emptyList()
    val tasks = (tasksState as? UiDataState.Success)?.data ?: emptyList()
    val sessions = (sessionsState as? UiDataState.Success)?.data ?: emptyList()
    val goals = (goalsState as? UiDataState.Success)?.data ?: emptyList()

    var rangeIdx by remember { mutableStateOf(0) } // 0 Week, 1 Month
    val days = remember(rangeIdx) { BloomDateUtils.lastNDates(if (rangeIdx == 0) 7 else 30) }
    val daySet = days.toSet()

    val completedTasks = tasks.count { it.completed }
    val focusMinutesInRange = sessions.filter { it.date in daySet }.sumOf { it.durationMinutes }
    val habitChecksInRange = habits.sumOf { h -> h.completedDates.count { it in daySet } }
    val avgGoalProgress = if (goals.isEmpty()) 0 else goals.sumOf { it.progress }.toInt() / goals.size

    val dailyFocusPoints = remember(sessions, days) {
        val tail = days.takeLast(7)
        tail.map { d -> BloomDateUtils.shortDayLabel(d) to sessions.filter { it.date == d }.sumOf { it.durationMinutes }.toFloat() }
    }
    val dailyHabitPoints = remember(habits, days) {
        val tail = days.takeLast(7)
        tail.map { d -> BloomDateUtils.shortDayLabel(d) to habits.count { d in it.completedDates }.toFloat() }
    }

    val monthPrefix = remember { BloomDateUtils.currentMonthIsoPrefix() }
    val monthFocusMins = sessions.filter { it.date.startsWith(monthPrefix) }.sumOf { it.durationMinutes }
    val monthHabitChecks = habits.sumOf { h -> h.completedDates.count { it.startsWith(monthPrefix) } }

    val subjectMap = sessions.filter { it.date in daySet }
        .groupBy { it.subject?.ifBlank { "General" } ?: "General" }
        .mapValues { (_, l) -> l.sumOf { it.durationMinutes } }
        .entries.sortedByDescending { it.value }

    val postponed = tasks.filter { !it.completed && it.postponeCount > 0 }.sortedByDescending { it.postponeCount }.take(3)
    val topHabits = habits.sortedByDescending { it.completedDates.size }.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Insights & Analytics",
                subtitle = "100% real recorded data — zero inflated numbers"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Last 7 days", "Last 30 days").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = rangeIdx == idx,
                        onClick = { rangeIdx = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        label = { Text(label) }
                    )
                }
            }
        }

        // YOUR MONTH IN BLOOM Recap
        item {
            BloomCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f), contentPadding = 20.dp) {
                Text("YOUR MONTH IN BLOOM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${completedTasks} tasks finished · $monthHabitChecks habit check-ins",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${monthFocusMins / 60}h ${monthFocusMins % 60}m of mindful focus · ${goals.size} active goals ($avgGoalProgress% avg).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Every small return counts more than a perfect streak.",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Summary Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BloomCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                    Text("${focusMinutesInRange}m", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Focus time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BloomCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                    Text("$habitChecksInRange", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Habit blooms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BloomCard(modifier = Modifier.weight(1f), contentPadding = 14.dp) {
                    Text("$avgGoalProgress%", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Goal avg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Focus Minutes Bar Chart (Canvas)
        item {
            BloomCard {
                Text("Focus rhythm (last 7 days)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                SimpleBarChart(
                    points = dailyFocusPoints,
                    barColor = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // Habit Consistency Bar Chart
        item {
            BloomCard {
                Text("Habit check-ins (last 7 days)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                SimpleBarChart(
                    points = dailyHabitPoints,
                    barColor = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // Study Hours by Subject
        item {
            BloomCard {
                Text("Study time by subject", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (subjectMap.isEmpty()) {
                    Text("No recorded sessions in this window yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    subjectMap.forEach { (subj, mins) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(subj, style = MaterialTheme.typography.bodyMedium)
                            SoftBloomBadge("${mins} min", MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Frequently Completed Habits & Most Postponed Tasks
        item {
            BloomCard {
                Text("Steadiest habits", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (topHabits.isEmpty()) {
                    Text("Plant habits to track your rhythm.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    topHabits.forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(h.title, style = MaterialTheme.typography.bodyMedium)
                            Text("${h.completedDates.size} checks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        if (postponed.isNotEmpty()) {
            item {
                BloomCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)) {
                    Text("Tasks asking for a 5-minute start", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    postponed.forEach { t ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(t.title, style = MaterialTheme.typography.bodyMedium)
                            SoftBloomBadge("moved ${t.postponeCount}x", MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SimpleBarChart(
    points: List<Pair<String, Float>>,
    barColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color
) {
    val maxVal = (points.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = slotW * 0.48f
            points.forEachIndexed { idx, (_, value) ->
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                val barH = (value / maxVal) * size.height
                if (barH > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { (label, _) ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(label.take(3), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
