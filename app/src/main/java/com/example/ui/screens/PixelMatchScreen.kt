package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MatchCanvasSize
import com.example.data.model.MatchDifficulty
import com.example.data.model.PixelMatchChallenge
import com.example.data.model.PixelMatchRewardCatalog
import com.example.graphics.PixelMatchImageProcessor
import com.example.security.SecurityGuards
import com.example.simulation.PixelMatchEngine
import com.example.ui.components.CozyCard
import com.example.ui.components.CozyDropdownSelector
import com.example.ui.components.RawPixelFrameImage
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SunlitGold
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hub for the Pixel Matching mini-game embedded directly in Pixel Island Studio.
 * Contains Challenges (built-in), My Collection (custom + photo uploads), Rewards
 * (integrated with existing inventory, palettes, collectibles & Shells), Upload, and Free Draw.
 */
@Composable
fun PixelMatchScreen(
    vm: PixelIslandViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.pixelMatchState.collectAsStateWithLifecycle()

    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Challenges, 1 = Collection, 2 = Rewards
    var activeChallenge by remember { mutableStateOf<PixelMatchChallenge?>(null) }
    var inFreeDrawMode by remember { mutableStateOf(false) }

    var difficultyFilter by remember { mutableStateOf<MatchDifficulty?>(null) }
    var sizeFilter by remember { mutableStateOf<MatchCanvasSize?>(null) }
    var folderFilter by remember { mutableStateOf<String?>(null) }

    var pendingImportBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renameTarget by remember { mutableStateOf<PixelMatchChallenge?>(null) }
    var moveTarget by remember { mutableStateOf<PixelMatchChallenge?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                            SecurityGuards.readBytesWithLimit(stream, SecurityGuards.MAX_IMAGE_IMPORT_BYTES)
                        } ?: return@runCatching null
                        if (!PixelMatchImageProcessor.isSupportedUploadFormat(bytes)) {
                            throw IllegalArgumentException("Please pick a PNG, JPG, or WEBP image.")
                        }
                        PixelMatchImageProcessor.decodeUploadSafely(bytes, maxWorkingDim = 1024)
                    }
                }
                res.onSuccess { bmp ->
                    if (bmp != null) {
                        pendingImportBitmap = bmp
                    } else {
                        vm.emitToast("Image could not be loaded (unsupported format or too large).")
                    }
                }.onFailure { err ->
                    vm.emitToast(err.message ?: "Could not open image.")
                }
            }
        }
    }

    // Play / Free Draw Workspace
    if (activeChallenge != null || inFreeDrawMode) {
        PixelMatchPlayScreen(
            vm = vm,
            challenge = if (inFreeDrawMode) null else activeChallenge,
            onBack = {
                activeChallenge = null
                inFreeDrawMode = false
            },
            modifier = modifier
        )
        return
    }

    if (onBack != null) {
        BackHandler { onBack() }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (onBack != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pm_back_to_studio_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Art Studio"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pixel Match Easel", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Art Studio • Challenges, photo uploads & Free Draw",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        // Quick Action Banner: Upload Image + Free Draw
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).testTag("pm_upload_image_btn")
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Image", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { inFreeDrawMode = true },
                    modifier = Modifier.weight(1f).testTag("pm_free_draw_btn")
                ) {
                    Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Free Draw", maxLines = 1)
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = activeSubTab) {
            Tab(
                selected = activeSubTab == 0,
                onClick = { activeSubTab = 0 },
                text = { Text("Challenges", maxLines = 1) },
                icon = { Icon(Icons.Rounded.GridView, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("pm_tab_challenges")
            )
            Tab(
                selected = activeSubTab == 1,
                onClick = { activeSubTab = 1 },
                text = { Text("Saved (${state.customChallenges.size})", maxLines = 1) },
                icon = { Icon(Icons.Rounded.Image, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("pm_tab_collection")
            )
            Tab(
                selected = activeSubTab == 2,
                onClick = { activeSubTab = 2 },
                text = { Text("Rewards", maxLines = 1) },
                icon = { Icon(Icons.Rounded.CardGiftcard, null, Modifier.size(16.dp)) },
                modifier = Modifier.testTag("pm_tab_rewards")
            )
        }

        when (activeSubTab) {
            0 -> {
                // Built-in Challenges across Beginner / Intermediate / Advanced / Expert
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CozyDropdownSelector(
                        selectedLabel = difficultyFilter?.label ?: "All Levels",
                        options = listOf<MatchDifficulty?>(null) + MatchDifficulty.entries,
                        selectedOption = difficultyFilter,
                        optionLabel = { it?.label ?: "All Levels" },
                        onSelect = { difficultyFilter = it },
                        prefix = "Level:",
                        buttonTestTag = "pm_diff_filter_dropdown",
                        modifier = Modifier.weight(1f)
                    )
                    CozyDropdownSelector(
                        selectedLabel = sizeFilter?.label ?: "All Sizes",
                        options = listOf<MatchCanvasSize?>(null) + MatchCanvasSize.entries,
                        selectedOption = sizeFilter,
                        optionLabel = { it?.label ?: "All Sizes" },
                        onSelect = { sizeFilter = it },
                        prefix = "Size:",
                        buttonTestTag = "pm_size_filter_dropdown",
                        modifier = Modifier.weight(1f)
                    )
                }

                val filtered = remember(difficultyFilter, sizeFilter) {
                    PixelMatchEngine.builtInChallenges.filter { c ->
                        (difficultyFilter == null || c.difficultyEnum() == difficultyFilter) &&
                            (sizeFilter == null || c.width == sizeFilter?.dim)
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(152.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        PixelMatchChallengeCard(
                            challenge = item,
                            bestScore = state.bestScoresByChallengeId[item.id] ?: 0,
                            bestStars = state.bestStarsByChallengeId[item.id] ?: 0,
                            onPlay = { activeChallenge = item },
                            onRename = null,
                            onMoveFolder = null,
                            onDelete = null
                        )
                    }
                }
            }

            1 -> {
                // Personal Collection: folders, rename, organize, replay, delete
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = folderFilter == null,
                        onClick = { folderFilter = null },
                        label = { Text("All") }
                    )
                    state.folders.forEach { folder ->
                        FilterChip(
                            selected = folderFilter == folder,
                            onClick = { folderFilter = folder },
                            label = { Text(folder) }
                        )
                    }
                    IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.testTag("pm_new_folder_btn")) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Add folder")
                    }
                }

                val list = remember(state.customChallenges, folderFilter) {
                    state.customChallenges.filter { folderFilter == null || it.folder == folderFilter }
                }
                if (list.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                Icons.Rounded.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text("No custom challenges yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Upload a PNG, JPG, or WEBP photo—or save a Free Draw sketch—to build your personal collection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(156.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(list, key = { it.id }) { item ->
                            PixelMatchChallengeCard(
                                challenge = item,
                                bestScore = state.bestScoresByChallengeId[item.id] ?: item.bestScore,
                                bestStars = state.bestStarsByChallengeId[item.id] ?: item.bestStars,
                                onPlay = { activeChallenge = item },
                                onRename = { renameTarget = item },
                                onMoveFolder = { moveTarget = item },
                                onDelete = { vm.deletePixelMatchChallenge(item.id) }
                            )
                        }
                    }
                }
            }

            2 -> {
                val completed = state.completedChallengeCount()
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        CozyCard {
                            Text("Pixel Match Progression", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Completed $completed challenge${if (completed == 1) "" else "s"} • Earn existing Shells, furniture, accessories, palettes & pins!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.unlockedCollectibles.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Collectibles: ${state.unlockedCollectibles.joinToString("  •  ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    lazyItems(PixelMatchRewardCatalog.all, key = { it.id }) { reward ->
                        val claimed = reward.id in state.claimedRewardIds
                        CozyCard(
                            containerColor = if (claimed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (claimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                                    contentDescription = if (claimed) "Unlocked" else "Locked reward",
                                    tint = if (claimed) MeadowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(reward.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${reward.kind.label} • ${reward.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val req = buildString {
                                        append("Complete ${reward.requiredCompleted}")
                                        reward.requiredDifficulty?.let { append(" (incl. ${it.label}+)") }
                                        if (reward.shellReward > 0) append(" • +${reward.shellReward} Shells")
                                    }
                                    Text(
                                        if (claimed) "Unlocked!" else req,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (claimed) MeadowGreen else MaterialTheme.colorScheme.primary
                                    )
                                    if (!claimed) {
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (completed.toFloat() / reward.requiredCompleted.toFloat()).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Image Upload Converter Dialog
    pendingImportBitmap?.let { bmp ->
        PixelMatchImageImportDialog(
            sourceBitmap = bmp,
            folders = state.folders,
            onDismiss = {
                pendingImportBitmap = null
            },
            onSave = { name, folder, result, playNow ->
                scope.launch {
                    val originalPng = withContext(Dispatchers.IO) {
                        PixelMatchImageProcessor.encodePreservedOriginalPng(bmp)
                    }
                    val saved = vm.saveCustomPixelMatchChallenge(
                        name = name,
                        folder = folder,
                        width = result.width,
                        height = result.height,
                        pixels = result.pixels,
                        paletteArgb = result.palette,
                        originalPngBytes = originalPng
                    )
                    pendingImportBitmap = null
                    if (playNow) {
                        activeChallenge = saved
                    } else {
                        activeSubTab = 1
                    }
                }
            }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        var draft by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Challenge") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(60) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.renamePixelMatchChallenge(target.id, draft)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    // Move Folder Dialog
    moveTarget?.let { target ->
        var picked by remember(target.id) { mutableStateOf(target.folder) }
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("Move to Folder") },
            text = {
                CozyDropdownSelector(
                    selectedLabel = picked,
                    options = state.folders,
                    selectedOption = picked,
                    optionLabel = { it },
                    onSelect = { picked = it },
                    prefix = "Folder:",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.movePixelMatchChallengeToFolder(target.id, picked)
                    moveTarget = null
                }) { Text("Move") }
            },
            dismissButton = { TextButton(onClick = { moveTarget = null }) { Text("Cancel") } }
        )
    }

    // Add Folder Dialog
    if (showNewFolderDialog) {
        var folderDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Collection Folder") },
            text = {
                OutlinedTextField(
                    value = folderDraft,
                    onValueChange = { folderDraft = it.take(32) },
                    label = { Text("Folder Name") },
                    placeholder = { Text("e.g. Pets or Food") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.addPixelMatchFolder(folderDraft)
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PixelMatchChallengeCard(
    challenge: PixelMatchChallenge,
    bestScore: Int,
    bestStars: Int,
    onPlay: () -> Unit,
    onRename: (() -> Unit)?,
    onMoveFolder: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val px = remember(challenge.id, challenge.encodedPixels) { challenge.decodedPixels() }
    CozyCard(
        onClick = onPlay,
        modifier = Modifier.testTag("pm_card_${challenge.id}")
    ) {
        RawPixelFrameImage(
            cacheKey = "pm_thumb_${challenge.id}",
            width = challenge.width,
            height = challenge.height,
            pixels = px,
            contentDescription = challenge.name,
            showCheckerboard = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(6.dp))
        )
        Spacer(Modifier.height(6.dp))
        Text(
            challenge.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DifficultyBadge(challenge.difficultyEnum())
            Text(
                "${challenge.width}×${challenge.height} • ${challenge.paletteArgb.size}c",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (bestScore > 0) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(3) { idx ->
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (idx < bestStars) SunlitGold else MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text("Best $bestScore%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (onRename != null || onMoveFolder != null || onDelete != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                onRename?.let {
                    IconButton(onClick = it) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename ${challenge.name}", modifier = Modifier.size(18.dp))
                    }
                }
                onMoveFolder?.let {
                    IconButton(onClick = it) {
                        Icon(Icons.Rounded.DriveFileMove, contentDescription = "Move ${challenge.name}", modifier = Modifier.size(18.dp))
                    }
                }
                onDelete?.let {
                    IconButton(onClick = it) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${challenge.name}", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
