package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.GameMode
import com.example.security.SecurityGuards
import com.example.ui.components.CozyCard
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    vm: PixelIslandViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val gameMode = runCatching { GameMode.valueOf(settings.gameMode) }.getOrDefault(GameMode.HYBRID)

    var islandNameDraft by remember(settings.islandName) { mutableStateOf(settings.islandName) }

    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = vm.buildFullBackupJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    vm.emitToast("Full island backup saved locally!")
                }.onFailure {
                    vm.emitToast("Could not write backup file.")
                }
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            SecurityGuards.readTextWithLimit(stream, SecurityGuards.MAX_BACKUP_JSON_BYTES)
                        }
                    }
                }
                result.onSuccess { json ->
                    if (!json.isNullOrBlank()) {
                        vm.restoreFullBackup(json)
                    } else {
                        vm.emitToast("Backup file was empty.")
                    }
                }.onFailure { err ->
                    if (err is SecurityGuards.FileTooLargeException) {
                        vm.emitToast(err.message ?: "Backup file is too large.")
                    } else {
                        vm.emitToast("Could not read backup file.")
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings & Privacy", style = MaterialTheme.typography.headlineSmall)
            Text("Tailor your island, accessibility, audio, and local backups.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Island Identity & Mode
        item {
            CozyCard {
                Text("Island & Game Mode", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = islandNameDraft,
                        onValueChange = { islandNameDraft = it },
                        label = { Text("Island Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        vm.updateSettings { it.copy(islandName = islandNameDraft.ifBlank { "Mossy Breeze Isle" }) }
                        vm.emitToast("Updated island name!")
                    }) { Text("Save") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameMode.entries.forEach { mode ->
                        FilterChip(
                            selected = gameMode == mode,
                            onClick = { vm.setGameMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text(gameMode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Accessibility
        item {
            CozyCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AccessibilityNew, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Accessibility", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Text("Text Size", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.9f to "Small", 1.0f to "Normal", 1.15f to "Large", 1.3f to "XL").forEach { (scale, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(settings.textScale - scale) < 0.05f,
                            onClick = { vm.updateSettings { it.copy(textScale = scale) } },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Theme", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "System", 1 to "Day", 2 to "Evening").forEach { (id, label) ->
                        FilterChip(
                            selected = settings.darkModeSetting == id,
                            onClick = { vm.updateSettings { it.copy(darkModeSetting = id) } },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "High-Contrast Mode",
                    subtitle = "Stronger outlines and bold text contrast",
                    checked = settings.highContrast,
                    onCheckedChange = { vm.updateSettings { s -> s.copy(highContrast = it) } },
                    testTag = "toggle_high_contrast"
                )
                SettingSwitchRow(
                    title = "Reduced Animation",
                    subtitle = "Calmer water shimmer and gentler motion",
                    checked = settings.reducedMotion,
                    onCheckedChange = { vm.updateSettings { s -> s.copy(reducedMotion = it) } },
                    testTag = "toggle_reduced_motion"
                )
            }
        }

        // Audio
        item {
            CozyCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Cozy Audio", style = MaterialTheme.typography.titleMedium)
                }
                SettingSwitchRow(
                    title = "Sound Effects",
                    subtitle = "Gentle synthesized pops, chimes, and placement taps",
                    checked = settings.soundEffectsEnabled,
                    onCheckedChange = { vm.updateSettings { s -> s.copy(soundEffectsEnabled = it) } },
                    testTag = "toggle_sfx"
                )
                SettingSwitchRow(
                    title = "Background Music",
                    subtitle = "Soft offline synthesized island melody loop",
                    checked = settings.musicEnabled,
                    onCheckedChange = { vm.updateSettings { s -> s.copy(musicEnabled = it) } },
                    testTag = "toggle_music"
                )
            }
        }

        // Manual Local Backup & Restore
        item {
            CozyCard {
                Text("Manual Backup & Restore", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Export all pixel artwork, animations, characters, houses, relationships, and logs into a single private JSON file you own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { backupExportLauncher.launch("pixel_island_backup.json") },
                        modifier = Modifier.weight(1f).testTag("backup_export_btn")
                    ) {
                        Icon(Icons.Rounded.FileDownload, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f).testTag("backup_restore_btn")
                    ) {
                        Icon(Icons.Rounded.FileUpload, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // Local-First Privacy Promise
        item {
            CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("Privacy & Data Ownership", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "• Created with vibe-coding assistance.\n" +
                        "• All artwork, animations, characters, and islands you make stay strictly on your device—nothing is ever uploaded to any server or used for AI training.\n" +
                        "• 100% local-first offline SQLite database with zero accounts, zero cloud sync, and zero ads.\n" +
                        "• Zero generative AI runs inside the game—all simulation, weather, and export features use conventional programmed logic.\n" +
                        "• Exports and shares only happen when you tap Save or Share yourself.\n" +
                        "• Starter pixel assets are programmatically generated modular placeholders and can be freely edited or replaced.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
