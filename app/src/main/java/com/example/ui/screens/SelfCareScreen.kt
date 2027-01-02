package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AssetCategory
import com.example.data.model.GameMode
import com.example.data.model.IslandSizePreset
import com.example.data.model.SelfCareCategoryId
import com.example.data.seed.StarterAssets
import com.example.ui.components.AssetCategoryDropdown
import com.example.ui.components.CozyCard
import com.example.ui.components.PixelSpriteImage
import com.example.ui.theme.SunlitGold
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.delay

@Composable
fun SelfCareScreen(
    vm: PixelIslandViewModel,
    modifier: Modifier = Modifier
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val logs by vm.selfCareLogs.collectAsStateWithLifecycle()
    val configs by vm.selfCareConfigs.collectAsStateWithLifecycle()
    val customActivities by vm.customSelfCareActivities.collectAsStateWithLifecycle()
    val unlocked by vm.unlockedItems.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()

    val gameMode = runCatching { GameMode.valueOf(settings.gameMode) }.getOrDefault(GameMode.HYBRID)
    val configMap = remember(configs) { configs.associate { it.categoryId to it.enabled } }
    val assetMap = remember(assets) { assets.associateBy { it.id } }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Self-Care, 1 = Island Shop
    var showManageCategories by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var quickNote by remember { mutableStateOf("") }

    // Optional gentle walk/rest break timer (zero permissions, completely optional!)
    var timerRunning by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000L)
            timerSeconds++
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Self-Care & Shop", style = MaterialTheme.typography.headlineSmall)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (gameMode == GameMode.SANDBOX) "∞ Sandbox" else "${settings.shells} Shells",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    // Instant Mode Switcher (switch anytime without losing progress!)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameMode.entries.forEach { mode ->
                            FilterChip(
                                selected = gameMode == mode,
                                onClick = { vm.setGameMode(mode) },
                                label = { Text(mode.label) },
                                leadingIcon = {
                                    Icon(
                                        when (mode) {
                                            GameMode.SANDBOX -> Icons.Rounded.AllInclusive
                                            GameMode.SELF_CARE -> Icons.Rounded.VolunteerActivism
                                            GameMode.HYBRID -> Icons.Rounded.AutoAwesome
                                        },
                                        null,
                                        Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Optional Care") }, icon = { Icon(Icons.Rounded.VolunteerActivism, null, Modifier.size(18.dp)) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Island Shop") }, icon = { Icon(Icons.Rounded.ShoppingBag, null, Modifier.size(18.dp)) })
                }
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    CozyCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)) {
                        Text("Zero-Pressure Philosophy", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "No streaks, no daily logins, no penalties, no leaderboards, and walking is never required. Take breaks whenever you need—your island will always wait warmly.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showManageCategories = !showManageCategories }) {
                                Text(if (showManageCategories) "Done" else "Toggle")
                            }
                            OutlinedButton(
                                onClick = { showAddCustomDialog = true },
                                modifier = Modifier.testTag("add_custom_care_btn")
                            ) {
                                Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Custom")
                            }
                            Button(onClick = { vm.collectBonusShell() }) {
                                Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp), tint = SunlitGold)
                                Spacer(Modifier.width(4.dp))
                                Text("+15")
                            }
                        }
                    }
                }

                // Optional note box + gentle walk/rest timer
                item {
                    CozyCard {
                        OutlinedTextField(
                            value = quickNote,
                            onValueChange = { quickNote = it },
                            label = { Text("Optional private note (stays on-device)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val mins = timerSeconds / 60
                            val secs = timerSeconds % 60
                            Text("Optional Movement/Rest Timer: %02d:%02d".format(mins, secs), style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { timerRunning = !timerRunning }) {
                                    Text(if (timerRunning) "Pause" else "Start")
                                }
                                if (timerSeconds > 0) {
                                    Button(onClick = {
                                        timerRunning = false
                                        vm.logSelfCareActivity(SelfCareCategoryId.RESTING, "Mindful timer (${mins}m ${secs}s)")
                                        timerSeconds = 0
                                    }) { Text("Log") }
                                }
                            }
                        }
                    }
                }

                val catsToDisplay = if (showManageCategories) {
                    SelfCareCategoryId.entries
                } else {
                    SelfCareCategoryId.entries.filter { configMap[it.name] ?: true }
                }

                items(catsToDisplay, key = { it.name }) { cat ->
                    val enabled = configMap[cat.name] ?: true
                    CozyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.label, style = MaterialTheme.typography.titleSmall)
                                Text(cat.gentlePrompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("+${cat.baseReward} Shells when logged", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (showManageCategories) {
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { vm.toggleSelfCareCategory(cat, it) }
                                )
                            } else {
                                Button(
                                    onClick = {
                                        vm.logSelfCareActivity(cat, quickNote)
                                        quickNote = ""
                                    },
                                    modifier = Modifier.testTag("log_care_${cat.name.lowercase()}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log")
                                }
                            }
                        }
                    }
                }

                val customToDisplay = if (showManageCategories) {
                    customActivities
                } else {
                    customActivities.filter { it.enabled }
                }

                items(customToDisplay, key = { it.id }) { item ->
                    CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.label} (Custom)", style = MaterialTheme.typography.titleSmall)
                                Text(item.gentlePrompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("+${item.rewardShells} Shells when logged", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (showManageCategories) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = item.enabled,
                                        onCheckedChange = { vm.toggleCustomSelfCareActivity(item.id, it) }
                                    )
                                    IconButton(onClick = { vm.deleteCustomSelfCareActivity(item.id) }) {
                                        Icon(Icons.Rounded.Delete, "Delete ${item.label}", Modifier.size(18.dp))
                                    }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        vm.logCustomSelfCareActivity(item, quickNote)
                                        quickNote = ""
                                    },
                                    modifier = Modifier.testTag("log_custom_care_${item.id}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log")
                                }
                            }
                        }
                    }
                }

                if (logs.isNotEmpty()) {
                    item {
                        Text("Recent Cozy Notes (${logs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(logs.take(15), key = { it.id }) { log ->
                        val cat = runCatching { SelfCareCategoryId.valueOf(log.categoryId) }.getOrNull()
                        val displayLabel = cat?.label ?: log.categoryId.removePrefix("CUSTOM:")
                        CozyCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(displayLabel, style = MaterialTheme.typography.titleSmall)
                                    Text(log.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("+${log.shellsEarned}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                IconButton(onClick = { vm.deleteSelfCareLog(log.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete note", Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            var shopCategoryFilter by remember { mutableStateOf<AssetCategory?>(null) }
            val shopCategories = remember {
                StarterAssets.starterShopItems.map { it.category }.distinct()
            }
            val shopCounts = remember {
                StarterAssets.starterShopItems.groupingBy { it.category }.eachCount()
            }
            val filteredShopItems = remember(shopCategoryFilter) {
                if (shopCategoryFilter == null) StarterAssets.starterShopItems
                else StarterAssets.starterShopItems.filter { it.category == shopCategoryFilter }
            }
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    var pendingSize by remember { mutableStateOf<IslandSizePreset?>(null) }
                    CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Island Size", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Current size: ${settings.islandWidth}×${settings.islandHeight} tiles (up to 36×26)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Button(onClick = { vm.expandIsland() }) {
                                    Icon(Icons.Rounded.OpenInFull, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (gameMode == GameMode.SANDBOX) "Free" else "100")
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(IslandSizePreset.entries, key = { "sc_sz_${it.name}" }) { preset ->
                                    val isCurrent = settings.islandWidth == preset.width && settings.islandHeight == preset.height
                                    FilterChip(
                                        selected = isCurrent,
                                        onClick = { if (!isCurrent) pendingSize = preset },
                                        label = { Text("${preset.emoji} ${preset.label} ${preset.sizeLabel}") },
                                        modifier = Modifier.testTag("shop_island_size_${preset.name}")
                                    )
                                }
                            }
                        }
                    }
                    val chosen = pendingSize
                    if (chosen != null) {
                        AlertDialog(
                            onDismissRequest = { pendingSize = null },
                            title = { Text("Switch to ${chosen.emoji} ${chosen.label} (${chosen.sizeLabel})?") },
                            text = {
                                Text(
                                    "${chosen.subtitle}. Your buildings, terrain, and villagers will stay centered and safe!",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        vm.resizeIsland(chosen)
                                        pendingSize = null
                                    },
                                    modifier = Modifier.testTag("shop_confirm_island_size_btn")
                                ) { Text("Resize Island") }
                            },
                            dismissButton = {
                                TextButton(onClick = { pendingSize = null }) { Text("Cancel") }
                            }
                        )
                    }
                }
                item {
                    AssetCategoryDropdown(
                        selectedCategory = shopCategoryFilter,
                        categories = shopCategories,
                        counts = shopCounts,
                        onSelect = { shopCategoryFilter = it },
                        prefix = "Filter:",
                        buttonTestTag = "shop_category_dropdown",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(filteredShopItems, key = { it.id }) { item ->
                    val isUnlocked = gameMode == GameMode.SANDBOX || item.id in unlocked || item.price == 0
                    val isEasel = item.id == com.example.data.model.PIXEL_EASEL_SHOP_ID
                    val needsStudio = isEasel &&
                        gameMode != GameMode.SANDBOX &&
                        com.example.data.model.ART_STUDIO_SHOP_ID !in unlocked
                    CozyCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PixelSpriteImage(assetMap[item.assetId], item.name, Modifier.size(48.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall)
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (isEasel) "Art Studio • ${item.category.label}" else item.category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            when {
                                isUnlocked -> {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text("Unlocked", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                                needsStudio -> {
                                    TextButton(onClick = { vm.buyShopItem(item) }) {
                                        Text("Need Studio")
                                    }
                                }
                                else -> {
                                    Button(onClick = { vm.buyShopItem(item) }) {
                                        Text("${item.price} Shells")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomDialog) {
        var label by remember { mutableStateOf("") }
        var prompt by remember { mutableStateOf("") }
        var reward by remember { mutableFloatStateOf(20f) }
        AlertDialog(
            onDismissRequest = { showAddCustomDialog = false },
            title = { Text("New Custom Self-Care Activity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Activity Name") },
                        placeholder = { Text("e.g. Water indoor plants") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Gentle Prompt (optional)") },
                        placeholder = { Text("Take a calm moment") },
                        singleLine = true
                    )
                    Text("Shell Reward: +${reward.toInt()} Shells", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = reward,
                        onValueChange = { reward = it },
                        valueRange = 5f..100f
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.addCustomSelfCareActivity(label, prompt, reward.toInt())
                        showAddCustomDialog = false
                    },
                    enabled = label.isNotBlank()
                ) { Text("Add Activity") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomDialog = false }) { Text("Cancel") }
            }
        )
    }
}
