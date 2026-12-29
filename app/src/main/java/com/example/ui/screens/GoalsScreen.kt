package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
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

@Composable
fun GoalsScreen(viewModel: BloomViewModel) {
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val goals = (goalsState as? UiDataState.Success)?.data ?: emptyList()
    val vision = (visionState as? UiDataState.Success)?.data ?: emptyList()

    var tab by remember { mutableStateOf(0) } // 0 Goals, 1 Vision Board
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddVision by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Play policy compliant!)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingPhotoUri = uri.toString()
            showAddVision = true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "My Goals",
                subtitle = if (tab == 0) "Milestones that honor slow, steady growth" else "Boards of who you're becoming",
                actionLabel = if (tab == 0) "+ Goal" else "+ Pin",
                onAction = { if (tab == 0) showAddGoal = true else showAddVision = true }
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Goals", "Vision Board").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        label = { Text(label) }
                    )
                }
            }
        }

        if (tab == 0) {
            if (goals.isEmpty()) {
                item {
                    BloomEmptyState(
                        emoji = "🎯",
                        title = "Set a meaningful horizon",
                        message = "Break academic, career, or personal dreams into tiny milestones.",
                        actionLabel = "Create Goal",
                        onAction = { showAddGoal = true }
                    )
                }
            } else {
                items(goals, key = { it.id }) { goal ->
                    BloomCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SoftBloomBadge(goal.goalType, MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.height(6.dp))
                                Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                if (!goal.description.isNullOrBlank()) {
                                    Text(goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!goal.targetDate.isNullOrBlank()) {
                                    Text("Target: ${BloomDateUtils.shortMonthDay(goal.targetDate)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteGoal(goal.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Progress", style = MaterialTheme.typography.labelSmall)
                            Text("${goal.progress}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (goal.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                        )
                        if (goal.milestones.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            goal.milestones.forEachIndexed { idx, raw ->
                                val done = raw.startsWith("1|")
                                val label = raw.substringAfter("|", raw)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { viewModel.toggleGoalMilestone(goal, idx) }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Toggle milestone",
                                        tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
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
                    }
                }
            }
            item {
                BloomPrimaryButton(
                    text = "New Goal",
                    icon = Icons.Rounded.Add,
                    onClick = { showAddGoal = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            // Vision Board using zero-permission Photo Picker
            item {
                BloomPrimaryButton(
                    text = "Pick Image for Vision Board",
                    icon = Icons.Rounded.AddPhotoAlternate,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (vision.isEmpty()) {
                item {
                    BloomEmptyState(
                        emoji = "🖼️",
                        title = "Curate your vision board",
                        message = "Pin inspiration images or color intention cards to keep your dreams visible.",
                        actionLabel = "Add Text / Color Card",
                        onAction = { showAddVision = true }
                    )
                }
            } else {
                val pairs = vision.chunked(2)
                items(pairs.size) { rowIdx ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pairs[rowIdx].forEach { item ->
                            val bg = parseHexColor(item.paletteHex, MaterialTheme.colorScheme.primaryContainer)
                            BloomCard(modifier = Modifier.weight(1f), contentPadding = 10.dp) {
                                if (!item.imageUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.imageUri,
                                        contentDescription = item.caption ?: "Vision card",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("✦", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.boardName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(item.caption ?: "Soft becoming", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                    IconButton(onClick = { viewModel.deleteVisionItem(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete pin", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        if (pairs[rowIdx].size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddGoal) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("MONTHLY") }
        var target by remember { mutableStateOf(BloomDateUtils.offsetDateIso(30)) }
        var milestonesRaw by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddGoal = false },
            title = { Text("Create Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BloomCatalogs.goalTypes.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Why this matters") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = milestonesRaw, onValueChange = { milestonesRaw = it }, label = { Text("Milestones (one per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addGoal(title, desc, type, target, milestonesRaw.lines())
                        showAddGoal = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddGoal = false }) { Text("Cancel") } }
        )
    }

    if (showAddVision) {
        var board by remember { mutableStateOf("Soft Life") }
        var caption by remember { mutableStateOf("") }
        val colors = listOf("#F2DCE1", "#DCE8DD", "#E3DCF2", "#F5E7D2", "#D9E7F0")
        var colorHex by remember { mutableStateOf(colors.first()) }
        AlertDialog(
            onDismissRequest = {
                showAddVision = false
                pendingPhotoUri = null
            },
            title = { Text("Add to Vision Board") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = board, onValueChange = { board = it }, label = { Text("Board name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Caption / affirmation") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(parseHexColor(hex, MaterialTheme.colorScheme.primaryContainer))
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addVisionItem(board, caption, pendingPhotoUri, colorHex)
                    showAddVision = false
                    pendingPhotoUri = null
                }) { Text("Pin") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddVision = false
                    pendingPhotoUri = null
                }) { Text("Cancel") }
            }
        )
    }
}
