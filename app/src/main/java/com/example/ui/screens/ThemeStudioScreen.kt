package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ButtonStylePreset
import com.example.data.CardStylePreset
import com.example.data.DensityPreset
import com.example.data.FontStylePreset
import com.example.data.ThemePreset
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomOutlinedButton
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.theme.paletteForPreset
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState

@Composable
fun ThemeStudioScreen(viewModel: BloomViewModel) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiDataState.Success)?.data
    val activePreset = ThemePreset.fromRaw(profile?.themePreset)
    val activeFont = FontStylePreset.fromRaw(profile?.fontStyle)
    val activeCard = CardStylePreset.fromRaw(profile?.cardStyle)
    val activeButton = ButtonStylePreset.fromRaw(profile?.buttonStyle)
    val activeDensity = DensityPreset.fromRaw(profile?.density)
    val darkMode = profile?.darkMode ?: false
    val reducedMotion = profile?.reducedMotion ?: false

    val customSwatches = listOf(
        "#B36D61", "#C96F8A", "#7E6BB2", "#5A7B63",
        "#3E6F8E", "#BF6474", "#8E7447", "#262626"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Theme Studio",
                subtitle = "Craft a digital universe that feels unmistakably yours"
            )
        }

        // Light / Dark + Motion toggles
        item {
            BloomCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Dark mode", style = MaterialTheme.typography.titleMedium)
                        Text("Switch gently for late-night studying", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = darkMode,
                        onCheckedChange = { viewModel.updateProfile(mapOf("darkMode" to it)) }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Reduced motion", style = MaterialTheme.typography.titleMedium)
                        Text("Calm static transitions & particles off", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = reducedMotion,
                        onCheckedChange = { viewModel.updateProfile(mapOf("reducedMotion" to it)) }
                    )
                }
            }
        }

        // 8 Complete Aesthetic Presets
        item {
            BloomSectionHeader(title = "Complete presets", subtitle = "8 handcrafted palettes")
        }
        item {
            val pairs = ThemePreset.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pairs.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { preset ->
                            val selected = activePreset == preset
                            val palette = paletteForPreset(preset)
                            BloomCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(22.dp)
                                    ),
                                contentPadding = 12.dp,
                                onClick = {
                                    viewModel.updateProfile(
                                        mapOf(
                                            "themePreset" to preset.name,
                                            "customPrimaryHex" to "",
                                            "customSecondaryHex" to "",
                                            "customAccentHex" to "",
                                            "customBgHex" to ""
                                        ),
                                        "Applied ${preset.label}"
                                    )
                                }
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    palette.swatchColors.forEach { c ->
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(0.5.dp, Color.Gray.copy(alpha = 0.25f), CircleShape)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(preset.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Custom Accent Color Override
        item {
            BloomCard {
                Text("Custom primary color", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    customSwatches.forEach { hex ->
                        val c = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (profile?.customPrimaryHex == hex) 3.dp else 1.dp,
                                    color = if (profile?.customPrimaryHex == hex) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    viewModel.updateProfile(mapOf("customPrimaryHex" to hex), "Custom primary saved")
                                }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Custom secondary color", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    customSwatches.reversed().forEach { hex ->
                        val c = parseHexColor(hex, MaterialTheme.colorScheme.secondary)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { viewModel.updateProfile(mapOf("customSecondaryHex" to hex), "Custom secondary saved") }
                        )
                    }
                }
            }
        }

        // Typography Pairing
        item {
            BloomCard {
                Text("Typography", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FontStylePreset.entries.forEach { f ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.updateProfile(mapOf("fontStyle" to f.name)) }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(f.label, style = MaterialTheme.typography.titleSmall)
                            Text(f.sample, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (activeFont == f) Text("Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Card, Button & Density
        item {
            BloomCard {
                Text("Card appearance", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardStylePreset.entries.forEach { s ->
                        FilterChip(selected = activeCard == s, onClick = { viewModel.updateProfile(mapOf("cardStyle" to s.name)) }, label = { Text(s.label) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Button style", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ButtonStylePreset.entries.forEach { b ->
                        FilterChip(selected = activeButton == b, onClick = { viewModel.updateProfile(mapOf("buttonStyle" to b.name)) }, label = { Text(b.label) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Interface density", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DensityPreset.entries.forEach { d ->
                        FilterChip(selected = activeDensity == d, onClick = { viewModel.updateProfile(mapOf("density" to d.name)) }, label = { Text(d.label) })
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BloomPrimaryButton(text = "Preview Button", onClick = { viewModel.showToast("Theme looks lovely!") }, modifier = Modifier.weight(1f))
                    BloomOutlinedButton(text = "Reset", onClick = {
                        viewModel.updateProfile(
                            mapOf(
                                "themePreset" to ThemePreset.VANILLA_CREAM.name,
                                "fontStyle" to FontStylePreset.EDITORIAL_SERIF.name,
                                "cardStyle" to CardStylePreset.SOFT_ELEVATED.name,
                                "buttonStyle" to ButtonStylePreset.PILL.name,
                                "density" to DensityPreset.AIRY.name,
                                "customPrimaryHex" to "",
                                "customSecondaryHex" to "",
                                "darkMode" to false
                            ),
                            "Theme reset to Vanilla Cream"
                        )
                    })
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
