package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AssetCategory
import com.example.data.model.MatchCanvasSize
import com.example.data.model.PixelMatchChallenge
import com.example.data.model.PixelMatchReward
import com.example.data.model.PixelMatchScore
import com.example.graphics.PixelBitmapUtils
import com.example.graphics.PixelUndoRedoStack
import com.example.graphics.ShareUtils
import com.example.simulation.PixelMatchEngine
import com.example.ui.components.AssetCategoryDropdown
import com.example.ui.components.CozyDropdownSelector
import com.example.ui.components.PixelSwatch
import com.example.ui.components.RawPixelFrameImage
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.OceanTeal
import com.example.ui.theme.SunlitGold
import com.example.ui.theme.TerracottaCoral
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MatchDrawTool(val label: String) {
    DRAW("Draw"),
    ERASE("Erase"),
    PICK("Pick")
}

/**
 * Adaptive workspace supporting both Pixel Matching (with reference image, forgiving scoring,
 * rewards, optional ghost overlay, and original photo preview) and Free Drawing Mode
 * (no reference, no score, no timer, save to Studio or Collection, PNG export & share).
 */
@Composable
fun PixelMatchPlayScreen(
    vm: PixelIslandViewModel,
    challenge: PixelMatchChallenge?, // null = Free Drawing Mode
    initialFreeDrawSize: MatchCanvasSize = MatchCanvasSize.SIZE_16,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allPaletteRows by vm.palette.collectAsStateWithLifecycle()
    val matchState by vm.pixelMatchState.collectAsStateWithLifecycle()

    val isFreeDraw = challenge == null
    var canvasDim by remember(challenge?.id, initialFreeDrawSize) {
        mutableIntStateOf(challenge?.width ?: initialFreeDrawSize.dim)
    }
    val refPixels = remember(challenge?.id) { challenge?.decodedPixels() }

    var pixels by remember(challenge?.id, canvasDim) {
        mutableStateOf(IntArray(canvasDim * canvasDim))
    }
    val history = remember(challenge?.id, canvasDim) { PixelUndoRedoStack<IntArray>(maxDepth = 50) }
    var historyTick by remember(challenge?.id, canvasDim) { mutableIntStateOf(0) }

    val refPalette = remember(challenge?.id) {
        challenge?.paletteArgb?.ifEmpty {
            refPixels?.let { PixelMatchEngine.extractPalette(it, 16) }
        } ?: emptyList()
    }
    val studioPaletteNames = remember(allPaletteRows) {
        allPaletteRows.map { it.paletteName }.distinct().ifEmpty { listOf("Cozy") }
    }
    var selectedPaletteMode by remember(challenge?.id) {
        mutableStateOf(if (!isFreeDraw && refPalette.isNotEmpty()) "Reference" else studioPaletteNames.first())
    }
    val activeSwatches: List<Int> = remember(selectedPaletteMode, refPalette, allPaletteRows) {
        if (selectedPaletteMode == "Reference" && refPalette.isNotEmpty()) {
            refPalette
        } else {
            allPaletteRows
                .filter { it.paletteName == selectedPaletteMode }
                .sortedBy { it.sortOrder }
                .map { it.argb }
                .ifEmpty {
                    listOf(
                        0xFF2B2118.toInt(), 0xFFFFFFFF.toInt(), 0xFFC95A47.toInt(), 0xFFE8B04B.toInt(),
                        0xFF428451.toInt(), 0xFF2F8492.toInt(), 0xFFF2A6A6.toInt(), 0xFF8B5A3C.toInt()
                    )
                }
        }
    }

    var activeTool by remember { mutableStateOf(MatchDrawTool.DRAW) }
    var activeColor by remember(challenge?.id) {
        mutableIntStateOf(activeSwatches.firstOrNull() ?: 0xFF2B2118.toInt())
    }
    var showGrid by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var overlayAlpha by remember { mutableFloatStateOf(0f) }

    var showClearConfirm by remember { mutableStateOf(false) }
    var showOriginalDialog by remember { mutableStateOf(false) }
    var showCustomColorDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var scoreDialogState by remember { mutableStateOf<Triple<PixelMatchScore, Int, List<PixelMatchReward>>?>(null) }

    val exportPngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            val snapshot = pixels.copyOf()
            val dim = canvasDim
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val scale = when {
                            dim <= 12 -> 24
                            dim <= 16 -> 16
                            else -> 12
                        }
                        val bytes = PixelBitmapUtils.exportPngBytes(dim, dim, snapshot, exportScale = scale)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } != null
                    }.getOrDefault(false)
                }
                vm.emitToast(if (ok) "Exported ${dim}×${dim} PNG!" else "Could not export PNG.")
            }
        }
    }

    fun paintAt(x: Int, y: Int) {
        val idx = y * canvasDim + x
        if (idx !in pixels.indices) return
        when (activeTool) {
            MatchDrawTool.DRAW -> {
                if (pixels[idx] != activeColor) {
                    val copy = pixels.copyOf()
                    copy[idx] = activeColor
                    pixels = copy
                }
            }
            MatchDrawTool.ERASE -> {
                if (pixels[idx] != 0) {
                    val copy = pixels.copyOf()
                    copy[idx] = 0
                    pixels = copy
                }
            }
            MatchDrawTool.PICK -> {
                val picked = pixels[idx]
                if (((picked ushr 24) and 0xFF) > 0) {
                    activeColor = picked
                    activeTool = MatchDrawTool.DRAW
                } else if (refPixels != null) {
                    val rPicked = refPixels.getOrElse(idx) { 0 }
                    if (((rPicked ushr 24) and 0xFF) > 0) {
                        activeColor = rPicked
                        activeTool = MatchDrawTool.DRAW
                    }
                }
            }
        }
    }

    fun shareCurrentPng() {
        val snapshot = pixels.copyOf()
        val dim = canvasDim
        val label = challenge?.name ?: "Pixel Free Draw"
        val scale = if (dim <= 16) 16 else 12
        scope.launch {
            val bytes = withContext(Dispatchers.Default) {
                PixelBitmapUtils.exportPngBytes(dim, dim, snapshot, exportScale = scale)
            }
            val safeFile = "${label.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "pixel_art" }}.png"
            val ok = ShareUtils.shareBytes(context, safeFile, "image/png", bytes, "Share $label")
            if (!ok) vm.emitToast("Could not share PNG.")
        }
    }

    val paletteOptions = remember(isFreeDraw, refPalette, studioPaletteNames) {
        if (!isFreeDraw && refPalette.isNotEmpty()) listOf("Reference") + studioPaletteNames else studioPaletteNames
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Header Bar (no timer!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("pm_play_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Pixel Match")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = challenge?.name ?: "Free Draw Studio",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${canvasDim}×${canvasDim}" + if (isFreeDraw) " • No timer" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        challenge?.let { DifficultyBadge(it.difficultyEnum()) }
                    }
                }
                if (isFreeDraw) {
                    IconButton(onClick = { showSaveDialog = true }, modifier = Modifier.testTag("pm_free_save_btn")) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save artwork")
                    }
                    IconButton(
                        onClick = { exportPngLauncher.launch("pixel_art_${canvasDim}x${canvasDim}.png") },
                        modifier = Modifier.testTag("pm_free_export_btn")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "Export PNG")
                    }
                    IconButton(onClick = { shareCurrentPng() }, modifier = Modifier.testTag("pm_free_share_btn")) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share PNG")
                    }
                } else {
                    Button(
                        onClick = {
                            val score = PixelMatchEngine.evaluateCreation(refPixels!!, pixels, canvasDim, canvasDim)
                            val (shells, rewards) = vm.recordPixelMatchResult(challenge!!, score)
                            scoreDialogState = Triple(score, shells, rewards)
                        },
                        modifier = Modifier.testTag("pm_check_match_btn")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Check")
                    }
                }
            }
        }

        // Size switcher inside Free Draw mode
        if (isFreeDraw) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Canvas:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MatchCanvasSize.entries.forEach { sz ->
                    FilterChip(
                        selected = canvasDim == sz.dim,
                        onClick = { canvasDim = sz.dim },
                        label = { Text(sz.label) },
                        modifier = Modifier.testTag("pm_free_size_${sz.dim}")
                    )
                }
            }
        }

        // Adaptive Play Area: side-by-side on tablets/desktop, stacked neatly on compact phones
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            val isWide = maxWidth >= 600.dp

            val referencePane: @Composable (Modifier) -> Unit = { mod ->
                if (!isFreeDraw && refPixels != null && challenge != null) {
                    Surface(
                        modifier = mod,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Reference", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (challenge.hasOriginalImage) {
                                        IconButton(
                                            onClick = { showOriginalDialog = true },
                                            modifier = Modifier.testTag("pm_show_original_btn")
                                        ) {
                                            Icon(Icons.Rounded.Image, contentDescription = "View original photo", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { overlayAlpha = if (overlayAlpha > 0f) 0f else 0.30f },
                                        modifier = Modifier.testTag("pm_toggle_ghost_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Visibility,
                                            contentDescription = if (overlayAlpha > 0f) "Hide guide overlay" else "Show faint guide overlay",
                                            tint = if (overlayAlpha > 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            RawPixelFrameImage(
                                cacheKey = "pm_ref_${challenge.id}",
                                width = challenge.width,
                                height = challenge.height,
                                pixels = refPixels,
                                contentDescription = "Reference image for ${challenge.name}",
                                showCheckerboard = true,
                                modifier = if (isWide) {
                                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp))
                                } else {
                                    Modifier.size(104.dp).clip(RoundedCornerShape(8.dp))
                                }
                            )
                            if (overlayAlpha > 0f) {
                                Text(
                                    "Guide overlay on",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isFreeDraw) {
                        referencePane(Modifier.width(210.dp))
                    }
                    PixelMatchInteractiveCanvas(
                        width = canvasDim,
                        height = canvasDim,
                        pixels = pixels,
                        showGrid = showGrid,
                        zoomScale = zoomScale,
                        overlayReference = refPixels,
                        overlayAlpha = overlayAlpha,
                        onStrokeStart = {
                            if (activeTool != MatchDrawTool.PICK) {
                                history.push(pixels.copyOf())
                                historyTick++
                            }
                        },
                        onPaintCell = { x, y -> paintAt(x, y) },
                        modifier = Modifier.weight(1f).fillMaxSize()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!isFreeDraw) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            referencePane(Modifier.fillMaxWidth())
                        }
                    }
                    PixelMatchInteractiveCanvas(
                        width = canvasDim,
                        height = canvasDim,
                        pixels = pixels,
                        showGrid = showGrid,
                        zoomScale = zoomScale,
                        overlayReference = refPixels,
                        overlayAlpha = overlayAlpha,
                        onStrokeStart = {
                            if (activeTool != MatchDrawTool.PICK) {
                                history.push(pixels.copyOf())
                                historyTick++
                            }
                        },
                        onPaintCell = { x, y -> paintAt(x, y) },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }

        // Bottom Toolbar: Large accessible controls (>= 48dp touch targets)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: Tools, Undo/Redo, Zoom, Grid, Clear
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = activeTool == MatchDrawTool.DRAW,
                        onClick = { activeTool = MatchDrawTool.DRAW },
                        label = { Text("Draw") },
                        leadingIcon = { Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pm_tool_draw")
                    )
                    FilterChip(
                        selected = activeTool == MatchDrawTool.ERASE,
                        onClick = { activeTool = MatchDrawTool.ERASE },
                        label = { Text("Erase") },
                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pm_tool_erase")
                    )
                    FilterChip(
                        selected = activeTool == MatchDrawTool.PICK,
                        onClick = { activeTool = MatchDrawTool.PICK },
                        label = { Text("Pick") },
                        leadingIcon = { Icon(Icons.Rounded.Colorize, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("pm_tool_pick")
                    )
                    val canUndo = historyTick >= 0 && history.canUndo
                    val canRedo = historyTick >= 0 && history.canRedo
                    IconButton(
                        enabled = canUndo,
                        onClick = {
                            history.undo(pixels.copyOf())?.let {
                                pixels = it
                                historyTick++
                            }
                        },
                        modifier = Modifier.testTag("pm_undo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(
                        enabled = canRedo,
                        onClick = {
                            history.redo(pixels.copyOf())?.let {
                                pixels = it
                                historyTick++
                            }
                        },
                        modifier = Modifier.testTag("pm_redo_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                    }
                    IconButton(
                        onClick = { zoomScale = (zoomScale - 0.35f).coerceAtLeast(0.85f) },
                        modifier = Modifier.testTag("pm_zoom_out_btn")
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                    }
                    TextButton(
                        onClick = { zoomScale = 1f },
                        modifier = Modifier.testTag("pm_zoom_reset_btn")
                    ) {
                        Text("${(zoomScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.35f).coerceAtMost(2.8f) },
                        modifier = Modifier.testTag("pm_zoom_in_btn")
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                    }
                    IconButton(
                        onClick = { showGrid = !showGrid },
                        modifier = Modifier.testTag("pm_grid_toggle_btn")
                    ) {
                        Icon(
                            Icons.Rounded.GridOn,
                            contentDescription = if (showGrid) "Hide grid lines" else "Show grid lines",
                            tint = if (showGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag("pm_clear_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear canvas")
                    }
                }

                // Row 2: Palette selector + Custom Color button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CozyDropdownSelector(
                        selectedLabel = selectedPaletteMode,
                        options = paletteOptions,
                        selectedOption = selectedPaletteMode,
                        optionLabel = { it },
                        onSelect = { selectedPaletteMode = it },
                        prefix = "Palette:",
                        buttonTestTag = "pm_palette_dropdown",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showCustomColorDialog = true },
                        modifier = Modifier.testTag("pm_custom_color_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(activeColor))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Custom")
                    }
                }

                // Row 3: Swatches (48dp touch targets via PixelSwatch)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(activeSwatches) { argb ->
                        PixelSwatch(
                            color = Color(argb),
                            selected = activeTool == MatchDrawTool.DRAW && activeColor == argb,
                            onClick = {
                                activeColor = argb
                                activeTool = MatchDrawTool.DRAW
                            },
                            label = "Select color #${Integer.toHexString(argb)}"
                        )
                    }
                }
            }
        }
    }

    // Clear Confirmation
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Canvas?") },
            text = { Text("You can still tap Undo afterward if you change your mind.") },
            confirmButton = {
                Button(onClick = {
                    history.push(pixels.copyOf())
                    historyTick++
                    pixels = IntArray(canvasDim * canvasDim)
                    showClearConfirm = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }

    // View Original Uploaded Image Dialog
    if (showOriginalDialog && challenge?.hasOriginalImage == true) {
        val origFile = vm.getPixelMatchOriginalFile(challenge.originalFileName)
        val origBmp = remember(challenge.id, challenge.originalFileName) {
            PixelBitmapUtils.decodeFileSafely(origFile, maxDim = 960)
        }
        AlertDialog(
            onDismissRequest = { showOriginalDialog = false },
            title = { Text("Original Image") },
            text = {
                if (origBmp != null) {
                    Image(
                        bitmap = origBmp.asImageBitmap(),
                        contentDescription = "Original uploaded photo for ${challenge.name}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Text("Original image file could not be found.")
                }
            },
            confirmButton = { TextButton(onClick = { showOriginalDialog = false }) { Text("Close") } }
        )
    }

    // Custom RGB Color Picker Dialog
    if (showCustomColorDialog) {
        var r by remember { mutableIntStateOf((activeColor ushr 16) and 0xFF) }
        var g by remember { mutableIntStateOf((activeColor ushr 8) and 0xFF) }
        var b by remember { mutableIntStateOf(activeColor and 0xFF) }
        val previewArgb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        AlertDialog(
            onDismissRequest = { showCustomColorDialog = false },
            title = { Text("Pick Any Color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(previewArgb))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    )
                    Text("Red: $r", style = MaterialTheme.typography.labelSmall)
                    Slider(value = r.toFloat(), onValueChange = { r = it.toInt() }, valueRange = 0f..255f)
                    Text("Green: $g", style = MaterialTheme.typography.labelSmall)
                    Slider(value = g.toFloat(), onValueChange = { g = it.toInt() }, valueRange = 0f..255f)
                    Text("Blue: $b", style = MaterialTheme.typography.labelSmall)
                    Slider(value = b.toFloat(), onValueChange = { b = it.toInt() }, valueRange = 0f..255f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    activeColor = previewArgb
                    activeTool = MatchDrawTool.DRAW
                    showCustomColorDialog = false
                }) { Text("Use Color") }
            },
            dismissButton = { TextButton(onClick = { showCustomColorDialog = false }) { Text("Cancel") } }
        )
    }

    // Save Creation Dialog (Studio Library &/or Personal Collection)
    if (showSaveDialog) {
        var saveName by remember { mutableStateOf(challenge?.name?.let { "$it Remix" } ?: "My Pixel Art") }
        var saveCategory by remember { mutableStateOf(AssetCategory.DECORATION) }
        var saveFolder by remember { mutableStateOf(matchState.folders.firstOrNull() ?: "Favorites") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Artwork") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = saveName,
                        onValueChange = { saveName = it.take(60) },
                        label = { Text("Artwork Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AssetCategoryDropdown(
                        selectedCategory = saveCategory,
                        onSelect = { if (it != null) saveCategory = it },
                        includeAll = false,
                        prefix = "Studio Category:",
                        modifier = Modifier.fillMaxWidth()
                    )
                    CozyDropdownSelector(
                        selectedLabel = saveFolder,
                        options = matchState.folders,
                        selectedOption = saveFolder,
                        optionLabel = { it },
                        onSelect = { saveFolder = it },
                        prefix = "Collection Folder:",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        val pal = PixelMatchEngine.extractPalette(pixels, 16)
                        vm.saveCustomPixelMatchChallenge(saveName, saveFolder, canvasDim, canvasDim, pixels, pal)
                        showSaveDialog = false
                    }) { Text("To Challenges") }
                    Button(onClick = {
                        vm.saveFreeDrawToStudio(saveName, saveCategory, canvasDim, canvasDim, pixels)
                        showSaveDialog = false
                    }) { Text("To Studio") }
                }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }

    // Forgiving Score & Reward Summary Dialog
    scoreDialogState?.let { (score, shellsEarned, newlyUnlocked) ->
        AlertDialog(
            onDismissRequest = { scoreDialogState = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(score.feedbackTitle, style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(3) { idx ->
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (idx < score.stars) SunlitGold else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${score.overall}%",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        score.feedbackMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (refPixels != null && challenge != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Reference", style = MaterialTheme.typography.labelSmall)
                                RawPixelFrameImage(
                                    cacheKey = "pm_cmp_ref_${challenge.id}",
                                    width = canvasDim,
                                    height = canvasDim,
                                    pixels = refPixels,
                                    contentDescription = "Reference comparison",
                                    showCheckerboard = true,
                                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(6.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Yours", style = MaterialTheme.typography.labelSmall)
                                RawPixelFrameImage(
                                    cacheKey = "pm_cmp_you_${pixels.contentHashCode()}",
                                    width = canvasDim,
                                    height = canvasDim,
                                    pixels = pixels,
                                    contentDescription = "Your creation comparison",
                                    showCheckerboard = true,
                                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }
                    }
                    ScoreMetricRow("Color Similarity", score.colorSimilarity, TerracottaCoral)
                    ScoreMetricRow("Shape & Silhouette", score.shapeSilhouette, MeadowGreen)
                    ScoreMetricRow("Detail Placement", score.detailPlacement, OceanTeal)
                    ScoreMetricRow("Overall Completion", score.completion, SunlitGold)

                    if (shellsEarned > 0 || newlyUnlocked.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (shellsEarned > 0) {
                                    Text(
                                        "+$shellsEarned Shells added to your island!",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                newlyUnlocked.forEach { r ->
                                    Text(
                                        "Unlocked ${r.kind.label}: ${r.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        scoreDialogState = null
                        showSaveDialog = true
                    }) { Text("Save") }
                    TextButton(onClick = {
                        scoreDialogState = null
                        exportPngLauncher.launch("pixel_match_${canvasDim}x${canvasDim}.png")
                    }) { Text("PNG") }
                    Button(onClick = { scoreDialogState = null }) { Text("Keep Drawing") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    scoreDialogState = null
                    pixels = IntArray(canvasDim * canvasDim)
                    history.clear()
                    historyTick++
                }) { Text("Replay") }
            }
        )
    }
}
