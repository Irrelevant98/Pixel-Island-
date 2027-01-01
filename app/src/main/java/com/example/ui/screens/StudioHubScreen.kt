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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.ChipTrack
import com.example.audio.ChipWaveform
import com.example.data.model.AnimationCategory
import com.example.data.model.AssetCategory
import com.example.data.model.PixelAsset
import com.example.ui.components.AnimatedAssetSprite
import com.example.ui.components.AssetCategoryDropdown
import com.example.ui.components.AssetCategoryGroup
import com.example.ui.components.CollapsibleAssetSection
import com.example.ui.components.CozyCard
import com.example.ui.components.CozyDropdownSelector
import com.example.ui.components.PixelSpriteImage
import com.example.viewmodel.PixelIslandViewModel

@Composable
fun StudioHubScreen(
    vm: PixelIslandViewModel,
    modifier: Modifier = Modifier
) {
    val assets by vm.assets.collectAsStateWithLifecycle()
    val animations by vm.animations.collectAsStateWithLifecycle()
    val chipLibrary by vm.chipLibrary.collectAsStateWithLifecycle()
    val activeAssetId by vm.activePixelAssetId.collectAsStateWithLifecycle()
    val activeAnimId by vm.activeAnimationId.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pixel Art, 1 = Animations, 2 = 8-Bit Music, 3 = Pixel Match
    var editingChipTrack by remember { mutableStateOf<ChipTrack?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAssetCat by remember { mutableStateOf<AssetCategory?>(null) }
    var selectedAnimCat by remember { mutableStateOf<AnimationCategory?>(null) }
    var groupByCategory by remember { mutableStateOf(true) }
    var expandedGroups by remember { mutableStateOf(setOf(AssetCategoryGroup.BUILDINGS_FURNITURE)) }
    var showNewAssetDialog by remember { mutableStateOf(false) }
    var showNewAnimDialog by remember { mutableStateOf(false) }

    // Sub-screen editors
    val editingAsset = activeAssetId?.let { id -> assets.firstOrNull { it.id == id } }
    if (editingAsset != null) {
        PixelEditorScreen(
            vm = vm,
            initialAsset = editingAsset,
            onBack = { vm.openPixelAsset(null) },
            onCreateAnimation = { source ->
                vm.openPixelAsset(null)
                vm.createAnimationFromAsset("${source.name} Anim", AnimationCategory.IDLE, source)
            },
            modifier = modifier
        )
        return
    }

    val editingAnim = activeAnimId?.let { id -> animations.firstOrNull { it.id == id } }
    if (editingAnim != null) {
        AnimationEditorScreen(
            vm = vm,
            initialProject = editingAnim,
            onBack = { vm.openAnimation(null) },
            modifier = modifier
        )
        return
    }

    if (selectedTab == 2 && editingChipTrack != null) {
        ChipMusicLibraryTab(
            vm = vm,
            editingTrack = editingChipTrack,
            onEditTrack = { editingChipTrack = it },
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pixel Island Studio", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            if (selectedTab == 3) {
                                "Match pixel art, upload photos & free draw."
                            } else {
                                "Draw sprites, animate & make 8-bit sounds — offline."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selectedTab != 3) {
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                when (selectedTab) {
                                    0 -> showNewAssetDialog = true
                                    1 -> showNewAnimDialog = true
                                    else -> editingChipTrack = ChipTrack(
                                        name = "Cozy Loop",
                                        waveform = ChipWaveform.SQUARE,
                                        bpm = 124,
                                        stepCount = 16,
                                        isSfx = false
                                    )
                                }
                            },
                            modifier = Modifier.testTag("studio_new_btn")
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                    }
                }
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Art (${assets.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Rounded.Brush, null, Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Anim (${animations.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Rounded.Movie, null, Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Music (${chipLibrary.tracks.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Rounded.MusicNote, null, Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("studio_tab_music")
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Match", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        icon = { Icon(Icons.Rounded.GridOn, null, Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("studio_tab_match")
                    )
                }
            }
        }

        if (selectedTab == 2) {
            ChipMusicLibraryTab(
                vm = vm,
                editingTrack = null,
                onEditTrack = { editingChipTrack = it },
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        if (selectedTab == 3) {
            PixelMatchScreen(
                vm = vm,
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        // Search & Category Filters
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (selectedTab == 0) "Search pixel art..." else "Search animations...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("studio_search_input")
        )

        if (selectedTab == 0) {
            val assetCounts = remember(assets) {
                assets.groupingBy { it.category }.eachCount()
            }
            val filteredAssets = remember(assets, searchQuery, selectedAssetCat) {
                assets.filter { a ->
                    val qOk = searchQuery.isBlank() || a.name.contains(searchQuery.trim(), ignoreCase = true)
                    val cOk = selectedAssetCat == null || a.category == selectedAssetCat
                    qOk && cOk
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssetCategoryDropdown(
                    selectedCategory = selectedAssetCat,
                    counts = assetCounts,
                    onSelect = { cat ->
                        selectedAssetCat = cat
                        if (cat != null) {
                            expandedGroups = expandedGroups + AssetCategoryGroup.of(cat)
                        }
                    },
                    prefix = "Category:",
                    buttonTestTag = "studio_asset_category_dropdown",
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = groupByCategory,
                    onClick = { groupByCategory = !groupByCategory },
                    label = { Text(if (groupByCategory) "Grouped" else "Grid", maxLines = 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (groupByCategory) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("studio_toggle_grouped_btn")
                )
            }

            if (groupByCategory && selectedAssetCat == null) {
                val groupedAssets = remember(filteredAssets) {
                    AssetCategoryGroup.entries.mapNotNull { group ->
                        val itemsInGroup = filteredAssets.filter { AssetCategoryGroup.of(it.category) == group }
                        if (itemsInGroup.isEmpty()) null else group to itemsInGroup
                    }
                }
                val isSearching = searchQuery.isNotBlank()
                val allExpanded = groupedAssets.isNotEmpty() && groupedAssets.all { (g, _) -> g in expandedGroups }

                if (!isSearching && groupedAssets.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${groupedAssets.size} groups • ${filteredAssets.size} assets",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                expandedGroups = if (allExpanded) emptySet() else groupedAssets.map { it.first }.toSet()
                            },
                            modifier = Modifier.testTag("studio_expand_collapse_all_btn")
                        ) {
                            Text(if (allExpanded) "Collapse all" else "Expand all")
                        }
                    }
                }

                if (groupedAssets.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("No matching pixel art found.", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Try another search term or pick a different category.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        lazyItems(groupedAssets, key = { "grp_${it.first.name}" }) { (group, groupItems) ->
                            val isExpanded = isSearching || group in expandedGroups
                            CollapsibleAssetSection(
                                title = group.label,
                                subtitle = group.subtitle,
                                count = groupItems.size,
                                expanded = isExpanded,
                                onToggle = {
                                    expandedGroups = if (group in expandedGroups) {
                                        expandedGroups - group
                                    } else {
                                        expandedGroups + group
                                    }
                                },
                                headerTestTag = "studio_group_${group.name}"
                            ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val cols = if (maxWidth >= 540.dp) 3 else 2
                                    val rows = remember(groupItems, cols) { groupItems.chunked(cols) }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        rows.forEach { rowItems ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                rowItems.forEach { asset ->
                                                    StudioAssetCard(
                                                        asset = asset,
                                                        onOpen = { vm.openPixelAsset(asset.id) },
                                                        onDuplicate = { vm.duplicatePixelAsset(asset) },
                                                        onDelete = if (!asset.isStarter) ({ vm.deletePixelAsset(asset.id) }) else null,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                repeat(cols - rowItems.size) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(146.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredAssets, key = { it.id }) { asset ->
                        StudioAssetCard(
                            asset = asset,
                            onOpen = { vm.openPixelAsset(asset.id) },
                            onDuplicate = { vm.duplicatePixelAsset(asset) },
                            onDelete = if (!asset.isStarter) ({ vm.deletePixelAsset(asset.id) }) else null
                        )
                    }
                }
            }
        } else {
            val animCounts = remember(animations) {
                animations.groupingBy { it.category }.eachCount()
            }
            val animOptions: List<AnimationCategory?> = remember {
                listOf<AnimationCategory?>(null) + AnimationCategory.entries
            }
            val selectedAnimLabel = when (selectedAnimCat) {
                null -> "All (${animations.size})"
                else -> "${selectedAnimCat!!.label} (${animCounts[selectedAnimCat] ?: 0})"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CozyDropdownSelector(
                    selectedLabel = selectedAnimLabel,
                    options = animOptions,
                    selectedOption = selectedAnimCat,
                    optionLabel = { it?.label ?: "All Animations" },
                    onSelect = { selectedAnimCat = it },
                    prefix = "Category:",
                    optionCount = { cat -> if (cat == null) animations.size else animCounts[cat] ?: 0 },
                    buttonTestTag = "studio_anim_category_dropdown",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val filteredAnims = remember(animations, searchQuery, selectedAnimCat) {
                animations.filter { a ->
                    val qOk = searchQuery.isBlank() || a.name.contains(searchQuery.trim(), ignoreCase = true)
                    val cOk = selectedAnimCat == null || a.category == selectedAnimCat
                    qOk && cOk
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(154.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredAnims, key = { it.id }) { anim ->
                    CozyCard(onClick = { vm.openAnimation(anim.id) }) {
                        AnimatedAssetSprite(
                            asset = null,
                            animation = anim,
                            contentDescription = anim.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(anim.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${anim.category.label} • ${anim.frames.size}f",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { vm.duplicateAnimationProject(anim) },
                                modifier = Modifier.testTag("studio_dup_anim_${anim.id}")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, "Duplicate ${anim.name}", Modifier.size(18.dp))
                            }
                            IconButton(onClick = { vm.deleteAnimationProject(anim.id) }) {
                                Icon(Icons.Rounded.Delete, "Delete ${anim.name}", Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // New Pixel Art Project Dialog (16x16, 32x32, 64x64, Custom!)
    if (showNewAssetDialog) {
        var name by remember { mutableStateOf("") }
        var sizePreset by remember { mutableStateOf("16") }
        var customW by remember { mutableStateOf("24") }
        var customH by remember { mutableStateOf("24") }
        var cat by remember { mutableStateOf(AssetCategory.FURNITURE) }

        AlertDialog(
            onDismissRequest = { showNewAssetDialog = false },
            title = { Text("New Pixel Art Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Project Name") },
                        placeholder = { Text("e.g. Cozy Mushroom Lamp") },
                        singleLine = true
                    )
                    Text("Canvas Size", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("16", "32", "64", "Custom").forEach { p ->
                            FilterChip(
                                selected = sizePreset == p,
                                onClick = { sizePreset = p },
                                label = { Text(if (p == "Custom") "Custom" else "${p}×${p}") }
                            )
                        }
                    }
                    if (sizePreset == "Custom") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customW,
                                onValueChange = { customW = it.filter(Char::isDigit).take(2) },
                                label = { Text("W (8-64)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = customH,
                                onValueChange = { customH = it.filter(Char::isDigit).take(2) },
                                label = { Text("H (8-64)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    AssetCategoryDropdown(
                        selectedCategory = cat,
                        onSelect = { if (it != null) cat = it },
                        includeAll = false,
                        prefix = null,
                        buttonTestTag = "new_asset_category_dropdown",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val w = if (sizePreset == "Custom") customW.toIntOrNull() ?: 24 else sizePreset.toInt()
                    val h = if (sizePreset == "Custom") customH.toIntOrNull() ?: 24 else sizePreset.toInt()
                    vm.createBlankPixelAsset(name, cat, w, h)
                    showNewAssetDialog = false
                }) { Text("Create Canvas") }
            },
            dismissButton = {
                TextButton(onClick = { showNewAssetDialog = false }) { Text("Cancel") }
            }
        )
    }

    // New Animation Project Dialog
    if (showNewAnimDialog) {
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(AnimationCategory.IDLE) }
        AlertDialog(
            onDismissRequest = { showNewAnimDialog = false },
            title = { Text("New Animation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Animation Name") },
                        singleLine = true
                    )
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    CozyDropdownSelector(
                        selectedLabel = cat.label,
                        options = AnimationCategory.entries,
                        selectedOption = cat,
                        optionLabel = { it.label },
                        onSelect = { cat = it },
                        prefix = null,
                        buttonTestTag = "new_anim_category_dropdown",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.createAnimationFromAsset(name, cat, assets.firstOrNull { it.category == AssetCategory.CHARACTER_SPRITE })
                    showNewAnimDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewAnimDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudioAssetCard(
    asset: PixelAsset,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    CozyCard(
        onClick = onOpen,
        modifier = modifier.testTag("studio_asset_${asset.id}")
    ) {
        PixelSpriteImage(
            asset = asset,
            contentDescription = asset.name,
            showCheckerboard = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            asset.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${asset.category.label} • ${asset.width}×${asset.height}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDuplicate,
                modifier = Modifier.testTag("studio_dup_asset_${asset.id}")
            ) {
                Icon(Icons.Rounded.ContentCopy, "Duplicate ${asset.name}", Modifier.size(18.dp))
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, "Delete ${asset.name}", Modifier.size(18.dp))
                }
            }
        }
    }
}
