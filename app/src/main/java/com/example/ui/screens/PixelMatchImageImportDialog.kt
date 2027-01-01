package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchCanvasSize
import com.example.graphics.PixelMatchConversionResult
import com.example.graphics.PixelMatchImageProcessor
import com.example.ui.components.CozyDropdownSelector
import com.example.ui.components.RawPixelFrameImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Interactive local converter dialog allowing players to crop, resize, adjust color count,
 * preview the pixel-art reference side-by-side against their original PNG/JPG/WEBP photo,
 * and save it (preserving the original uploaded image) into their Personal Collection.
 */
@Composable
fun PixelMatchImageImportDialog(
    sourceBitmap: Bitmap,
    folders: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        folder: String,
        result: PixelMatchConversionResult,
        playNow: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("My Photo Art") }
    var selectedFolder by remember { mutableStateOf(folders.firstOrNull() ?: "Cozy Photos") }
    var selectedSize by remember { mutableStateOf(MatchCanvasSize.SIZE_16) }
    var colorCount by remember { mutableIntStateOf(8) }
    var cropZoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0.5f) }
    var panY by remember { mutableFloatStateOf(0.5f) }
    var preview by remember { mutableStateOf<PixelMatchConversionResult?>(null) }

    LaunchedEffect(sourceBitmap, selectedSize, colorCount, cropZoom, panX, panY) {
        preview = withContext(Dispatchers.Default) {
            PixelMatchImageProcessor.convertToPixelReference(
                source = sourceBitmap,
                targetDim = selectedSize.dim,
                colorCount = colorCount,
                cropZoom = cropZoom,
                panX = panX,
                panY = panY
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Challenge") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Original", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        val cropBmp = remember(sourceBitmap, cropZoom, panX, panY) {
                            val r = PixelMatchImageProcessor.computeSquareCropRect(
                                sourceBitmap.width, sourceBitmap.height, cropZoom, panX, panY
                            )
                            runCatching {
                                Bitmap.createBitmap(
                                    sourceBitmap,
                                    r.left,
                                    r.top,
                                    r.width().coerceAtLeast(1),
                                    r.height().coerceAtLeast(1)
                                )
                            }.getOrNull()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cropBmp != null) {
                                Image(
                                    bitmap = cropBmp.asImageBitmap(),
                                    contentDescription = "Cropped original preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Pixel Reference (${selectedSize.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val p = preview
                            if (p != null) {
                                RawPixelFrameImage(
                                    cacheKey = "pm_imp_${p.width}_${p.pixels.contentHashCode()}",
                                    width = p.width,
                                    height = p.height,
                                    pixels = p.pixels,
                                    contentDescription = "Pixel-art reference preview",
                                    showCheckerboard = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                preview?.let { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DifficultyBadge(p.difficulty)
                        Text(
                            "${p.palette.size} colors • original kept",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        p.palette.take(12).forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(argb))
                                    .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Challenge Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pm_import_name_input")
                )

                CozyDropdownSelector(
                    selectedLabel = selectedFolder,
                    options = folders,
                    selectedOption = selectedFolder,
                    optionLabel = { it },
                    onSelect = { selectedFolder = it },
                    prefix = "Folder:",
                    buttonTestTag = "pm_import_folder_dropdown",
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Pixel Resolution", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MatchCanvasSize.entries.forEach { sz ->
                        FilterChip(
                            selected = selectedSize == sz,
                            onClick = { selectedSize = sz },
                            label = { Text(sz.label, maxLines = 1) },
                            modifier = Modifier.testTag("pm_import_size_${sz.dim}")
                        )
                    }
                }

                Text("Colors: $colorCount", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = colorCount.toFloat(),
                    onValueChange = { colorCount = it.roundToInt().coerceIn(2, 16) },
                    valueRange = 2f..16f,
                    steps = 13,
                    modifier = Modifier.testTag("pm_import_colors_slider")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Crop Zoom: ${"%.1f".format(cropZoom)}×", style = MaterialTheme.typography.labelMedium)
                        Slider(value = cropZoom, onValueChange = { cropZoom = it }, valueRange = 1f..3.5f)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pan X", style = MaterialTheme.typography.labelSmall)
                                Slider(value = panX, onValueChange = { panX = it }, valueRange = 0f..1f)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pan Y", style = MaterialTheme.typography.labelSmall)
                                Slider(value = panY, onValueChange = { panY = it }, valueRange = 0f..1f)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    enabled = preview != null,
                    onClick = { preview?.let { onSave(name, selectedFolder, it, false) } },
                    modifier = Modifier.testTag("pm_import_save_btn")
                ) { Text("Save") }
                Button(
                    enabled = preview != null,
                    onClick = { preview?.let { onSave(name, selectedFolder, it, true) } },
                    modifier = Modifier.testTag("pm_import_save_play_btn")
                ) { Text("Save & Play") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
