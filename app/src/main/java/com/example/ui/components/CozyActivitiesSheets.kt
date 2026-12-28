package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CharacterEntity
import com.example.data.model.CozyRecipe
import com.example.data.model.CropType
import com.example.data.model.GardenPlot
import com.example.data.model.IslandSlotSummary
import com.example.data.model.PantryLabels
import com.example.simulation.CozyActivitiesEngine
import kotlinx.coroutines.delay

@Composable
fun GardenPlotDialog(
    tileX: Int,
    tileY: Int,
    existingPlot: GardenPlot?,
    onPlant: (CropType) -> Unit,
    onWater: (String) -> Unit,
    onHarvest: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(existingPlot?.id) {
        while (existingPlot != null) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingPlot == null) "Plant Garden Plot 🌱" else "${existingPlot.cropType.ripeEmoji} ${existingPlot.cropType.label}") },
        text = {
            if (existingPlot == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pick seeds to plant at ($tileX, $tileY). Watering makes them grow twice as fast!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(CropType.entries, key = { it.name }) { crop ->
                            Surface(
                                onClick = {
                                    onPlant(crop)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("plant_crop_${crop.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(crop.ripeEmoji, fontSize = 22.sp)
                                        Column {
                                            Text(crop.label, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${crop.growthMs / 1000L}s grow • +${crop.sellValue} Shells",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text("Plant", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            } else {
                val progress = CozyActivitiesEngine.computeCropProgress(existingPlot, nowMs)
                val ripe = progress >= 1f
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        when {
                            ripe -> "Ready to harvest! 🎉"
                            existingPlot.watered -> "Watered & growing quickly! 💧"
                            else -> "Growing slowly — tap Water for 2× speed!"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${(progress * 100).toInt()}% grown",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (ripe) {
                            Button(
                                onClick = {
                                    onHarvest(existingPlot.id)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f).testTag("garden_harvest_btn")
                            ) {
                                Text("Harvest ${existingPlot.cropType.ripeEmoji}")
                            }
                        } else if (!existingPlot.watered) {
                            Button(
                                onClick = { onWater(existingPlot.id) },
                                modifier = Modifier.weight(1f).testTag("garden_water_btn")
                            ) {
                                Text("Water 💧")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onRemove(existingPlot.id)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("garden_clear_btn")
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun CookingCraftingDialog(
    pantry: Map<String, Int>,
    characters: List<CharacterEntity>,
    onCraft: (CozyRecipe) -> Unit,
    onGiftToCharacter: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Recipes, 1 = Pantry
    var selectedRecipientId by remember { mutableStateOf(characters.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cozy Kitchen & Craft 🍲") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Recipes (${CozyRecipe.entries.size})") },
                        modifier = Modifier.testTag("cozy_tab_recipes")
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Pantry (${pantry.values.sum()})") },
                        modifier = Modifier.testTag("cozy_tab_pantry")
                    )
                }

                if (tab == 0) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(CozyRecipe.entries, key = { it.id }) { recipe ->
                            val ready = CozyActivitiesEngine.canCraft(recipe, pantry)
                            val ingText = recipe.ingredients.entries.joinToString(", ") { (k, needed) ->
                                if (k == "any_fish") {
                                    "Any Fish (${CozyActivitiesEngine.totalFishCount(pantry)}/$needed)"
                                } else {
                                    "${PantryLabels.emojiFor(k)} ${PantryLabels.labelFor(k)} (${pantry[k] ?: 0}/$needed)"
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (ready) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${recipe.emoji} ${recipe.label}", style = MaterialTheme.typography.titleSmall)
                                        Text(ingText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("+${recipe.shellReward} Shells", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Button(
                                        onClick = { onCraft(recipe) },
                                        enabled = ready,
                                        modifier = Modifier.testTag("craft_recipe_${recipe.id}")
                                    ) {
                                        Text("Make")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (characters.isNotEmpty()) {
                        Text("Gift to:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(characters, key = { it.id }) { ch ->
                                FilterChip(
                                    selected = selectedRecipientId == ch.id,
                                    onClick = { selectedRecipientId = ch.id },
                                    label = { Text(ch.name) }
                                )
                            }
                        }
                    }
                    val owned = pantry.entries.filter { it.value > 0 }.sortedBy { it.key }
                    if (owned.isEmpty()) {
                        Text(
                            "Your pantry is empty! Fish in rivers or the ocean, plant garden plots, or pick up beach shells.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(owned, key = { it.key }) { (key, count) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${PantryLabels.emojiFor(key)} ${PantryLabels.labelFor(key)} ×$count", style = MaterialTheme.typography.bodyMedium)
                                        val recipient = selectedRecipientId
                                        if (recipient != null) {
                                            OutlinedButton(
                                                onClick = { onGiftToCharacter(recipient, key) },
                                                modifier = Modifier.testTag("gift_pantry_$key")
                                            ) {
                                                Text("Gift")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun BulletinBoardDialog(
    characters: List<CharacterEntity>,
    birthdays: Map<String, String>,
    seasonLabel: String,
    weatherLabel: String,
    onDismiss: () -> Unit
) {
    val events = remember(characters, birthdays) {
        CozyActivitiesEngine.buildBulletinEvents(characters, birthdays)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Island Bulletin Board 📌") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Season: $seasonLabel  •  Weather: $weatherLabel",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(events, key = { it.id }) { ev ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (ev.daysAway == 0) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (ev.daysAway == 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(ev.emoji, fontSize = 24.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                    Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(ev.dateLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (ev.daysAway == 0) "Today!" else "In ${ev.daysAway}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ev.daysAway == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun IslandSlotsDialog(
    activeSlotIndex: Int,
    summaries: List<IslandSlotSummary>,
    currentWidth: Int,
    currentHeight: Int,
    onSaveSlot: (Int, String) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onRenameSlot: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingSlot by remember { mutableStateOf<Int?>(null) }
    var renameText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved Island Slots 🏝️") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Current map: ${currentWidth}×${currentHeight}. Switch between up to 3 saved islands anytime (villagers & items stay safe!).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                (1..3).forEach { slotIdx ->
                    val meta = summaries.firstOrNull { it.slotIndex == slotIdx }
                    val isActive = slotIdx == activeSlotIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            if (isActive) 2.dp else 1.dp,
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("island_slot_card_$slotIdx")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    meta?.name ?: "Slot $slotIdx (Empty)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (isActive) {
                                    Text("Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (meta != null) {
                                Text(
                                    "${meta.width}×${meta.height} • ${meta.objectCount} placed items",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (editingSlot == slotIdx) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = renameText,
                                        onValueChange = { renameText = it },
                                        singleLine = true,
                                        label = { Text("Slot Name") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = {
                                        if (meta != null) onRenameSlot(slotIdx, renameText)
                                        else onSaveSlot(slotIdx, renameText)
                                        editingSlot = null
                                    }) {
                                        Text("OK")
                                    }
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { onSaveSlot(slotIdx, meta?.name ?: "Island $slotIdx") },
                                        modifier = Modifier.testTag("save_slot_btn_$slotIdx")
                                    ) {
                                        Text("Save")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onLoadSlot(slotIdx)
                                            onDismiss()
                                        },
                                        enabled = meta != null,
                                        modifier = Modifier.testTag("load_slot_btn_$slotIdx")
                                    ) {
                                        Text("Load")
                                    }
                                    TextButton(onClick = {
                                        renameText = meta?.name ?: "Island $slotIdx"
                                        editingSlot = slotIdx
                                    }) {
                                        Text("Rename")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
