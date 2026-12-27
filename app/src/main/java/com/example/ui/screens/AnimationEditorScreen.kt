package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AnimationCategory
import com.example.data.model.AnimationFrame
import com.example.data.model.AnimationProject
import com.example.data.model.EditorTool
import com.example.graphics.Gif89aEncoder
import com.example.graphics.PixelBitmapUtils
import com.example.graphics.PixelUndoRedoStack
import com.example.graphics.ShareUtils
import com.example.ui.components.CheckerboardBackground
import com.example.ui.components.CozyCard
import com.example.ui.components.PixelSpriteImage
import com.example.ui.components.PixelSwatch
import com.example.ui.components.RawPixelFrameImage
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.floor

private data class AnimationSnapshot(
    val activeFrameIdx: Int,
    val frames: List<AnimationFrame>
)

@Composable
fun AnimationEditorScreen(
    vm: PixelIslandViewModel,
    initialProject: AnimationProject,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allPaletteColors by vm.palette.collectAsStateWithLifecycle()
    val paletteNames = remember(allPaletteColors) {
        allPaletteColors.map { it.paletteName }.distinct().ifEmpty { listOf("Cozy") }
    }
    var activePaletteName by remember { mutableStateOf("Cozy") }
    val resolvedPaletteName = if (activePaletteName in paletteNames) activePaletteName else paletteNames.first()
    val paletteColors = remember(allPaletteColors, resolvedPaletteName) {
        allPaletteColors.filter { it.paletteName == resolvedPaletteName }.sortedBy { it.sortOrder }
    }

    val characters by vm.characters.collectAsStateWithLifecycle()
    val allAssets by vm.assets.collectAsStateWithLifecycle()

    var name by remember(initialProject.id) { mutableStateOf(initialProject.name) }
    var category by remember(initialProject.id) { mutableStateOf(initialProject.category) }
    var looping by remember(initialProject.id) { mutableStateOf(initialProject.looping) }
    var assignedTargetId by remember(initialProject.id) { mutableStateOf(initialProject.assignedTargetId) }
    var frames by remember(initialProject.id) {
        mutableStateOf(
            initialProject.frames.map { it.copy(pixels = it.pixels.copyOf()) }.ifEmpty {
                listOf(AnimationFrame("f1", 240, IntArray(initialProject.width * initialProject.height)))
            }
        )
    }
    var activeFrameIdx by remember(initialProject.id) { mutableIntStateOf(0) }
    val safeIdx = activeFrameIdx.coerceIn(0, (frames.size - 1).coerceAtLeast(0))

    val history = remember(initialProject.id) { PixelUndoRedoStack<AnimationSnapshot>(maxDepth = 50) }
    var historyVersion by remember(initialProject.id) { mutableIntStateOf(0) }
    val canUndo = historyVersion >= 0 && history.canUndo
    val canRedo = historyVersion >= 0 && history.canRedo
    val undoCount = if (historyVersion >= 0) history.undoCount else 0
    val redoCount = if (historyVersion >= 0) history.redoCount else 0

    var isDirty by remember(initialProject.id) { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    fun requestBack() {
        if (isDirty) showUnsavedDialog = true else onBack()
    }
    BackHandler { requestBack() }

    var isPlaying by remember { mutableStateOf(true) }
    var previewIdx by remember { mutableIntStateOf(0) }
    var onionSkin by remember { mutableStateOf(true) }
    var activeColor by remember { mutableIntStateOf(0xFF2B2118.toInt()) }
    var tool by remember { mutableStateOf(EditorTool.PENCIL) }

    var showCatMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }

    val width = initialProject.width
    val height = initialProject.height

    fun snapshotState() = AnimationSnapshot(
        activeFrameIdx = safeIdx,
        frames = frames.map { it.copy(pixels = it.pixels.copyOf()) }
    )

    fun pushUndo(snap: AnimationSnapshot = snapshotState()) {
        history.push(snap)
        historyVersion++
        isDirty = true
    }

    fun restoreSnapshot(snap: AnimationSnapshot) {
        frames = snap.frames.map { it.copy(pixels = it.pixels.copyOf()) }
        activeFrameIdx = snap.activeFrameIdx.coerceIn(0, (frames.size - 1).coerceAtLeast(0))
    }

    fun performUndo() {
        val prev = history.undo(snapshotState()) ?: return
        restoreSnapshot(prev)
        historyVersion++
        isDirty = true
    }

    fun performRedo() {
        val next = history.redo(snapshotState()) ?: return
        restoreSnapshot(next)
        historyVersion++
        isDirty = true
    }

    val latestFrames by rememberUpdatedState(frames)
    val latestIdx by rememberUpdatedState(safeIdx)
    val latestColor by rememberUpdatedState(activeColor)
    val latestTool by rememberUpdatedState(tool)

    var pendingSnap by remember { mutableStateOf<AnimationSnapshot?>(null) }
    var dragBasePixels by remember { mutableStateOf<IntArray?>(null) }
    var dragFrameIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, looping, frames) {
        if (isPlaying && frames.isNotEmpty()) {
            while (isPlaying) {
                val safe = previewIdx.coerceIn(0, frames.lastIndex)
                val dur = frames[safe].durationMs.toLong().coerceAtLeast(60L)
                delay(dur)
                if (safe + 1 < frames.size) {
                    previewIdx = safe + 1
                } else if (looping) {
                    previewIdx = 0
                } else {
                    isPlaying = false
                }
            }
        }
    }

    val spriteSheetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = PixelBitmapUtils.exportSpriteSheetPng(width, height, frames, exportScale = 4)
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                vm.emitToast("Exported ${frames.size}-frame sprite sheet PNG!")
            }.onFailure {
                vm.emitToast("Could not export sprite sheet.")
            }
        }
    }

    val gifExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/gif")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val gifBytes = Gif89aEncoder.encode(width, height, frames, looping = looping, exportScale = 6)
                context.contentResolver.openOutputStream(uri)?.use { it.write(gifBytes) }
                vm.emitToast("Exported animated GIF (${frames.size} frames)!")
            }.onFailure {
                vm.emitToast("Could not export GIF.")
            }
        }
    }

    fun buildProject() = initialProject.copy(
        name = name.ifBlank { "Animation" },
        category = category,
        looping = looping,
        assignedTargetId = assignedTargetId,
        frames = frames.map { it.copy(pixels = it.pixels.copyOf()) },
        updatedAt = System.currentTimeMillis()
    )

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { requestBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to studio")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isDirty) "$name *" else name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text("${frames.size} frame(s) • ${category.label}", style = MaterialTheme.typography.labelSmall)
                }
                IconButton(
                    onClick = { performUndo() },
                    enabled = canUndo,
                    modifier = Modifier.testTag("anim_undo_btn")
                ) {
                    BadgedBox(badge = { if (undoCount > 0) Badge { Text("$undoCount") } }) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo ($undoCount)")
                    }
                }
                IconButton(
                    onClick = { performRedo() },
                    enabled = canRedo,
                    modifier = Modifier.testTag("anim_redo_btn")
                ) {
                    BadgedBox(badge = { if (redoCount > 0) Badge { Text("$redoCount") } }) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo ($redoCount)")
                    }
                }
                IconButton(
                    onClick = {
                        vm.saveAnimationProject(buildProject())
                        isDirty = false
                    },
                    modifier = Modifier.testTag("anim_save_btn")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save animation", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Name + Category
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        isDirty = true
                    },
                    label = { Text("Animation Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    OutlinedButton(onClick = { showCatMenu = true }) { Text(category.label) }
                    DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                        AnimationCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.label) },
                                onClick = {
                                    category = cat
                                    isDirty = true
                                    showCatMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Preview + Active Frame Editor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                CozyCard(modifier = Modifier.width(128.dp)) {
                    Text("Preview", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    val pFrame = frames.getOrNull(previewIdx.coerceIn(0, frames.lastIndex))
                    if (pFrame != null) {
                        RawPixelFrameImage(
                            cacheKey = "prev_${initialProject.id}_${previewIdx}_${pFrame.pixels.contentHashCode()}",
                            width = width,
                            height = height,
                            pixels = pFrame.pixels,
                            contentDescription = "Animation preview",
                            modifier = Modifier
                                .size(92.dp)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline),
                            showCheckerboard = true
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { isPlaying = !isPlaying }) {
                            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/pause preview")
                        }
                        IconButton(onClick = {
                            looping = !looping
                            isDirty = true
                        }) {
                            Icon(
                                Icons.Rounded.Loop,
                                "Toggle looping",
                                tint = if (looping) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val activeFrame = frames[safeIdx]
                    val prevFrame = if (onionSkin && safeIdx > 0) frames[safeIdx - 1] else null
                    val nextFrame = if (onionSkin && safeIdx < frames.lastIndex) frames[safeIdx + 1] else null
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .border(2.dp, MaterialTheme.colorScheme.outline)
                            .testTag("anim_frame_canvas")
                            .pointerInput(width, height) {
                                detectTapGestures { offset ->
                                    val x = floor(offset.x / (size.width.toFloat() / width)).toInt().coerceIn(0, width - 1)
                                    val y = floor(offset.y / (size.height.toFloat() / height)).toInt().coerceIn(0, height - 1)
                                    val idx = latestIdx
                                    val currPx = latestFrames[idx].pixels
                                    when (latestTool) {
                                        EditorTool.EYEDROPPER -> {
                                            val picked = currPx[y * width + x]
                                            if (AndroidColor.alpha(picked) > 0) {
                                                activeColor = picked
                                                tool = EditorTool.PENCIL
                                                vm.emitToast("Picked #${String.format("%06X", 0xFFFFFF and picked)}")
                                            }
                                        }
                                        EditorTool.FILL -> {
                                            val nextPx = PixelBitmapUtils.floodFill(currPx, width, height, x, y, latestColor)
                                            if (!nextPx.contentEquals(currPx)) {
                                                pushUndo()
                                                frames = latestFrames.mapIndexed { i, f -> if (i == idx) f.copy(pixels = nextPx) else f }
                                            }
                                        }
                                        EditorTool.ERASER -> {
                                            val p = y * width + x
                                            if (currPx[p] != 0) {
                                                pushUndo()
                                                val nextPx = currPx.copyOf()
                                                nextPx[p] = 0
                                                frames = latestFrames.mapIndexed { i, f -> if (i == idx) f.copy(pixels = nextPx) else f }
                                            }
                                        }
                                        else -> {
                                            val p = y * width + x
                                            if (currPx[p] != latestColor) {
                                                pushUndo()
                                                val nextPx = currPx.copyOf()
                                                nextPx[p] = latestColor
                                                frames = latestFrames.mapIndexed { i, f -> if (i == idx) f.copy(pixels = nextPx) else f }
                                            }
                                        }
                                    }
                                }
                            }
                            .pointerInput(width, height) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        if (latestTool != EditorTool.PENCIL && latestTool != EditorTool.ERASER) return@detectDragGestures
                                        val x = floor(offset.x / (size.width.toFloat() / width)).toInt().coerceIn(0, width - 1)
                                        val y = floor(offset.y / (size.height.toFloat() / height)).toInt().coerceIn(0, height - 1)
                                        dragFrameIdx = latestIdx
                                        val snap = snapshotState()
                                        pendingSnap = snap
                                        dragBasePixels = snap.frames[dragFrameIdx].pixels.copyOf()
                                        val nextPx = snap.frames[dragFrameIdx].pixels.copyOf()
                                        nextPx[y * width + x] = if (latestTool == EditorTool.ERASER) 0 else latestColor
                                        frames = latestFrames.mapIndexed { i, f -> if (i == dragFrameIdx) f.copy(pixels = nextPx) else f }
                                        isDirty = true
                                    },
                                    onDrag = { change, _ ->
                                        if (latestTool != EditorTool.PENCIL && latestTool != EditorTool.ERASER) return@detectDragGestures
                                        change.consume()
                                        val x = floor(change.position.x / (size.width.toFloat() / width)).toInt().coerceIn(0, width - 1)
                                        val y = floor(change.position.y / (size.height.toFloat() / height)).toInt().coerceIn(0, height - 1)
                                        val nextPx = latestFrames[dragFrameIdx].pixels.copyOf()
                                        nextPx[y * width + x] = if (latestTool == EditorTool.ERASER) 0 else latestColor
                                        frames = latestFrames.mapIndexed { i, f -> if (i == dragFrameIdx) f.copy(pixels = nextPx) else f }
                                    },
                                    onDragEnd = {
                                        val snap = pendingSnap
                                        val base = dragBasePixels
                                        if (snap != null && base != null) {
                                            val after = latestFrames.getOrNull(dragFrameIdx)?.pixels
                                            if (after != null && !after.contentEquals(base)) {
                                                pushUndo(snap)
                                            }
                                        }
                                        pendingSnap = null
                                        dragBasePixels = null
                                    },
                                    onDragCancel = {
                                        val snap = pendingSnap
                                        val base = dragBasePixels
                                        if (snap != null && base != null) {
                                            val after = latestFrames.getOrNull(dragFrameIdx)?.pixels
                                            if (after != null && !after.contentEquals(base)) {
                                                pushUndo(snap)
                                            }
                                        }
                                        pendingSnap = null
                                        dragBasePixels = null
                                    }
                                )
                            }
                    ) {
                        CheckerboardBackground(modifier = Modifier.fillMaxSize(), cellSizePx = 10f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cw = size.width / width
                            val ch = size.height / height
                            prevFrame?.let { pf ->
                                for (y in 0 until height) {
                                    for (x in 0 until width) {
                                        val argb = pf.pixels[y * width + x]
                                        if (AndroidColor.alpha(argb) > 0) {
                                            drawRect(Color(0xFF4A90D9).copy(alpha = 0.24f), Offset(x * cw, y * ch), Size(cw, ch))
                                        }
                                    }
                                }
                            }
                            nextFrame?.let { nf ->
                                for (y in 0 until height) {
                                    for (x in 0 until width) {
                                        val argb = nf.pixels[y * width + x]
                                        if (AndroidColor.alpha(argb) > 0) {
                                            drawRect(Color(0xFFE06C88).copy(alpha = 0.22f), Offset(x * cw, y * ch), Size(cw, ch))
                                        }
                                    }
                                }
                            }
                            for (y in 0 until height) {
                                for (x in 0 until width) {
                                    val argb = activeFrame.pixels[y * width + x]
                                    if (AndroidColor.alpha(argb) > 0) {
                                        drawRect(Color(argb), Offset(x * cw, y * ch), Size(cw + 0.4f, ch + 0.4f))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = tool == EditorTool.PENCIL,
                            onClick = { tool = EditorTool.PENCIL },
                            label = { Text("Draw") },
                            leadingIcon = { Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = tool == EditorTool.ERASER,
                            onClick = { tool = EditorTool.ERASER },
                            label = { Text("Erase") },
                            leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = tool == EditorTool.FILL,
                            onClick = { tool = EditorTool.FILL },
                            label = { Text("Fill") },
                            leadingIcon = { Icon(Icons.Rounded.FormatColorFill, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = tool == EditorTool.EYEDROPPER,
                            onClick = { tool = EditorTool.EYEDROPPER },
                            label = { Text("Pick") },
                            leadingIcon = { Icon(Icons.Rounded.Colorize, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(selected = onionSkin, onClick = { onionSkin = !onionSkin }, label = { Text("Onion") })
                    }
                }
            }

            // Timeline Strip with Reorder & Import Frame
            CozyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Timeline (${safeIdx + 1}/${frames.size})", style = MaterialTheme.typography.titleSmall)
                    Row {
                        IconButton(
                            onClick = {
                                if (safeIdx > 0) {
                                    pushUndo()
                                    val mut = frames.toMutableList()
                                    val item = mut.removeAt(safeIdx)
                                    mut.add(safeIdx - 1, item)
                                    frames = mut
                                    activeFrameIdx = safeIdx - 1
                                }
                            },
                            enabled = safeIdx > 0
                        ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Move frame left") }
                        IconButton(
                            onClick = {
                                if (safeIdx < frames.lastIndex) {
                                    pushUndo()
                                    val mut = frames.toMutableList()
                                    val item = mut.removeAt(safeIdx)
                                    mut.add(safeIdx + 1, item)
                                    frames = mut
                                    activeFrameIdx = safeIdx + 1
                                }
                            },
                            enabled = safeIdx < frames.lastIndex
                        ) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Move frame right") }
                        IconButton(
                            onClick = { showImportDialog = true },
                            modifier = Modifier.testTag("anim_import_frame_btn")
                        ) { Icon(Icons.Rounded.Image, "Import frame from Pixel Art") }
                        IconButton(onClick = {
                            pushUndo()
                            val newFrame = AnimationFrame("f_${UUID.randomUUID().toString().take(5)}", 240, IntArray(width * height))
                            frames = frames + newFrame
                            activeFrameIdx = frames.lastIndex
                        }) { Icon(Icons.Rounded.Add, "Add blank frame") }
                        IconButton(onClick = {
                            pushUndo()
                            val dup = frames[safeIdx].copy(
                                id = "f_${UUID.randomUUID().toString().take(5)}",
                                pixels = frames[safeIdx].pixels.copyOf()
                            )
                            val mut = frames.toMutableList()
                            mut.add(safeIdx + 1, dup)
                            frames = mut
                            activeFrameIdx = safeIdx + 1
                        }) { Icon(Icons.Rounded.ContentCopy, "Duplicate frame") }
                        IconButton(
                            onClick = {
                                if (frames.size > 1) {
                                    pushUndo()
                                    frames = frames.filterIndexed { i, _ -> i != safeIdx }
                                    activeFrameIdx = activeFrameIdx.coerceAtMost(frames.lastIndex)
                                }
                            },
                            enabled = frames.size > 1
                        ) { Icon(Icons.Rounded.Delete, "Delete frame") }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(frames, key = { _, f -> f.id }) { idx, f ->
                        val sel = idx == safeIdx
                        Surface(
                            onClick = { activeFrameIdx = idx },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                if (sel) 2.5.dp else 1.dp,
                                if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                RawPixelFrameImage(
                                    cacheKey = "tl_${f.id}_${f.pixels.contentHashCode()}",
                                    width = width,
                                    height = height,
                                    pixels = f.pixels,
                                    contentDescription = "Frame ${idx + 1}",
                                    modifier = Modifier.size(48.dp),
                                    showCheckerboard = true
                                )
                                Text("${f.durationMs}ms", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                val currentDur = frames[safeIdx].durationMs
                Text("Frame Duration: ${currentDur} ms (~${(1000f / currentDur.coerceAtLeast(1)).toInt()} FPS)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = currentDur.toFloat(),
                    onValueChange = { newVal ->
                        frames = frames.mapIndexed { i, f -> if (i == safeIdx) f.copy(durationMs = newVal.toInt()) else f }
                        isDirty = true
                    },
                    valueRange = 80f..900f
                )
            }

            // Palette selector + Swatches
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                paletteNames.forEach { pName ->
                    FilterChip(selected = pName == resolvedPaletteName, onClick = { activePaletteName = pName }, label = { Text(pName) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                items(paletteColors, key = { it.id }) { pc ->
                    PixelSwatch(
                        color = Color(pc.argb),
                        selected = activeColor == pc.argb && tool != EditorTool.ERASER,
                        onClick = {
                            activeColor = pc.argb
                            if (tool == EditorTool.ERASER) tool = EditorTool.PENCIL
                        }
                    )
                }
            }

            // Assign to Character Slot & Export Sprite Sheet
            val slotHint = when (category) {
                AnimationCategory.WALKING -> "Walk slot"
                AnimationCategory.TALKING -> "Talk slot"
                else -> "Idle slot"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    val assignedName = characters.firstOrNull { it.id == assignedTargetId }?.name ?: "Unassigned"
                    OutlinedButton(onClick = { showTargetMenu = true }) {
                        Text("$slotHint: $assignedName")
                    }
                    DropdownMenu(expanded = showTargetMenu, onDismissRequest = { showTargetMenu = false }) {
                        DropdownMenuItem(text = { Text("Unassigned") }, onClick = {
                            assignedTargetId = null
                            isDirty = true
                            showTargetMenu = false
                        })
                        characters.forEach { ch ->
                            DropdownMenuItem(
                                text = { Text("${ch.name} ($slotHint)") },
                                onClick = {
                                    assignedTargetId = ch.id
                                    isDirty = true
                                    showTargetMenu = false
                                }
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        gifExportLauncher.launch("${name.lowercase().replace(" ", "_")}.gif")
                    },
                    modifier = Modifier.testTag("anim_export_gif_btn")
                ) {
                    Icon(Icons.Rounded.Gif, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export GIF")
                }
                OutlinedButton(
                    onClick = {
                        val gifBytes = Gif89aEncoder.encode(width, height, frames, looping = looping, exportScale = 6)
                        val ok = ShareUtils.shareBytes(
                            context = context,
                            fileName = "${name.lowercase().replace(" ", "_")}.gif",
                            mimeType = "image/gif",
                            bytes = gifBytes,
                            title = "Share Animated GIF"
                        )
                        if (!ok) vm.emitToast("Could not share GIF.")
                    },
                    modifier = Modifier.testTag("anim_share_gif_btn")
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share GIF")
                }
                OutlinedButton(onClick = {
                    spriteSheetLauncher.launch("${name.lowercase().replace(" ", "_")}_sheet.png")
                }) {
                    Icon(Icons.Rounded.FileDownload, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sprite Sheet")
                }
            }
        }
    }

    // Import Frame from any saved Pixel Art Project
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Frame from Pixel Art") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allAssets, key = { it.id }) { asset ->
                        Surface(
                            onClick = {
                                pushUndo()
                                val merged = PixelBitmapUtils.compositeLayers(asset.width, asset.height, asset.layers)
                                val scaled = PixelBitmapUtils.scaleGridNearest(merged, asset.width, asset.height, width, height)
                                val importedFrame = AnimationFrame(
                                    id = "f_${UUID.randomUUID().toString().take(5)}",
                                    durationMs = frames[safeIdx].durationMs,
                                    pixels = scaled
                                )
                                val mut = frames.toMutableList()
                                mut.add(safeIdx + 1, importedFrame)
                                frames = mut
                                activeFrameIdx = safeIdx + 1
                                showImportDialog = false
                                vm.emitToast("Imported '${asset.name}' as frame ${activeFrameIdx + 1}!")
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PixelSpriteImage(asset = asset, contentDescription = asset.name, modifier = Modifier.size(40.dp), showCheckerboard = true)
                                Column {
                                    Text(asset.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${asset.category.label} • ${asset.width}×${asset.height}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showImportDialog = false }) { Text("Close") } }
        )
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Save animation changes?") },
            text = { Text("You have unsaved edits in \"$name\". Save before leaving?") },
            confirmButton = {
                Button(onClick = {
                    vm.saveAnimationProject(buildProject())
                    isDirty = false
                    showUnsavedDialog = false
                    onBack()
                }) { Text("Save & Exit") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        showUnsavedDialog = false
                        onBack()
                    }) { Text("Discard") }
                    TextButton(onClick = { showUnsavedDialog = false }) { Text("Keep Editing") }
                }
            }
        )
    }
}
