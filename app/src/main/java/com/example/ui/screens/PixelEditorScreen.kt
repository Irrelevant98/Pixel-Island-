package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AssetCategory
import com.example.data.model.EditorTool
import com.example.data.model.MirrorMode
import com.example.data.model.PixelAsset
import com.example.data.model.PixelLayer
import com.example.data.model.PixelPoint
import com.example.data.model.PixelRect
import com.example.graphics.PixelBitmapUtils
import com.example.graphics.PixelUndoRedoStack
import com.example.security.SecurityGuards
import com.example.ui.components.AssetCategoryDropdown
import com.example.ui.components.CheckerboardBackground
import com.example.ui.components.CozyCard
import com.example.ui.components.PixelSwatch
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.floor

private data class CanvasSnapshot(
    val width: Int,
    val height: Int,
    val activeLayerIdx: Int,
    val layers: List<PixelLayer>
)

@Composable
fun PixelEditorScreen(
    vm: PixelIslandViewModel,
    initialAsset: PixelAsset,
    onBack: () -> Unit,
    onCreateAnimation: (PixelAsset) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allPaletteColors by vm.palette.collectAsStateWithLifecycle()
    val paletteNames = remember(allPaletteColors) {
        allPaletteColors.map { it.paletteName }.distinct().ifEmpty { listOf("Cozy") }
    }
    var activePaletteName by remember { mutableStateOf("Cozy") }
    val resolvedPaletteName = if (activePaletteName in paletteNames) activePaletteName else paletteNames.first()
    val activePaletteColors = remember(allPaletteColors, resolvedPaletteName) {
        allPaletteColors.filter { it.paletteName == resolvedPaletteName }.sortedBy { it.sortOrder }
    }

    var projectName by remember(initialAsset.id) { mutableStateOf(initialAsset.name) }
    var category by remember(initialAsset.id) { mutableStateOf(initialAsset.category) }

    var canvasWidth by remember(initialAsset.id) { mutableIntStateOf(initialAsset.width.coerceIn(8, 64)) }
    var canvasHeight by remember(initialAsset.id) { mutableIntStateOf(initialAsset.height.coerceIn(8, 64)) }

    var layers by remember(initialAsset.id) {
        mutableStateOf(
            if (initialAsset.layers.isNotEmpty()) initialAsset.layers.map { it.copy(pixels = it.pixels.copyOf()) }
            else listOf(PixelLayer("l1", "Layer 1", true, IntArray(canvasWidth * canvasHeight)))
        )
    }
    var activeLayerIdx by remember(initialAsset.id) { mutableIntStateOf(0) }
    val safeLayerIdx = activeLayerIdx.coerceIn(0, (layers.size - 1).coerceAtLeast(0))

    val history = remember(initialAsset.id) { PixelUndoRedoStack<CanvasSnapshot>(maxDepth = 50) }
    var historyVersion by remember(initialAsset.id) { mutableIntStateOf(0) }
    val canUndo = historyVersion >= 0 && history.canUndo
    val canRedo = historyVersion >= 0 && history.canRedo
    val undoCount = if (historyVersion >= 0) history.undoCount else 0
    val redoCount = if (historyVersion >= 0) history.redoCount else 0

    var isDirty by remember(initialAsset.id) { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }

    fun requestBack() {
        if (isDirty) showUnsavedDialog = true else onBack()
    }
    BackHandler { requestBack() }

    var tool by remember { mutableStateOf(EditorTool.PENCIL) }
    var mirrorMode by remember { mutableStateOf(MirrorMode.OFF) }
    var fillShapes by remember { mutableStateOf(false) }
    var activeColor by remember { mutableIntStateOf(0xFF2B2118.toInt()) }
    var pixelPerfect by remember { mutableStateOf(true) }
    var showGrid by remember { mutableStateOf(true) }
    var showChecker by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var selectionRect by remember { mutableStateOf<PixelRect?>(null) }
    var showLayersPanel by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showNewPaletteDialog by remember { mutableStateOf(false) }
    var editPaletteMode by remember { mutableStateOf(false) }
    var showResizeDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var shapeStart by remember { mutableStateOf<PixelPoint?>(null) }
    var previewPoints by remember { mutableStateOf<List<PixelPoint>>(emptyList()) }

    fun snapshotState(): CanvasSnapshot = CanvasSnapshot(
        width = canvasWidth,
        height = canvasHeight,
        activeLayerIdx = safeLayerIdx,
        layers = layers.map { it.copy(pixels = it.pixels.copyOf()) }
    )

    fun pushUndoSnapshot(snapshot: CanvasSnapshot = snapshotState()) {
        history.push(snapshot)
        historyVersion++
    }

    fun restoreSnapshot(snapshot: CanvasSnapshot) {
        val resized = snapshot.width != canvasWidth || snapshot.height != canvasHeight
        canvasWidth = snapshot.width
        canvasHeight = snapshot.height
        layers = snapshot.layers.map { it.copy(pixels = it.pixels.copyOf()) }
        activeLayerIdx = snapshot.activeLayerIdx.coerceIn(0, (layers.size - 1).coerceAtLeast(0))
        if (resized) selectionRect = null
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

    fun pushUndo() {
        pushUndoSnapshot()
        isDirty = true
    }

    fun updateActivePixels(newPixels: IntArray) {
        layers = layers.mapIndexed { idx, l ->
            if (idx == safeLayerIdx) l.copy(pixels = newPixels) else l
        }
        isDirty = true
    }

    fun applyMirror(points: List<PixelPoint>, w: Int, h: Int, mode: MirrorMode): List<PixelPoint> =
        PixelBitmapUtils.mirrorPoints(
            points = points,
            width = w,
            height = h,
            mirrorX = mode == MirrorMode.HORIZONTAL || mode == MirrorMode.BOTH,
            mirrorY = mode == MirrorMode.VERTICAL || mode == MirrorMode.BOTH
        )

    fun buildShapePoints(t: EditorTool, s: PixelPoint, e: PixelPoint, filled: Boolean): List<PixelPoint> = when (t) {
        EditorTool.LINE -> PixelBitmapUtils.bresenhamLine(s.x, s.y, e.x, e.y)
        EditorTool.RECTANGLE -> PixelBitmapUtils.rectanglePoints(s.x, s.y, e.x, e.y, filled)
        EditorTool.CIRCLE -> PixelBitmapUtils.ellipsePoints(s.x, s.y, e.x, e.y, filled)
        else -> emptyList()
    }

    fun resizeCanvasTo(newW: Int, newH: Int, scaleContent: Boolean) {
        val w = newW.coerceIn(8, 64)
        val h = newH.coerceIn(8, 64)
        if (w == canvasWidth && h == canvasHeight) return
        pushUndo()
        val oldW = canvasWidth
        val oldH = canvasHeight
        layers = layers.map { layer ->
            val resized = if (scaleContent && layer.pixels.size == oldW * oldH) {
                PixelBitmapUtils.scaleGridNearest(layer.pixels, oldW, oldH, w, h)
            } else {
                PixelBitmapUtils.resizeGrid(layer.pixels, oldW, oldH, w, h)
            }
            layer.copy(pixels = resized)
        }
        canvasWidth = w
        canvasHeight = h
        selectionRect = null
        vm.emitToast("Canvas grid set to ${w}×${h}")
    }

    fun buildCurrentAsset(): PixelAsset = initialAsset.copy(
        name = projectName.ifBlank { "Untitled" },
        category = category,
        width = canvasWidth,
        height = canvasHeight,
        layers = layers.map { it.copy(pixels = it.pixels.copyOf()) },
        updatedAt = System.currentTimeMillis()
    )

    // Latest state refs so pointerInput never captures stale pixels or tool state
    val latestLayers by rememberUpdatedState(layers)
    val latestLayerIdx by rememberUpdatedState(safeLayerIdx)
    val latestTool by rememberUpdatedState(tool)
    val latestMirror by rememberUpdatedState(mirrorMode)
    val latestFillShapes by rememberUpdatedState(fillShapes)
    val latestColor by rememberUpdatedState(activeColor)
    val latestPixelPerfect by rememberUpdatedState(pixelPerfect)
    val latestW by rememberUpdatedState(canvasWidth)
    val latestH by rememberUpdatedState(canvasHeight)

    val composited = remember(layers, canvasWidth, canvasHeight) {
        PixelBitmapUtils.compositeLayers(canvasWidth, canvasHeight, layers)
    }
    val latestComposited by rememberUpdatedState(composited)

    // PNG Export (SAF CreateDocument — zero storage permissions!)
    val exportPngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val merged = PixelBitmapUtils.compositeLayers(canvasWidth, canvasHeight, layers)
                val pngBytes = PixelBitmapUtils.exportPngBytes(canvasWidth, canvasHeight, merged, exportScale = 8)
                context.contentResolver.openOutputStream(uri)?.use { it.write(pngBytes) }
                vm.emitToast("Exported ${canvasWidth}×${canvasHeight} PNG successfully!")
            }.onFailure {
                vm.emitToast("Could not export PNG.")
            }
        }
    }

    // PNG Import (Zero-permission Android Photo Picker with bounded IO-thread decode!)
    val importPngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetW = canvasWidth
            val targetH = canvasHeight
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                            SecurityGuards.readBytesWithLimit(stream, SecurityGuards.MAX_IMAGE_IMPORT_BYTES)
                        } ?: return@runCatching null
                        PixelBitmapUtils.importPngToGrid(bytes, targetW, targetH)
                    }
                }
                result.onSuccess { imported ->
                    if (imported != null) {
                        pushUndo()
                        updateActivePixels(imported)
                        vm.emitToast("Imported image onto active layer!")
                    } else {
                        vm.emitToast("Image could not be imported (unsupported or too large).")
                    }
                }.onFailure { err ->
                    if (err is SecurityGuards.FileTooLargeException) {
                        vm.emitToast(err.message ?: "Image file is too large (max 10 MB).")
                    } else {
                        vm.emitToast("Could not import image.")
                    }
                }
            }
        }
    }

    var strokePoints by remember { mutableStateOf<List<PixelPoint>>(emptyList()) }
    var baseBeforeStroke by remember { mutableStateOf<IntArray?>(null) }
    var pendingStrokeSnapshot by remember { mutableStateOf<CanvasSnapshot?>(null) }
    var strokeLayerIdx by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Editor Bar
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
                    Text(
                        if (isDirty) "$projectName *" else projectName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    Text(
                        "${canvasWidth}×${canvasHeight} • ${category.label} • ${layers.size} layer(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { performUndo() },
                    enabled = canUndo,
                    modifier = Modifier.testTag("pixel_undo_btn")
                ) {
                    BadgedBox(
                        badge = {
                            if (undoCount > 0) {
                                Badge { Text(if (undoCount > 99) "99+" else undoCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo ($undoCount)"
                        )
                    }
                }
                IconButton(
                    onClick = { performRedo() },
                    enabled = canRedo,
                    modifier = Modifier.testTag("pixel_redo_btn")
                ) {
                    BadgedBox(
                        badge = {
                            if (redoCount > 0) {
                                Badge { Text(if (redoCount > 99) "99+" else redoCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo ($redoCount)"
                        )
                    }
                }
                IconButton(
                    onClick = {
                        vm.savePixelAsset(buildCurrentAsset(), rewardHobby = true)
                        isDirty = false
                    },
                    modifier = Modifier.testTag("pixel_save_btn")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save pixel project", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Project Name + Category
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = {
                        projectName = it
                        isDirty = true
                    },
                    label = { Text("Asset Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                AssetCategoryDropdown(
                    selectedCategory = category,
                    onSelect = { cat ->
                        if (cat != null && category != cat) {
                            category = cat
                            isDirty = true
                        }
                    },
                    includeAll = false,
                    prefix = null,
                    buttonTestTag = "pixel_editor_category_dropdown"
                )
            }

            // Adjustable Canvas Grid Size Selector (16×16, 32×32, 64×64, Custom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.AspectRatio,
                    contentDescription = "Canvas size",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Grid:", style = MaterialTheme.typography.labelLarge)
                FilterChip(
                    selected = canvasWidth == 16 && canvasHeight == 16,
                    onClick = { resizeCanvasTo(16, 16, scaleContent = false) },
                    label = { Text("16×16") },
                    modifier = Modifier.testTag("pixel_size_16")
                )
                FilterChip(
                    selected = canvasWidth == 32 && canvasHeight == 32,
                    onClick = { resizeCanvasTo(32, 32, scaleContent = false) },
                    label = { Text("32×32") },
                    modifier = Modifier.testTag("pixel_size_32")
                )
                FilterChip(
                    selected = canvasWidth == 64 && canvasHeight == 64,
                    onClick = { resizeCanvasTo(64, 64, scaleContent = false) },
                    label = { Text("64×64") },
                    modifier = Modifier.testTag("pixel_size_64")
                )
                FilterChip(
                    selected = !((canvasWidth == 16 && canvasHeight == 16) || (canvasWidth == 32 && canvasHeight == 32) || (canvasWidth == 64 && canvasHeight == 64)),
                    onClick = { showResizeDialog = true },
                    label = { Text("Custom") },
                    modifier = Modifier.testTag("pixel_size_custom")
                )
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("pixel_clear_layer_btn")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear active layer")
                }
            }

            // Transform Strip (Flip H/V, Rotate 90°, Wrap Nudge) — all undoable!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transform:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(
                    selected = false,
                    onClick = {
                        pushUndo()
                        updateActivePixels(PixelBitmapUtils.flipHorizontal(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight))
                        vm.emitToast("Flipped horizontally")
                    },
                    label = { Text("Flip H") },
                    modifier = Modifier.testTag("pixel_flip_h_btn")
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        pushUndo()
                        updateActivePixels(PixelBitmapUtils.flipVertical(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight))
                        vm.emitToast("Flipped vertically")
                    },
                    label = { Text("Flip V") },
                    modifier = Modifier.testTag("pixel_flip_v_btn")
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        pushUndo()
                        val oldW = canvasWidth
                        val oldH = canvasHeight
                        if (oldW == oldH) {
                            val (_, _, rot) = PixelBitmapUtils.rotate90Cw(layers[safeLayerIdx].pixels, oldW, oldH)
                            updateActivePixels(rot)
                        } else {
                            layers = layers.map { layer ->
                                val (_, _, rot) = PixelBitmapUtils.rotate90Cw(layer.pixels, oldW, oldH)
                                layer.copy(pixels = rot)
                            }
                            canvasWidth = oldH
                            canvasHeight = oldW
                            selectionRect = null
                        }
                        vm.emitToast("Rotated 90° clockwise")
                    },
                    label = { Text("90°") },
                    leadingIcon = { Icon(Icons.Rounded.RotateRight, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_rotate_90_btn")
                )
                IconButton(onClick = {
                    pushUndo()
                    updateActivePixels(PixelBitmapUtils.nudgePixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, -1, 0))
                }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Nudge layer left", Modifier.size(18.dp)) }
                IconButton(onClick = {
                    pushUndo()
                    updateActivePixels(PixelBitmapUtils.nudgePixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, 0, -1))
                }) { Icon(Icons.Rounded.ArrowUpward, "Nudge layer up", Modifier.size(18.dp)) }
                IconButton(onClick = {
                    pushUndo()
                    updateActivePixels(PixelBitmapUtils.nudgePixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, 0, 1))
                }) { Icon(Icons.Rounded.ArrowDownward, "Nudge layer down", Modifier.size(18.dp)) }
                IconButton(onClick = {
                    pushUndo()
                    updateActivePixels(PixelBitmapUtils.nudgePixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, 1, 0))
                }) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Nudge layer right", Modifier.size(18.dp)) }
            }

            // Drawing Canvas Area (Zoomable)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                val canvasBaseDp = (300f * zoomScale).dp

                Box(
                    modifier = Modifier
                        .size(
                            width = canvasBaseDp,
                            height = (canvasBaseDp * (canvasHeight.toFloat() / canvasWidth.toFloat()))
                        )
                        .border(2.dp, MaterialTheme.colorScheme.outline)
                        .testTag("pixel_drawing_canvas")
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val w = latestW
                                val h = latestH
                                val px = floor(offset.x / (size.width.toFloat() / w)).toInt().coerceIn(0, w - 1)
                                val py = floor(offset.y / (size.height.toFloat() / h)).toInt().coerceIn(0, h - 1)
                                val currLayerPixels = latestLayers[latestLayerIdx].pixels
                                when (latestTool) {
                                    EditorTool.PENCIL, EditorTool.LINE, EditorTool.RECTANGLE, EditorTool.CIRCLE -> {
                                        val pts = applyMirror(listOf(PixelPoint(px, py)), w, h, latestMirror)
                                        val next = currLayerPixels.copyOf()
                                        var changed = false
                                        pts.forEach { pt ->
                                            if (pt.x in 0 until w && pt.y in 0 until h) {
                                                val i = pt.y * w + pt.x
                                                if (next[i] != latestColor) {
                                                    next[i] = latestColor
                                                    changed = true
                                                }
                                            }
                                        }
                                        if (changed) {
                                            pushUndo()
                                            updateActivePixels(next)
                                        }
                                    }
                                    EditorTool.ERASER -> {
                                        val pts = applyMirror(listOf(PixelPoint(px, py)), w, h, latestMirror)
                                        val next = currLayerPixels.copyOf()
                                        var changed = false
                                        pts.forEach { pt ->
                                            if (pt.x in 0 until w && pt.y in 0 until h) {
                                                val i = pt.y * w + pt.x
                                                if (next[i] != 0) {
                                                    next[i] = 0
                                                    changed = true
                                                }
                                            }
                                        }
                                        if (changed) {
                                            pushUndo()
                                            updateActivePixels(next)
                                        }
                                    }
                                    EditorTool.FILL -> {
                                        val next = PixelBitmapUtils.floodFill(currLayerPixels, w, h, px, py, latestColor)
                                        if (!next.contentEquals(currLayerPixels)) {
                                            pushUndo()
                                            updateActivePixels(next)
                                        }
                                    }
                                    EditorTool.EYEDROPPER -> {
                                        val picked = latestComposited[py * w + px]
                                        if (AndroidColor.alpha(picked) > 0) {
                                            activeColor = picked
                                            tool = EditorTool.PENCIL
                                            vm.emitToast("Picked color #${String.format("%06X", 0xFFFFFF and picked)}")
                                        }
                                    }
                                    EditorTool.SELECT -> {
                                        selectionRect = PixelRect(px, py, (px + 4).coerceAtMost(w - 1), (py + 4).coerceAtMost(h - 1))
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val w = latestW
                                    val h = latestH
                                    val px = floor(offset.x / (size.width.toFloat() / w)).toInt().coerceIn(0, w - 1)
                                    val py = floor(offset.y / (size.height.toFloat() / h)).toInt().coerceIn(0, h - 1)
                                    when (latestTool) {
                                        EditorTool.PENCIL, EditorTool.ERASER -> {
                                            strokeLayerIdx = latestLayerIdx
                                            val captured = snapshotState()
                                            pendingStrokeSnapshot = captured
                                            baseBeforeStroke = captured.layers[strokeLayerIdx].pixels.copyOf()
                                            strokePoints = listOf(PixelPoint(px, py))
                                            val next = captured.layers[strokeLayerIdx].pixels.copyOf()
                                            val drawColor = if (latestTool == EditorTool.ERASER) 0 else latestColor
                                            applyMirror(strokePoints, w, h, latestMirror).forEach { pt ->
                                                if (pt.x in 0 until w && pt.y in 0 until h) next[pt.y * w + pt.x] = drawColor
                                            }
                                            updateActivePixels(next)
                                        }
                                        EditorTool.LINE, EditorTool.RECTANGLE, EditorTool.CIRCLE -> {
                                            val start = PixelPoint(px, py)
                                            shapeStart = start
                                            previewPoints = applyMirror(listOf(start), w, h, latestMirror)
                                        }
                                        EditorTool.SELECT -> {
                                            selectionRect = PixelRect(px, py, px, py)
                                        }
                                        else -> {}
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = latestW
                                    val h = latestH
                                    val px = floor(change.position.x / (size.width.toFloat() / w)).toInt().coerceIn(0, w - 1)
                                    val py = floor(change.position.y / (size.height.toFloat() / h)).toInt().coerceIn(0, h - 1)
                                    if (latestTool == EditorTool.SELECT) {
                                        val s = selectionRect ?: PixelRect(px, py, px, py)
                                        selectionRect = PixelRect(minOf(s.left, px), minOf(s.top, py), maxOf(s.left, px), maxOf(s.top, py))
                                        return@detectDragGestures
                                    }
                                    if (latestTool == EditorTool.LINE || latestTool == EditorTool.RECTANGLE || latestTool == EditorTool.CIRCLE) {
                                        val start = shapeStart ?: PixelPoint(px, py)
                                        val raw = buildShapePoints(latestTool, start, PixelPoint(px, py), latestFillShapes)
                                        previewPoints = applyMirror(raw, w, h, latestMirror)
                                        return@detectDragGestures
                                    }
                                    if (latestTool == EditorTool.PENCIL || latestTool == EditorTool.ERASER) {
                                        val prev = strokePoints.lastOrNull() ?: PixelPoint(px, py)
                                        val seg = PixelBitmapUtils.bresenhamLine(prev.x, prev.y, px, py)
                                        val combined = strokePoints + seg.drop(1)
                                        strokePoints = combined
                                        val finalPts = if (latestPixelPerfect && latestTool == EditorTool.PENCIL) {
                                            PixelBitmapUtils.filterPixelPerfect(combined)
                                        } else combined
                                        val mirrored = applyMirror(finalPts, w, h, latestMirror)
                                        val base = (baseBeforeStroke ?: latestLayers[latestLayerIdx].pixels).copyOf()
                                        val drawColor = if (latestTool == EditorTool.ERASER) 0 else latestColor
                                        mirrored.forEach { pt ->
                                            if (pt.x in 0 until w && pt.y in 0 until h) {
                                                base[pt.y * w + pt.x] = drawColor
                                            }
                                        }
                                        updateActivePixels(base)
                                    }
                                },
                                onDragEnd = {
                                    if (shapeStart != null && previewPoints.isNotEmpty()) {
                                        val w = latestW
                                        val h = latestH
                                        val curr = latestLayers[latestLayerIdx].pixels
                                        val next = curr.copyOf()
                                        previewPoints.forEach { pt ->
                                            if (pt.x in 0 until w && pt.y in 0 until h) next[pt.y * w + pt.x] = latestColor
                                        }
                                        if (!next.contentEquals(curr)) {
                                            pushUndo()
                                            updateActivePixels(next)
                                        }
                                        shapeStart = null
                                        previewPoints = emptyList()
                                    }
                                    val preStroke = pendingStrokeSnapshot
                                    val base = baseBeforeStroke
                                    if (preStroke != null && base != null) {
                                        val after = latestLayers.getOrNull(strokeLayerIdx)?.pixels
                                        if (after != null && !after.contentEquals(base)) {
                                            pushUndoSnapshot(preStroke)
                                        }
                                    }
                                    pendingStrokeSnapshot = null
                                    baseBeforeStroke = null
                                    strokePoints = emptyList()
                                },
                                onDragCancel = {
                                    shapeStart = null
                                    previewPoints = emptyList()
                                    val preStroke = pendingStrokeSnapshot
                                    val base = baseBeforeStroke
                                    if (preStroke != null && base != null) {
                                        val after = latestLayers.getOrNull(strokeLayerIdx)?.pixels
                                        if (after != null && !after.contentEquals(base)) {
                                            pushUndoSnapshot(preStroke)
                                        }
                                    }
                                    pendingStrokeSnapshot = null
                                    baseBeforeStroke = null
                                    strokePoints = emptyList()
                                }
                            )
                        }
                ) {
                    if (showChecker) {
                        CheckerboardBackground(modifier = Modifier.fillMaxSize(), cellSizePx = 12f)
                    } else {
                        Box(Modifier.fillMaxSize().background(Color.White))
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cw = size.width / canvasWidth
                        val ch = size.height / canvasHeight
                        for (y in 0 until canvasHeight) {
                            for (x in 0 until canvasWidth) {
                                val argb = composited[y * canvasWidth + x]
                                if (AndroidColor.alpha(argb) > 0) {
                                    drawRect(
                                        color = Color(argb),
                                        topLeft = Offset(x * cw, y * ch),
                                        size = Size(cw + 0.5f, ch + 0.5f)
                                    )
                                }
                            }
                        }
                        if (previewPoints.isNotEmpty()) {
                            val ghost = Color(activeColor).copy(alpha = 0.72f)
                            previewPoints.forEach { pt ->
                                if (pt.x in 0 until canvasWidth && pt.y in 0 until canvasHeight) {
                                    drawRect(
                                        color = ghost,
                                        topLeft = Offset(pt.x * cw, pt.y * ch),
                                        size = Size(cw + 0.5f, ch + 0.5f)
                                    )
                                }
                            }
                        }
                        if (showGrid && cw >= 3f) {
                            val gridColor = Color.Black.copy(alpha = 0.16f)
                            for (x in 1 until canvasWidth) {
                                drawLine(gridColor, Offset(x * cw, 0f), Offset(x * cw, size.height), strokeWidth = 1f)
                            }
                            for (y in 1 until canvasHeight) {
                                drawLine(gridColor, Offset(0f, y * ch), Offset(size.width, y * ch), strokeWidth = 1f)
                            }
                        }
                        if (mirrorMode != MirrorMode.OFF) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            val guideColor = Color(0xFF2F8492).copy(alpha = 0.85f)
                            if (mirrorMode == MirrorMode.HORIZONTAL || mirrorMode == MirrorMode.BOTH) {
                                val mx = size.width / 2f
                                drawLine(guideColor, Offset(mx, 0f), Offset(mx, size.height), strokeWidth = 2.5f, pathEffect = dash)
                            }
                            if (mirrorMode == MirrorMode.VERTICAL || mirrorMode == MirrorMode.BOTH) {
                                val my = size.height / 2f
                                drawLine(guideColor, Offset(0f, my), Offset(size.width, my), strokeWidth = 2.5f, pathEffect = dash)
                            }
                        }
                        selectionRect?.let { r ->
                            drawRect(
                                color = Color(0xFF2F8492).copy(alpha = 0.18f),
                                topLeft = Offset(r.left * cw, r.top * ch),
                                size = Size(r.width * cw, r.height * ch)
                            )
                            drawRect(
                                color = Color(0xFF2F8492),
                                topLeft = Offset(r.left * cw, r.top * ch),
                                size = Size(r.width * cw, r.height * ch),
                                style = Stroke(width = 3f)
                            )
                        }
                    }
                }
            }

            // Selection Nudge Bar (when Select & Move has an active region)
            if (tool == EditorTool.SELECT && selectionRect != null) {
                CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Move Selection", style = MaterialTheme.typography.labelLarge)
                        Row {
                            IconButton(onClick = {
                                val r = selectionRect ?: return@IconButton
                                pushUndo()
                                updateActivePixels(PixelBitmapUtils.moveRectPixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, r, -1, 0))
                                selectionRect = PixelRect((r.left - 1).coerceAtLeast(0), r.top, (r.right - 1).coerceAtLeast(0), r.bottom)
                            }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Move left") }
                            IconButton(onClick = {
                                val r = selectionRect ?: return@IconButton
                                pushUndo()
                                updateActivePixels(PixelBitmapUtils.moveRectPixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, r, 0, -1))
                                selectionRect = PixelRect(r.left, (r.top - 1).coerceAtLeast(0), r.right, (r.bottom - 1).coerceAtLeast(0))
                            }) { Icon(Icons.Rounded.ArrowUpward, "Move up") }
                            IconButton(onClick = {
                                val r = selectionRect ?: return@IconButton
                                pushUndo()
                                updateActivePixels(PixelBitmapUtils.moveRectPixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, r, 0, 1))
                                selectionRect = PixelRect(r.left, (r.top + 1).coerceAtMost(canvasHeight - 1), r.right, (r.bottom + 1).coerceAtMost(canvasHeight - 1))
                            }) { Icon(Icons.Rounded.ArrowDownward, "Move down") }
                            IconButton(onClick = {
                                val r = selectionRect ?: return@IconButton
                                pushUndo()
                                updateActivePixels(PixelBitmapUtils.moveRectPixels(layers[safeLayerIdx].pixels, canvasWidth, canvasHeight, r, 1, 0))
                                selectionRect = PixelRect((r.left + 1).coerceAtMost(canvasWidth - 1), r.top, (r.right + 1).coerceAtMost(canvasWidth - 1), r.bottom)
                            }) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Move right") }
                        }
                    }
                }
            }

            // Tool Ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = tool == EditorTool.PENCIL,
                    onClick = { tool = EditorTool.PENCIL },
                    label = { Text("Pencil") },
                    leadingIcon = { Icon(Icons.Rounded.Brush, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_pencil")
                )
                FilterChip(
                    selected = tool == EditorTool.ERASER,
                    onClick = { tool = EditorTool.ERASER },
                    label = { Text("Eraser") },
                    leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_eraser")
                )
                FilterChip(
                    selected = tool == EditorTool.FILL,
                    onClick = { tool = EditorTool.FILL },
                    label = { Text("Fill") },
                    leadingIcon = { Icon(Icons.Rounded.FormatColorFill, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_fill")
                )
                FilterChip(
                    selected = tool == EditorTool.EYEDROPPER,
                    onClick = { tool = EditorTool.EYEDROPPER },
                    label = { Text("Pick") },
                    leadingIcon = { Icon(Icons.Rounded.Colorize, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_picker")
                )
                FilterChip(
                    selected = tool == EditorTool.SELECT,
                    onClick = { tool = EditorTool.SELECT },
                    label = { Text("Select") },
                    leadingIcon = { Icon(Icons.Rounded.OpenWith, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_select")
                )
                FilterChip(
                    selected = tool == EditorTool.LINE,
                    onClick = { tool = EditorTool.LINE },
                    label = { Text("Line") },
                    leadingIcon = { Icon(Icons.Rounded.HorizontalRule, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_line")
                )
                FilterChip(
                    selected = tool == EditorTool.RECTANGLE,
                    onClick = { tool = EditorTool.RECTANGLE },
                    label = { Text("Rect") },
                    leadingIcon = { Icon(Icons.Rounded.CropSquare, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_rect")
                )
                FilterChip(
                    selected = tool == EditorTool.CIRCLE,
                    onClick = { tool = EditorTool.CIRCLE },
                    label = { Text("Circle") },
                    leadingIcon = { Icon(Icons.Rounded.Circle, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_tool_circle")
                )
            }

            // Toggles: Symmetry, Fill Shapes, Pixel-Perfect, Grid, Checker, Layers, Zoom
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = mirrorMode != MirrorMode.OFF,
                    onClick = {
                        val all = MirrorMode.entries
                        mirrorMode = all[(all.indexOf(mirrorMode) + 1) % all.size]
                    },
                    label = { Text("Mirror: ${mirrorMode.label}") },
                    leadingIcon = { Icon(Icons.Rounded.Flip, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_toggle_mirror")
                )
                if (tool == EditorTool.RECTANGLE || tool == EditorTool.CIRCLE) {
                    FilterChip(
                        selected = fillShapes,
                        onClick = { fillShapes = !fillShapes },
                        label = { Text(if (fillShapes) "Filled" else "Outline") },
                        modifier = Modifier.testTag("pixel_toggle_fill_shape")
                    )
                }
                FilterChip(
                    selected = pixelPerfect,
                    onClick = { pixelPerfect = !pixelPerfect },
                    label = { Text("Pixel-Perfect") },
                    modifier = Modifier.testTag("pixel_toggle_perfect")
                )
                FilterChip(
                    selected = showGrid,
                    onClick = { showGrid = !showGrid },
                    label = { Text("Grid") },
                    leadingIcon = { Icon(Icons.Rounded.GridOn, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_toggle_grid")
                )
                FilterChip(
                    selected = showChecker,
                    onClick = { showChecker = !showChecker },
                    label = { Text("Alpha BG") }
                )
                FilterChip(
                    selected = showLayersPanel,
                    onClick = { showLayersPanel = !showLayersPanel },
                    label = { Text("Layers (${layers.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Layers, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("pixel_toggle_layers")
                )
                IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.75f) }) {
                    Icon(Icons.Rounded.ZoomOut, "Zoom out canvas")
                }
                IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.5f) }) {
                    Icon(Icons.Rounded.ZoomIn, "Zoom in canvas")
                }
            }

            // Layers Panel (max 6, reorder, duplicate, merge down, opacity, visibility, delete)
            if (showLayersPanel) {
                CozyCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Layers (max 6 • top draws last)", style = MaterialTheme.typography.titleSmall)
                        TextButton(
                            onClick = {
                                if (layers.size < 6) {
                                    pushUndo()
                                    val newLayer = PixelLayer("l_${UUID.randomUUID().toString().take(5)}", "Layer ${layers.size + 1}", true, IntArray(canvasWidth * canvasHeight))
                                    layers = layers + newLayer
                                    activeLayerIdx = layers.lastIndex
                                }
                            },
                            enabled = layers.size < 6
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                            Text("Add")
                        }
                    }
                    layers.forEachIndexed { idx, l ->
                        val isActive = idx == safeLayerIdx
                        Surface(
                            onClick = { activeLayerIdx = idx },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        pushUndo()
                                        layers = layers.mapIndexed { i, it -> if (i == idx) it.copy(visible = !it.visible) else it }
                                    }) {
                                        Icon(if (l.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, "Toggle visibility")
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(l.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                        Text("${(l.opacity * 100).toInt()}% opacity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (idx > 0) {
                                        IconButton(onClick = {
                                            pushUndo()
                                            val mutable = layers.toMutableList()
                                            val item = mutable.removeAt(idx)
                                            mutable.add(idx - 1, item)
                                            layers = mutable
                                            activeLayerIdx = idx - 1
                                        }) {
                                            Icon(Icons.Rounded.ArrowUpward, "Move layer down in stack", Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < layers.lastIndex) {
                                        IconButton(onClick = {
                                            pushUndo()
                                            val mutable = layers.toMutableList()
                                            val item = mutable.removeAt(idx)
                                            mutable.add(idx + 1, item)
                                            layers = mutable
                                            activeLayerIdx = idx + 1
                                        }) {
                                            Icon(Icons.Rounded.ArrowDownward, "Move layer up in stack", Modifier.size(18.dp))
                                        }
                                    }
                                    if (layers.size < 6) {
                                        IconButton(onClick = {
                                            pushUndo()
                                            val dup = l.copy(
                                                id = "l_${UUID.randomUUID().toString().take(5)}",
                                                name = "${l.name} Copy",
                                                pixels = l.pixels.copyOf()
                                            )
                                            val mutable = layers.toMutableList()
                                            mutable.add(idx + 1, dup)
                                            layers = mutable
                                            activeLayerIdx = idx + 1
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, "Duplicate layer", Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx > 0) {
                                        IconButton(onClick = {
                                            pushUndo()
                                            val below = layers[idx - 1]
                                            val merged = PixelBitmapUtils.compositeLayers(canvasWidth, canvasHeight, listOf(below.copy(visible = true), l.copy(visible = true)))
                                            val mutable = layers.toMutableList()
                                            mutable[idx - 1] = below.copy(pixels = merged, opacity = 1f)
                                            mutable.removeAt(idx)
                                            layers = mutable
                                            activeLayerIdx = idx - 1
                                        }) {
                                            Icon(Icons.Rounded.MergeType, "Merge layer down", Modifier.size(18.dp))
                                        }
                                    }
                                    if (layers.size > 1) {
                                        IconButton(onClick = {
                                            pushUndo()
                                            layers = layers.filterIndexed { i, _ -> i != idx }
                                            activeLayerIdx = activeLayerIdx.coerceAtMost(layers.lastIndex)
                                        }) {
                                            Icon(Icons.Rounded.Delete, "Delete layer", Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (isActive) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Opacity", style = MaterialTheme.typography.labelSmall)
                                        Slider(
                                            value = l.opacity,
                                            onValueChange = { v ->
                                                layers = layers.mapIndexed { i, it -> if (i == idx) it.copy(opacity = v) else it }
                                                isDirty = true
                                            },
                                            valueRange = 0.1f..1f,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${(l.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Palette Editor Strip (Multiple Named Palettes + Add/Delete Swatch)
            CozyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(activeColor))
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(5.dp))
                        )
                        Column {
                            Text("Palette: $resolvedPaletteName", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "#${String.format("%06X", 0xFFFFFF and activeColor)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = editPaletteMode,
                            onClick = { editPaletteMode = !editPaletteMode },
                            label = { Text(if (editPaletteMode) "Done" else "Edit") },
                            modifier = Modifier.testTag("pixel_edit_palette_btn")
                        )
                        TextButton(
                            onClick = { showColorDialog = true },
                            modifier = Modifier.testTag("pixel_custom_color_btn")
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                            Text("Color")
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    paletteNames.forEach { pName ->
                        FilterChip(
                            selected = pName == resolvedPaletteName,
                            onClick = { activePaletteName = pName },
                            label = { Text(pName) }
                        )
                    }
                    TextButton(
                        onClick = { showNewPaletteDialog = true },
                        modifier = Modifier.testTag("pixel_new_palette_btn")
                    ) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                        Text("Palette")
                    }
                    if (editPaletteMode && resolvedPaletteName !in setOf("Cozy", "Pastel", "Forest")) {
                        TextButton(onClick = {
                            vm.deletePaletteByName(resolvedPaletteName)
                            activePaletteName = "Cozy"
                        }) {
                            Text("Delete Palette", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(activePaletteColors, key = { it.id }) { pc ->
                        Box {
                            PixelSwatch(
                                color = Color(pc.argb),
                                selected = activeColor == pc.argb,
                                onClick = {
                                    if (editPaletteMode) {
                                        if (activePaletteColors.size > 1) vm.deletePaletteColor(pc.id)
                                        else vm.emitToast("Keep at least 1 swatch in a palette.")
                                    } else {
                                        activeColor = pc.argb
                                        if (tool == EditorTool.ERASER) tool = EditorTool.PENCIL
                                    }
                                },
                                label = if (editPaletteMode) "Delete swatch #${Integer.toHexString(pc.argb)}" else "Swatch #${Integer.toHexString(pc.argb)}"
                            )
                            if (editPaletteMode) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.align(Alignment.TopEnd).size(16.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, null, tint = MaterialTheme.colorScheme.onError, modifier = Modifier.padding(2.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Save / Export / Import / Animate Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        vm.savePixelAsset(buildCurrentAsset(), rewardHobby = true)
                        isDirty = false
                    },
                    modifier = Modifier.testTag("pixel_save_bottom_btn")
                ) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Local")
                }
                OutlinedButton(
                    onClick = {
                        exportPngLauncher.launch("${projectName.lowercase().replace(" ", "_")}.png")
                    },
                    modifier = Modifier.testTag("pixel_export_png_btn")
                ) {
                    Icon(Icons.Rounded.FileDownload, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PNG")
                }
                OutlinedButton(onClick = {
                    importPngLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Rounded.FileUpload, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import PNG")
                }
                OutlinedButton(onClick = {
                    val saved = buildCurrentAsset()
                    vm.savePixelAsset(saved, rewardHobby = true)
                    isDirty = false
                    onCreateAnimation(saved)
                }) {
                    Icon(Icons.Rounded.Movie, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Animate")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Custom Color Picker Dialog with HEX input + RGB sliders
    if (showColorDialog) {
        var r by remember { mutableFloatStateOf(AndroidColor.red(activeColor).toFloat()) }
        var g by remember { mutableFloatStateOf(AndroidColor.green(activeColor).toFloat()) }
        var b by remember { mutableFloatStateOf(AndroidColor.blue(activeColor).toFloat()) }
        var hexInput by remember { mutableStateOf(String.format("%06X", 0xFFFFFF and activeColor)) }
        val previewArgb = AndroidColor.rgb(r.toInt(), g.toInt(), b.toInt())
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text("Custom Palette Color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(previewArgb))
                            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val cleaned = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                            hexInput = cleaned
                            if (cleaned.length == 6) {
                                runCatching {
                                    val parsed = AndroidColor.parseColor("#$cleaned")
                                    r = AndroidColor.red(parsed).toFloat()
                                    g = AndroidColor.green(parsed).toFloat()
                                    b = AndroidColor.blue(parsed).toFloat()
                                }
                            }
                        },
                        label = { Text("HEX (#RRGGBB)") },
                        singleLine = true
                    )
                    Text("Red: ${r.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = r, onValueChange = {
                        r = it
                        hexInput = String.format("%06X", 0xFFFFFF and AndroidColor.rgb(r.toInt(), g.toInt(), b.toInt()))
                    }, valueRange = 0f..255f)
                    Text("Green: ${g.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = g, onValueChange = {
                        g = it
                        hexInput = String.format("%06X", 0xFFFFFF and AndroidColor.rgb(r.toInt(), g.toInt(), b.toInt()))
                    }, valueRange = 0f..255f)
                    Text("Blue: ${b.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = b, onValueChange = {
                        b = it
                        hexInput = String.format("%06X", 0xFFFFFF and AndroidColor.rgb(r.toInt(), g.toInt(), b.toInt()))
                    }, valueRange = 0f..255f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    activeColor = previewArgb
                    vm.addPaletteColor(previewArgb, resolvedPaletteName)
                    showColorDialog = false
                }) { Text("Save to $resolvedPaletteName") }
            },
            dismissButton = {
                TextButton(onClick = { showColorDialog = false }) { Text("Cancel") }
            }
        )
    }

    // New Named Palette Dialog
    if (showNewPaletteDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewPaletteDialog = false },
            title = { Text("Create Named Palette") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Starts with your currently active color so you can build a custom set.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Palette Name") },
                        placeholder = { Text("e.g. Sunset Beach") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newName.trim()
                        if (clean.isNotEmpty()) {
                            vm.createNamedPalette(clean, listOf(activeColor, 0xFFFFF8EE.toInt(), 0xFF2B2118.toInt(), 0xFFF2CB5B.toInt()))
                            activePaletteName = clean
                        }
                        showNewPaletteDialog = false
                    },
                    enabled = newName.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewPaletteDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Custom Canvas Resize Dialog
    if (showResizeDialog) {
        var customW by remember { mutableStateOf(canvasWidth.toString()) }
        var customH by remember { mutableStateOf(canvasHeight.toString()) }
        var scaleArt by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showResizeDialog = false },
            title = { Text("Adjust Canvas Grid") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customW,
                            onValueChange = { customW = it.filter(Char::isDigit).take(2) },
                            label = { Text("Width (8-64)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customH,
                            onValueChange = { customH = it.filter(Char::isDigit).take(2) },
                            label = { Text("Height (8-64)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = !scaleArt, onClick = { scaleArt = false }, label = { Text("Crop / Pad") })
                        FilterChip(selected = scaleArt, onClick = { scaleArt = true }, label = { Text("Scale Art") })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    resizeCanvasTo(customW.toIntOrNull() ?: canvasWidth, customH.toIntOrNull() ?: canvasHeight, scaleContent = scaleArt)
                    showResizeDialog = false
                }) { Text("Apply Size") }
            },
            dismissButton = {
                TextButton(onClick = { showResizeDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Clear Layer Confirmation Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Active Layer?") },
            text = { Text("This empties ${layers[safeLayerIdx].name}. You can undo it anytime.") },
            confirmButton = {
                Button(onClick = {
                    val empty = IntArray(canvasWidth * canvasHeight)
                    if (!layers[safeLayerIdx].pixels.contentEquals(empty)) {
                        pushUndo()
                        updateActivePixels(empty)
                    }
                    showClearDialog = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Unsaved Changes Confirmation Dialog
    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Save your changes?") },
            text = { Text("You have unsaved edits in \"$projectName\". Save before leaving the studio?") },
            confirmButton = {
                Button(onClick = {
                    vm.savePixelAsset(buildCurrentAsset(), rewardHobby = true)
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
