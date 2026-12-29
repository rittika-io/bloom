package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BloomCatalogs
import com.example.ui.components.AmbientParticlesCanvas
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomOutlinedButton
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.components.SoftBloomBadge
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun GardenScreen(viewModel: BloomViewModel) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiDataState.Success)?.data
    val habits = (habitsState as? UiDataState.Success)?.data ?: emptyList()

    val totalCheckIns = habits.sumOf { it.completedDates.size }
    val unlocked = profile?.unlockedGardenPlants ?: listOf("chamomile")
    val points = profile?.points ?: 0L
    val gardenStage = when {
        totalCheckIns >= 25 -> "Flourishing Meadow"
        totalCheckIns >= 10 -> "Blooming Sanctuary"
        totalCheckIns >= 4 -> "Tender Sprouts"
        else -> "Freshly Seeded"
    }

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_garden_meadow_1798548627829) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "My Garden",
                subtitle = "$gardenStage · $totalCheckIns total blooms tended"
            )
        }

        // Visual Garden Sanctuary
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_garden_meadow_1798548627829,
                    contentDescription = "Your botanical habit garden",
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
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f))
                            )
                        )
                )
                AmbientParticlesCanvas(modifier = Modifier.fillMaxSize(), color = Color(0xFFFFF3C4))

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    SoftBloomBadge("$points Bloom pts available", Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        BloomCatalogs.gardenPlants
                            .filter { it.id in unlocked }
                            .joinToString("  ") { it.emoji },
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        "Missing a day never withers what you've grown.",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Greenhouse Unlocks
        item {
            BloomSectionHeader(
                title = "Greenhouse Conservatory",
                subtitle = "Unlock flora & butterflies as your consistency grows"
            )
        }

        items(BloomCatalogs.gardenPlants, key = { it.id }) { plant ->
            val owned = plant.id in unlocked
            BloomCard(
                containerColor = if (owned) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Text(plant.emoji, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plant.name, style = MaterialTheme.typography.titleMedium)
                        Text(plant.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (owned) {
                        SoftBloomBadge("Blooming", MaterialTheme.colorScheme.secondary)
                    } else if (points >= plant.costPoints) {
                        BloomPrimaryButton(
                            text = "${plant.costPoints} pts",
                            onClick = { viewModel.buyGardenPlant(plant.id, plant.costPoints) }
                        )
                    } else {
                        BloomOutlinedButton(
                            text = "${plant.costPoints} pts",
                            onClick = { viewModel.showToast("Earn ${plant.costPoints - points} more pts from habits or tasks!") }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
