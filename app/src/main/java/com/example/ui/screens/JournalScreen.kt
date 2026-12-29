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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BloomCatalogs
import com.example.data.MoodType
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
fun JournalScreen(viewModel: BloomViewModel) {
    val journalState by viewModel.journalState.collectAsStateWithLifecycle()
    val entries = (journalState as? UiDataState.Success)?.data ?: emptyList()

    var editingId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(BloomDateUtils.todayIso()) }
    var mood by remember { mutableStateOf(MoodType.CALM) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var gratitude by remember { mutableStateOf("") }
    var highlight by remember { mutableStateOf("") }
    var promptUsed by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(entries, search) {
        entries.filter {
            search.isBlank() ||
                it.title.orEmpty().contains(search, true) ||
                it.content.orEmpty().contains(search, true) ||
                it.gratitude.orEmpty().contains(search, true)
        }.sortedByDescending { it.date }
    }

    val last14 = remember { BloomDateUtils.lastNDates(14) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Journal & Reflection",
                subtitle = "A private, gentle space for your thoughts"
            )
        }

        // Mood History Strip
        item {
            BloomCard {
                Text("14-day mood calendar", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    last14.forEach { d ->
                        val m = entries.firstOrNull { it.date == d }?.let { MoodType.fromRaw(it.mood) }
                        val c = if (m != null) parseHexColor(m.colorHex, MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.surfaceVariant
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.copy(alpha = if (m != null) 0.25f else 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(m?.emoji ?: "·", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(d.takeLast(2), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Compose New / Edit Entry
        item {
            BloomCard {
                Text(if (editingId.isBlank()) "Today’s entry" else "Editing entry", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoodType.entries.forEach { m ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (mood == m) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { mood = m }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(m.emoji)
                                Text(m.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BloomCatalogs.journalPrompts.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    promptUsed = p
                                    if (content.isBlank()) content = "$p\n"
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text(p.take(28) + "…", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Write freely...") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = gratitude,
                    onValueChange = { gratitude = it },
                    label = { Text("Gratitude note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = highlight,
                    onValueChange = { highlight = it },
                    label = { Text("Daily highlight") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                BloomPrimaryButton(
                    text = if (editingId.isBlank()) "Save Journal Entry" else "Update Entry",
                    onClick = {
                        viewModel.saveJournalEntry(editingId, date, mood, title, content, gratitude, highlight, promptUsed)
                        editingId = ""
                        title = ""
                        content = ""
                        gratitude = ""
                        highlight = ""
                        promptUsed = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Historical Entries Search
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search past reflections...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                BloomEmptyState("📓", "Your journal awaits", "Every reflection is saved privately to your account.")
            }
        } else {
            items(filtered, key = { it.id }) { e ->
                val em = MoodType.fromRaw(e.mood)
                BloomCard(onClick = {
                    editingId = e.id
                    date = e.date
                    mood = em
                    title = e.title.orEmpty()
                    content = e.content.orEmpty()
                    gratitude = e.gratitude.orEmpty()
                    highlight = e.highlight.orEmpty()
                    promptUsed = e.promptUsed
                }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(em.emoji, style = MaterialTheme.typography.titleLarge)
                            Column {
                                Text(e.title?.ifBlank { "Reflection" } ?: "Reflection", style = MaterialTheme.typography.titleSmall)
                                Text(BloomDateUtils.shortMonthDay(e.date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { viewModel.deleteJournalEntry(e.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry")
                        }
                    }
                    if (!e.content.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(e.content, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                    }
                    if (!e.gratitude.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        SoftBloomBadge("Grateful for: ${e.gratitude}", MaterialTheme.colorScheme.secondary)
                    }
                    if (!e.highlight.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Highlight: ${e.highlight}", style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
