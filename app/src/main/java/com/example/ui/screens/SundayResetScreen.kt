package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomOutlinedButton
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun SundayResetScreen(viewModel: BloomViewModel) {
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val aiSummary by viewModel.aiWeeklySummary.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiWeeklyLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiWeeklyError.collectAsStateWithLifecycle()

    val tasks = (tasksState as? UiDataState.Success)?.data ?: emptyList()
    val habits = (habitsState as? UiDataState.Success)?.data ?: emptyList()
    val sessions = (sessionsState as? UiDataState.Success)?.data ?: emptyList()
    val events = (eventsState as? UiDataState.Success)?.data ?: emptyList()

    val last7 = remember { BloomDateUtils.lastNDates(7).toSet() }
    val doneTasks = tasks.count { it.completed }
    val pendingTasks = tasks.filter { !it.completed }
    val habitChecks = habits.sumOf { h -> h.completedDates.count { it in last7 } }
    val focusMins = sessions.filter { it.date in last7 }.sumOf { it.durationMinutes }
    val upcoming = events.filter { it.date >= BloomDateUtils.todayIso() }.sortedBy { it.date }.take(4)

    var wins by remember { mutableStateOf("") }
    var reflection by remember { mutableStateOf("") }
    var nextPrioritiesRaw by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Sunday Reset",
                subtitle = "Week ${BloomDateUtils.weekKey()} · Reflect, release, begin again"
            )
        }

        // Last Week's Real Achievements
        item {
            BloomCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                Text("What you showed up for", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$doneTasks", style = MaterialTheme.typography.headlineMedium)
                        Text("Tasks done", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$habitChecks", style = MaterialTheme.typography.headlineMedium)
                        Text("Habit blooms", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${focusMins}m", style = MaterialTheme.typography.headlineMedium)
                        Text("Focus time", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Unfinished Tasks (Reschedule Gently)
        item {
            BloomCard {
                Text("Carry forward gently (${pendingTasks.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (pendingTasks.isEmpty()) {
                    Text("All caught up — enjoy a peaceful breath.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    pendingTasks.take(5).forEach { t ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(t.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.rescheduleTaskTomorrow(t) }) {
                                Icon(Icons.Rounded.Schedule, contentDescription = "Move to tomorrow", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Deadlines
        if (upcoming.isNotEmpty()) {
            item {
                BloomCard {
                    Text("On the horizon", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    upcoming.forEach { ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ev.title, style = MaterialTheme.typography.bodyMedium)
                            SoftBloomBadge(BloomDateUtils.shortMonthDay(ev.date), MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }

        // Personal Reflection & AI Summary
        item {
            BloomCard {
                Text("Reflection & next week", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = wins,
                    onValueChange = { wins = it },
                    label = { Text("Moments & wins I’m proud of") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { reflection = it },
                    label = { Text("What can I make gentler next week?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nextPrioritiesRaw,
                    onValueChange = { nextPrioritiesRaw = it },
                    label = { Text("Top 3 priorities (one per line)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (aiLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Writing a gentle summary from your real week...", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    BloomOutlinedButton(
                        text = "Generate AI Weekly Reflection",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { viewModel.generateAiWeeklySummary(wins) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (aiError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(aiError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (!aiSummary.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "“$aiSummary”",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(12.dp))
                BloomPrimaryButton(
                    text = "Save Sunday Reset",
                    onClick = {
                        viewModel.saveWeeklyReset(
                            wins = wins,
                            reflection = reflection,
                            nextPriorities = nextPrioritiesRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
