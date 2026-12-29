package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomDateUtils
import com.example.ui.components.BloomOutlinedButton
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.SoftBloomBadge
import com.example.ui.components.subtleBackdropBrush
import com.example.ui.viewmodel.BloomViewModel

@Composable
fun FiveMinuteStartModal(
    viewModel: BloomViewModel,
    onGoToFocus: () -> Unit
) {
    val state by viewModel.fiveMinStart.collectAsStateWithLifecycle()
    val task = state.task
    if (!state.visible || task == null) return

    AlertDialog(
        onDismissRequest = { viewModel.dismissFiveMinStart() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("The 5-Minute Start", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "TINY FIRST ACTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        when {
                            state.loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Finding the gentlest way to begin...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            state.error != null -> {
                                Text(state.error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            else -> {
                                Text(
                                    state.suggestion.ifBlank { "Open what you need and spend just five quiet minutes on the very first piece." },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
                Text(
                    "After 5 minutes, you have full permission to stop—or gently continue.",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                viewModel.launchFiveMinuteTimer(task.title, task.category)
                onGoToFocus()
            }) { Text("Start 5-min timer") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { viewModel.requestTinyFirstStep(task) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New idea")
                }
                TextButton(onClick = { viewModel.dismissFiveMinStart() }) { Text("Close") }
            }
        }
    )
}

@Composable
fun OverwhelmResetModal(
    viewModel: BloomViewModel,
    onGoToFocus: () -> Unit
) {
    val st by viewModel.overwhelm.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    if (!st.visible) return

    Dialog(
        onDismissRequest = { viewModel.dismissOverwhelm() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(subtleBackdropBrush())
                .safeDrawingPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("CALMING RESET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Text("Step ${st.step + 1} of 5", style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(onClick = { viewModel.dismissOverwhelm() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close calming reset")
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (st.step + 1) / 5f },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(20.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (st.step) {
                        // Step 1: Brain Dump
                        0 -> {
                            Text(
                                "What’s taking up space in your head right now?",
                                style = MaterialTheme.typography.displayMedium
                            )
                            Text(
                                "Pour out tasks, deadlines, worries, or half-formed thoughts. No neat formatting needed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = st.brainDump,
                                onValueChange = { viewModel.updateOverwhelmDump(it) },
                                placeholder = { Text("e.g. Discrete math assignment due Friday, reply to email, clean desk, tired from lectures...") },
                                minLines = 7,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (st.error != null) {
                                Text(st.error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            if (st.loading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("Gently sorting your thoughts with Gemini...", style = MaterialTheme.typography.bodyMedium)
                                }
                            } else {
                                BloomPrimaryButton(
                                    text = "Organise gently with AI",
                                    icon = Icons.Rounded.AutoAwesome,
                                    enabled = st.brainDump.isNotBlank(),
                                    onClick = { viewModel.analyzeBrainDumpWithAi() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                BloomOutlinedButton(
                                    text = "Sort line-by-line myself",
                                    onClick = { viewModel.organizeBrainDumpManually() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Step 2: Organise Everything
                        1 -> {
                            Text("Here’s everything laid out calmly", style = MaterialTheme.typography.headlineLarge)
                            Text(
                                "Tap any tag to adjust how it feels right now. Nothing has to be solved all at once.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val buckets = listOf("Urgent", "Important", "Can wait", "Personal", "Academic", "Optional")
                            st.items.forEachIndexed { idx, item ->
                                BloomCard(contentPadding = 14.dp) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Est. ${item.estimatedMinutes} min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        buckets.forEach { b ->
                                            FilterChip(
                                                selected = item.bucket == b,
                                                onClick = { viewModel.updateOverwhelmItemBucket(idx, b) },
                                                label = { Text(b) }
                                            )
                                        }
                                    }
                                }
                            }
                            if (st.items.isNotEmpty() && !st.savedTasks) {
                                BloomOutlinedButton(
                                    text = "Save all ${st.items.size} items to Tasks",
                                    icon = Icons.Rounded.Save,
                                    onClick = { viewModel.saveOverwhelmTasksToManager() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (st.savedTasks) {
                                SoftBloomBadge("Saved to your Tasks manager", MaterialTheme.colorScheme.secondary)
                            }
                            BloomPrimaryButton(
                                text = "Hide the noise — show just one step",
                                onClick = { viewModel.setOverwhelmStep(2) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Step 3: Reduce the Overwhelm
                        2 -> {
                            Text(
                                "Just this one thing right now.",
                                style = MaterialTheme.typography.displayMedium
                            )
                            Text(
                                "Everything else is safely parked. You don't have to carry it during this moment.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BloomCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), contentPadding = 22.dp) {
                                SoftBloomBadge("ONE PRIORITY", MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    st.immediatePriority.ifBlank { "Begin with the lightest possible step" },
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Spacer(Modifier.height(14.dp))
                                Text("YOUR NEXT ACTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    st.tinyFirstAction.ifBlank { "Open your workspace and do just 5 minutes." },
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("⏱ Estimated time: ${st.estimatedMinutes} min", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    st.whyItMatters.ifBlank { "Starting gently breaks the heaviest part of overthinking." },
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            BloomPrimaryButton(
                                text = "Let’s just start",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = {
                                    viewModel.launchFiveMinuteTimer(st.immediatePriority, "Calm Reset")
                                    viewModel.setOverwhelmStep(3)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Step 4: 5-Minute Live Timer
                        3 -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    "You only owe this five minutes.",
                                    style = MaterialTheme.typography.headlineLarge,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    st.tinyFirstAction,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                val pct = if (timer.targetSeconds > 0L) {
                                    1f - (timer.displayedSeconds.toFloat() / timer.targetSeconds.toFloat())
                                } else 0f
                                AnimatedProgressRing(
                                    progress = pct,
                                    size = 210.dp,
                                    strokeWidth = 12.dp,
                                    centerLabel = BloomDateUtils.formatDurationSeconds(timer.displayedSeconds),
                                    centerSubLabel = if (timer.running) "breathing & starting" else "paused",
                                    activeColor = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    BloomPrimaryButton(
                                        text = if (timer.running) "Pause" else "Resume",
                                        onClick = {
                                            if (timer.running) viewModel.pauseTimer()
                                            else viewModel.startOrResumeTimer()
                                        }
                                    )
                                    BloomOutlinedButton(
                                        text = "Open Focus Room",
                                        onClick = {
                                            viewModel.dismissOverwhelm()
                                            onGoToFocus()
                                        }
                                    )
                                }
                                TextButton(onClick = { viewModel.setOverwhelmStep(4) }) {
                                    Text("I’m ready for the quick reflection →")
                                }
                            }
                        }

                        // Step 5: Reset Reflection
                        4 -> {
                            Text("You showed up. That counts.", style = MaterialTheme.typography.displayMedium)
                            Text(
                                "Take a soft breath and note what shifted — no perfection required.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = st.reflectionStarted,
                                onValueChange = { viewModel.updateOverwhelmReflections(it, st.reflectionNeedsAttention, st.reflectionCanWait) },
                                label = { Text("What did you manage to start?") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = st.reflectionNeedsAttention,
                                onValueChange = { viewModel.updateOverwhelmReflections(st.reflectionStarted, it, st.reflectionCanWait) },
                                label = { Text("What still needs gentle attention?") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = st.reflectionCanWait,
                                onValueChange = { viewModel.updateOverwhelmReflections(st.reflectionStarted, st.reflectionNeedsAttention, it) },
                                label = { Text("What can wait without guilt?") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            BloomPrimaryButton(
                                text = "Complete reset & return",
                                onClick = { viewModel.finishOverwhelmReset() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}
