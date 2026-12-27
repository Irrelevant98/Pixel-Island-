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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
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
import com.example.ui.components.AnimatedAssetSprite
import com.example.ui.components.CozyCard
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

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pixel Art, 1 = Animations, 2 = 8-Bit Music
    var editingChipTrack by remember { mutableStateOf<ChipTrack?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAssetCat by remember { mutableStateOf<AssetCategory?>(null) }
    var selectedAnimCat by remember { mutableStateOf<AnimationCategory?>(null) }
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
                            "Draw sprites, animate & make 8-bit sounds — offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Art (${assets.size})", maxLines = 1) },
                        icon = { Icon(Icons.Rounded.Brush, null, Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Anim (${animations.size})", maxLines = 1) },
                        icon = { Icon(Icons.Rounded.Movie, null, Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Music (${chipLibrary.tracks.size})", maxLines = 1) },
                        icon = { Icon(Icons.Rounded.MusicNote, null, Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("studio_tab_music")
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedAssetCat == null,
                    onClick = { selectedAssetCat = null },
                    label = { Text("All") }
                )
                AssetCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedAssetCat == cat,
                        onClick = { selectedAssetCat = if (selectedAssetCat == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }
            val filteredAssets = remember(assets, searchQuery, selectedAssetCat) {
                assets.filter { a ->
                    val qOk = searchQuery.isBlank() || a.name.contains(searchQuery.trim(), ignoreCase = true)
                    val cOk = selectedAssetCat == null || a.category == selectedAssetCat
                    qOk && cOk
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(146.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredAssets, key = { it.id }) { asset ->
                    CozyCard(
                        onClick = { vm.openPixelAsset(asset.id) },
                        modifier = Modifier.testTag("studio_asset_${asset.id}")
                    ) {
                        PixelSpriteImage(
                            asset = asset,
                            contentDescription = asset.name,
                            showCheckerboard = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(asset.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                onClick = { vm.duplicatePixelAsset(asset) },
                                modifier = Modifier.testTag("studio_dup_asset_${asset.id}")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, "Duplicate ${asset.name}", Modifier.size(18.dp))
                            }
                            if (!asset.isStarter) {
                                IconButton(onClick = { vm.deletePixelAsset(asset.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete ${asset.name}", Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedAnimCat == null,
                    onClick = { selectedAnimCat = null },
                    label = { Text("All") }
                )
                AnimationCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedAnimCat == cat,
                        onClick = { selectedAnimCat = if (selectedAnimCat == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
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
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AssetCategory.entries.size) { idx ->
                            val c = AssetCategory.entries[idx]
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
                        }
                    }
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
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AnimationCategory.entries.size) { idx ->
                            val c = AnimationCategory.entries[idx]
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
                        }
                    }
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
