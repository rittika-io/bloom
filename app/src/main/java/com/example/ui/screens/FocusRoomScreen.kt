package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BloomCatalogs
import com.example.data.FocusModePreset
import com.example.ui.components.AmbientParticlesCanvas
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomOutlinedButton
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun FocusRoomScreen(viewModel: BloomViewModel) {
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiDataState.Success)?.data
    val sessions = (sessionsState as? UiDataState.Success)?.data ?: emptyList()
    val muted = profile?.soundMuted ?: true
    val today = remember { BloomDateUtils.todayIso() }
    val focusToday = sessions.filter { it.date == today }.sumOf { it.durationMinutes }

    var reflection by remember { mutableStateOf("") }
    var subjectInput by remember(timer.subject) { mutableStateOf(timer.subject) }

    val usesRainy = timer.environment.contains("Rainy", true) ||
        timer.environment.contains("Night", true) ||
        timer.environment.contains("Library", true)
    val bgRes = if (usesRainy) R.drawable.img_study_desk_rainy_1798548627602 else R.drawable.img_study_desk_cozy_1798548627101
    val previewPainter = if (LocalInspectionMode.current) painterResource(bgRes) else null

    val progress = when {
        timer.mode == FocusModePreset.STOPWATCH -> ((timer.displayedSeconds % 3600L) / 3600f)
        timer.targetSeconds > 0L -> 1f - (timer.displayedSeconds.toFloat() / timer.targetSeconds.toFloat())
        else -> 0f
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Focus Room", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${focusToday}m focused today · Timer stays accurate in background",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.updateProfile(mapOf("soundMuted" to !muted)) }) {
                    Icon(
                        if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = if (muted) "Unmute ambient preference" else "Mute ambient preference",
                        tint = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Animated Environment + Timer Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 11f)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                AsyncImage(
                    model = bgRes,
                    contentDescription = "Focus room ambient environment",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.58f))
                            )
                        )
                )
                AmbientParticlesCanvas(modifier = Modifier.fillMaxSize(), color = Color.White)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SoftBloomBadge(
                        text = if (muted) "${timer.environment} · Muted" else "${timer.environment} · Calm Mode",
                        color = Color.White
                    )
                    Spacer(Modifier.height(10.dp))
                    AnimatedProgressRing(
                        progress = progress,
                        size = 152.dp,
                        strokeWidth = 10.dp,
                        centerLabel = BloomDateUtils.formatDurationSeconds(timer.displayedSeconds),
                        centerSubLabel = if (timer.running) "in flow" else timer.mode.label.take(12),
                        activeColor = Color(0xFFF6D5B0),
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                    if (timer.activeTaskTitle.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Focusing on: ${timer.activeTaskTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }

        // Timer Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BloomPrimaryButton(
                    text = if (timer.running) "Pause" else "Start",
                    icon = if (timer.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    onClick = { if (timer.running) viewModel.pauseTimer() else viewModel.startOrResumeTimer() },
                    modifier = Modifier.weight(1.3f),
                    testTag = "focus_start_pause_button"
                )
                BloomOutlinedButton(
                    text = "Reset",
                    icon = Icons.Rounded.Refresh,
                    onClick = { viewModel.resetTimer() },
                    modifier = Modifier.weight(0.9f)
                )
                BloomOutlinedButton(
                    text = "Save",
                    icon = Icons.Rounded.Save,
                    onClick = { viewModel.recordCurrentSession(completed = true, reflection = reflection) },
                    modifier = Modifier.weight(0.9f)
                )
            }
        }

        // Mode Selection
        item {
            BloomCard {
                Text("Timer mode", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusModePreset.entries.forEach { m ->
                        FilterChip(
                            selected = timer.mode == m,
                            onClick = { viewModel.configureTimer(m, timer.customMinutes, timer.environment, subjectInput, timer.activeTaskTitle) },
                            label = { Text(m.label) }
                        )
                    }
                }
                if (timer.mode == FocusModePreset.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    Text("Custom duration: ${timer.customMinutes} min", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = timer.customMinutes.toFloat(),
                        onValueChange = { mins ->
                            viewModel.configureTimer(FocusModePreset.CUSTOM, mins.toInt(), timer.environment, subjectInput, timer.activeTaskTitle)
                        },
                        valueRange = 5f..120f
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = subjectInput,
                    onValueChange = {
                        subjectInput = it
                        viewModel.updateTimerMeta(it, timer.environment, timer.activeTaskTitle)
                    },
                    label = { Text("Subject / intention") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Ambient Environments
        item {
            BloomCard {
                Text("Ambient environment", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BloomCatalogs.ambientEnvironments.forEach { env ->
                        FilterChip(
                            selected = timer.environment == env,
                            onClick = { viewModel.updateTimerMeta(subjectInput, env, timer.activeTaskTitle) },
                            label = { Text(env) }
                        )
                    }
                }
            }
        }

        // Distraction Notebook & Reflection
        item {
            BloomCard {
                Text("Distraction notebook", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Park wandering thoughts here so you can return softly to your focus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = timer.distractionNotes,
                    onValueChange = { viewModel.updateDistractionNotes(it) },
                    placeholder = { Text("e.g. Check laundry later, text Maya...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = reflection,
                    onValueChange = { reflection = it },
                    label = { Text("Session reflection (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Session History
        item {
            BloomSectionHeader(title = "Recent sessions", subtitle = "${sessions.size} recorded")
        }
        if (sessions.isEmpty()) {
            item {
                BloomCard {
                    Text(
                        "Finish your first focus session to see your history grow here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(sessions.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(10), key = { it.id }) { s ->
                BloomCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.subject?.ifBlank { "Focus session" } ?: "Focus session",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                "${s.environment ?: "Calm space"} · ${BloomDateUtils.shortMonthDay(s.date)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SoftBloomBadge("${s.durationMinutes} min", MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
