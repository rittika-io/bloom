package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.auth.signOutBloom
import com.example.ui.components.BloomCard
import com.example.ui.components.BloomOutlinedButton
import com.example.ui.components.BloomPrimaryButton
import com.example.ui.components.BloomSectionHeader
import com.example.ui.navigation.BloomRoute
import com.example.ui.viewmodel.BloomViewModel
import com.example.ui.viewmodel.UiDataState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    viewModel: BloomViewModel,
    onNavigate: (BloomRoute) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiDataState.Success)?.data
    val email = Firebase.auth.currentUser?.email ?: "Signed in with Google"

    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var intention by remember(profile?.dailyIntention) { mutableStateOf(profile?.dailyIntention ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            BloomSectionHeader(
                title = "Settings",
                subtitle = "Personalize your calm space, privacy, and backups"
            )
        }

        // Profile
        item {
            BloomCard {
                Text("Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = intention,
                    onValueChange = { intention = it },
                    label = { Text("Daily intention on Home") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                BloomPrimaryButton(
                    text = "Save Profile",
                    onClick = {
                        viewModel.updateProfile(
                            mapOf(
                                "displayName" to name.trim().ifBlank { "Friend" }.take(60),
                                "dailyIntention" to intention.trim().take(240)
                            ),
                            "Profile saved"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Appearance
        item {
            BloomCard(onClick = { onNavigate(BloomRoute.THEME_STUDIO) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Theme Studio", style = MaterialTheme.typography.titleMedium)
                        Text("Presets, colors, fonts & motion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BloomOutlinedButton(
                        text = "Open",
                        icon = Icons.Rounded.Palette,
                        onClick = { onNavigate(BloomRoute.THEME_STUDIO) }
                    )
                }
            }
        }

        // Preferences
        item {
            BloomCard {
                Text("Preferences", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Ambient sound muted by default", style = MaterialTheme.typography.bodyMedium)
                        Text("Never autoplay audio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = profile?.soundMuted ?: true,
                        onCheckedChange = { viewModel.updateProfile(mapOf("soundMuted" to it)) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Gentle reminders", style = MaterialTheme.typography.bodyMedium)
                        Text("Keep nudges soft and infrequent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = profile?.notificationsEnabled ?: false,
                        onCheckedChange = { viewModel.updateProfile(mapOf("notificationsEnabled" to it)) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Reduced motion", style = MaterialTheme.typography.bodyMedium)
                        Text("Turn off floating particles & springs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = profile?.reducedMotion ?: false,
                        onCheckedChange = { viewModel.updateProfile(mapOf("reducedMotion" to it)) }
                    )
                }
            }
        }

        // Data Export & Privacy
        item {
            BloomCard {
                Text("Privacy & Backup", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Your journal, habits, tasks, and goals are isolated to your account in Firestore and never shared with other users.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                BloomOutlinedButton(
                    text = "Export My Data (JSON)",
                    icon = Icons.Rounded.Download,
                    onClick = {
                        val payload = viewModel.buildExportJson()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "BLOOM Data Export")
                            putExtra(Intent.EXTRA_TEXT, payload)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export BLOOM data"))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Account
        item {
            BloomCard {
                Text("Account", style = MaterialTheme.typography.titleMedium)
                Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                BloomOutlinedButton(
                    text = "Sign out",
                    icon = Icons.Rounded.Logout,
                    onClick = { signOutBloom(context, scope) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
