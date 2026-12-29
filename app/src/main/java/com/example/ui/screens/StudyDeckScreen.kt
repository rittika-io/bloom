package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.StudyScenePreset
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomOutlinedButton
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.navigation.BloomRoute
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun StudyDeckScreen(
    viewModel: BloomViewModel,
    onNavigate: (BloomRoute) -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val roomsState by viewModel.myStudyRoomsState.collectAsStateWithLifecycle()
    val selectedRoomId by viewModel.selectedRoomId.collectAsStateWithLifecycle()
    val roomMessages by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
    val roomParticipants by viewModel.activeRoomParticipants.collectAsStateWithLifecycle()

    val profile = (profileState as? UiDataState.Success)?.data
    val sessions = (sessionsState as? UiDataState.Success)?.data ?: emptyList()
    val myRooms = (roomsState as? UiDataState.Success)?.data ?: emptyList()

    val activeScene = StudyScenePreset.fromRaw(profile?.studyScene)
    val lampOn = profile?.studyLampOn ?: true
    val weather = profile?.studyWeather ?: "CLEAR"
    val timeOfDay = profile?.studyTimeOfDay ?: "MORNING"

    var tabIndex by remember { mutableStateOf(0) } // 0 My Desk, 1 Study Together
    var showCreateRoom by remember { mutableStateOf(false) }
    var joinCode by remember { mutableStateOf("") }
    var chatText by remember { mutableStateOf("") }

    LaunchedEffect(myRooms, selectedRoomId) {
        if (selectedRoomId == null && myRooms.isNotEmpty()) {
            viewModel.selectStudyRoom(myRooms.first().id)
        }
    }

    val subjectTotals = remember(sessions) {
        sessions.groupBy { it.subject?.ifBlank { "General" } ?: "General" }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .entries.sortedByDescending { it.value }
    }

    val deskImg = if (activeScene.usesRainyArt || weather == "RAINY" || timeOfDay == "NIGHT") {
        R.drawable.img_study_desk_rainy_1798548627602
    } else {
        R.drawable.img_study_desk_cozy_1798548627101
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(deskImg) else null

    val tintOverlay by animateColorAsState(
        targetValue = when {
            timeOfDay == "SUNSET" -> Color(0xFFFFA95E).copy(alpha = if (lampOn) 0.18f else 0.30f)
            timeOfDay == "NIGHT" -> Color(0xFF141830).copy(alpha = if (lampOn) 0.25f else 0.55f)
            !lampOn -> Color(0xFF28201E).copy(alpha = 0.24f)
            else -> Color.Transparent
        },
        label = "lamp_tint"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Virtual Study Deck",
                subtitle = "Tap objects on your desk to study, plan, or rest"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("My Desk", "Study Together").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        label = { Text(label) }
                    )
                }
            }
        }

        if (tabIndex == 0) {
            // Interactive Study Scene with Tappable Hotspots
            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10.5f)
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    val w = maxWidth
                    val h = maxHeight
                    AsyncImage(
                        model = deskImg,
                        contentDescription = activeScene.label,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(modifier = Modifier.fillMaxSize().background(tintOverlay))
                    if (lampOn) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFFFFE4A8).copy(alpha = 0.26f), Color.Transparent),
                                        radius = 500f
                                    )
                                )
                        )
                    }

                    // Hotspot: Window (cycles weather / time)
                    DeskHotspot(
                        label = "Window",
                        icon = Icons.Rounded.WbSunny,
                        modifier = Modifier.offset(x = w * 0.22f, y = h * 0.14f)
                    ) {
                        val nextTime = when (timeOfDay) {
                            "MORNING" -> "SUNSET"
                            "SUNSET" -> "NIGHT"
                            else -> "MORNING"
                        }
                        viewModel.updateProfile(mapOf("studyTimeOfDay" to nextTime), "Scenery shifted to ${nextTime.lowercase()}")
                    }

                    // Hotspot: Desk Lamp
                    DeskHotspot(
                        label = if (lampOn) "Lamp On" else "Lamp Off",
                        icon = Icons.Rounded.Lightbulb,
                        modifier = Modifier.offset(x = w * 0.62f, y = h * 0.22f)
                    ) {
                        viewModel.updateProfile(mapOf("studyLampOn" to !lampOn))
                    }

                    // Hotspot: Laptop -> Focus Room
                    DeskHotspot(
                        label = "Focus",
                        icon = Icons.Rounded.Computer,
                        modifier = Modifier.offset(x = w * 0.08f, y = h * 0.56f)
                    ) { onNavigate(BloomRoute.FOCUS) }

                    // Hotspot: Notebook -> Journal
                    DeskHotspot(
                        label = "Notes",
                        icon = Icons.Rounded.MenuBook,
                        modifier = Modifier.offset(x = w * 0.36f, y = h * 0.64f)
                    ) { onNavigate(BloomRoute.JOURNAL) }

                    // Hotspot: Books -> Goals
                    DeskHotspot(
                        label = "Goals",
                        icon = Icons.Rounded.AutoStories,
                        modifier = Modifier.offset(x = w * 0.68f, y = h * 0.60f)
                    ) { onNavigate(BloomRoute.GOALS) }

                    // Hotspot: Calendar badge
                    DeskHotspot(
                        label = "Calendar",
                        icon = Icons.Rounded.CalendarMonth,
                        modifier = Modifier.offset(x = w * 0.72f, y = h * 0.08f)
                    ) { onNavigate(BloomRoute.CALENDAR) }
                }
            }

            // Scene Customization
            item {
                BloomCard {
                    Text("Desk atmosphere", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudyScenePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = activeScene == preset,
                                onClick = { viewModel.updateProfile(mapOf("studyScene" to preset.name)) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("CLEAR", "RAINY").forEach { wx ->
                            FilterChip(
                                selected = weather == wx,
                                onClick = { viewModel.updateProfile(mapOf("studyWeather" to wx)) },
                                label = { Text(wx.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                        listOf("MORNING", "SUNSET", "NIGHT").forEach { tod ->
                            FilterChip(
                                selected = timeOfDay == tod,
                                onClick = { viewModel.updateProfile(mapOf("studyTimeOfDay" to tod)) },
                                label = { Text(tod.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }

            // Subject Study Breakdown
            item {
                BloomCard {
                    Text("Study time by subject", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (subjectTotals.isEmpty()) {
                        Text(
                            "Tap Focus on your desk to start logging real study minutes by subject.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxMins = subjectTotals.first().value.coerceAtLeast(1L)
                        subjectTotals.take(6).forEach { (subj, mins) ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(subj, style = MaterialTheme.typography.bodyMedium)
                                    Text("${mins}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction = (mins.toFloat() / maxMins).coerceIn(0.05f, 1f))
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // REAL-TIME FIRESTORE STUDY TOGETHER
            item {
                BloomCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Study Together (Real-Time)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Create a private room or join a friend with a 6-character code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it.uppercase().take(8) },
                            placeholder = { Text("Enter room code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        BloomOutlinedButton(
                            text = "Join",
                            onClick = {
                                viewModel.joinStudyRoom(joinCode)
                                joinCode = ""
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    BloomPrimaryButton(
                        text = "Create Private Study Room",
                        onClick = { showCreateRoom = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (myRooms.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        myRooms.forEach { room ->
                            FilterChip(
                                selected = selectedRoomId == room.id || (selectedRoomId == null && room == myRooms.first()),
                                onClick = { viewModel.selectStudyRoom(room.id) },
                                label = { Text("${room.roomName} (${room.inviteCode})") }
                            )
                        }
                    }
                }

                val currentRoom = myRooms.firstOrNull { it.id == selectedRoomId } ?: myRooms.first()

                item {
                    BloomCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(currentRoom.roomName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Invite code: ${currentRoom.inviteCode} · ${currentRoom.memberUids.size} seated",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SoftBloomBadge(
                                if (currentRoom.timerRunning) "Focusing ${currentRoom.timerDurationMinutes}m" else "Lobby",
                                MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BloomPrimaryButton(
                                text = if (currentRoom.timerRunning) "End Sprint" else "Start 25m Together",
                                onClick = { viewModel.toggleStudyRoomTimer(currentRoom, !currentRoom.timerRunning, 25L) },
                                modifier = Modifier.weight(1f)
                            )
                            BloomOutlinedButton(
                                text = "On Break",
                                onClick = { viewModel.updateStudyPresence(currentRoom, "BREAK", "Tea break") }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Virtual desks", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            roomParticipants.forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.width(120.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(if (p.status == "FOCUSING") "🧑‍💻" else "☕", style = MaterialTheme.typography.headlineSmall)
                                        Text(p.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        Text(p.status.lowercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Room Chat
                item {
                    BloomCard {
                        Text("Quiet desk chat", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        if (roomMessages.isEmpty()) {
                            Text(
                                "Say hello or share what you're working on.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            roomMessages.takeLast(12).forEach { m ->
                                Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                    Text(m.senderName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Text(m.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = chatText,
                                onValueChange = { chatText = it },
                                placeholder = { Text("Quiet note to the room...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                if (chatText.isNotBlank()) {
                                    viewModel.sendStudyMessage(currentRoom, chatText)
                                    chatText = ""
                                }
                            }) {
                                Icon(Icons.Rounded.Send, contentDescription = "Send message", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreateRoom) {
        var roomName by remember { mutableStateOf("Late Night Bloom") }
        AlertDialog(
            onDismissRequest = { showCreateRoom = false },
            title = { Text("Create Study Room") },
            text = {
                OutlinedTextField(
                    value = roomName,
                    onValueChange = { roomName = it },
                    label = { Text("Room name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createStudyRoom(roomName)
                    showCreateRoom = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateRoom = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DeskHotspot(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.48f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}
