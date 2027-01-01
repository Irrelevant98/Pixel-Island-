package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchDifficulty
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.OceanTeal
import com.example.ui.theme.SunlitGold
import com.example.ui.theme.TerracottaCoral
import kotlin.math.floor

/**
 * Interactive pixel-art canvas supporting touch tap, drag-to-paint,
 * desktop mouse hover cursor highlights, zoom scaling, optional grid lines,
 * and an optional translucent reference ghost overlay.
 */
@Composable
fun PixelMatchInteractiveCanvas(
    width: Int,
    height: Int,
    pixels: IntArray,
    showGrid: Boolean,
    zoomScale: Float,
    overlayReference: IntArray? = null,
    overlayAlpha: Float = 0f,
    onStrokeStart: () -> Unit,
    onPaintCell: (x: Int, y: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnStrokeStart by rememberUpdatedState(onStrokeStart)
    val latestOnPaintCell by rememberUpdatedState(onPaintCell)
    val latestW by rememberUpdatedState(width)
    val latestH by rememberUpdatedState(height)
    var hoverCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val checkerLight = MaterialTheme.colorScheme.surface
    val checkerDark = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val hoverColor = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        val baseSide = minOf(maxWidth, maxHeight).coerceAtLeast(180.dp)
        val zoomedSide = baseSide * zoomScale.coerceIn(0.8f, 3.0f)
        val scrollNeeded = zoomScale > 1.02f
        val hScroll = rememberScrollState()
        val vScroll = rememberScrollState()

        val containerMod = if (scrollNeeded) {
            Modifier
                .fillMaxSize()
                .horizontalScroll(hScroll)
                .verticalScroll(vScroll)
        } else {
            Modifier.fillMaxSize()
        }

        Box(
            modifier = containerMod.padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(zoomedSide)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .testTag("pixel_match_canvas")
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pos = event.changes.firstOrNull()?.position ?: continue
                                when (event.type) {
                                    PointerEventType.Move, PointerEventType.Enter -> {
                                        val cw = size.width / latestW.toFloat()
                                        val ch = size.height / latestH.toFloat()
                                        val gx = floor(pos.x / cw).toInt()
                                        val gy = floor(pos.y / ch).toInt()
                                        hoverCell = if (gx in 0 until latestW && gy in 0 until latestH) gx to gy else null
                                    }
                                    PointerEventType.Exit -> hoverCell = null
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .pointerInput(width, height) {
                        detectTapGestures { offset ->
                            val cw = size.width / latestW.toFloat()
                            val ch = size.height / latestH.toFloat()
                            val gx = floor(offset.x / cw).toInt()
                            val gy = floor(offset.y / ch).toInt()
                            if (gx in 0 until latestW && gy in 0 until latestH) {
                                latestOnStrokeStart()
                                latestOnPaintCell(gx, gy)
                            }
                        }
                    }
                    .pointerInput(width, height) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val cw = size.width / latestW.toFloat()
                                val ch = size.height / latestH.toFloat()
                                val gx = floor(start.x / cw).toInt()
                                val gy = floor(start.y / ch).toInt()
                                if (gx in 0 until latestW && gy in 0 until latestH) {
                                    latestOnStrokeStart()
                                    latestOnPaintCell(gx, gy)
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val cw = size.width / latestW.toFloat()
                                val ch = size.height / latestH.toFloat()
                                val gx = floor(change.position.x / cw).toInt()
                                val gy = floor(change.position.y / ch).toInt()
                                if (gx in 0 until latestW && gy in 0 until latestH) {
                                    hoverCell = gx to gy
                                    latestOnPaintCell(gx, gy)
                                }
                            }
                        )
                    }
            ) {
                val cw = size.width / width.toFloat()
                val ch = size.height / height.toFloat()

                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val tl = Offset(x * cw, y * ch)
                        val sz = Size(cw + 0.5f, ch + 0.5f)
                        drawRect(
                            color = if ((x + y) % 2 == 0) checkerLight else checkerDark,
                            topLeft = tl,
                            size = sz
                        )
                        if (overlayReference != null && overlayAlpha > 0.01f) {
                            val rc = overlayReference.getOrElse(y * width + x) { 0 }
                            if (((rc ushr 24) and 0xFF) > 16) {
                                drawRect(
                                    color = Color(rc).copy(alpha = overlayAlpha.coerceIn(0f, 0.7f)),
                                    topLeft = tl,
                                    size = sz
                                )
                            }
                        }
                        val c = pixels.getOrElse(y * width + x) { 0 }
                        if (((c ushr 24) and 0xFF) > 0) {
                            drawRect(color = Color(c), topLeft = tl, size = sz)
                        }
                    }
                }

                if (showGrid) {
                    for (x in 1 until width) {
                        val px = x * cw
                        drawLine(gridColor, Offset(px, 0f), Offset(px, size.height), strokeWidth = 1f)
                    }
                    for (y in 1 until height) {
                        val py = y * ch
                        drawLine(gridColor, Offset(0f, py), Offset(size.width, py), strokeWidth = 1f)
                    }
                }

                hoverCell?.let { (hx, hy) ->
                    if (hx in 0 until width && hy in 0 until height) {
                        drawRect(
                            color = hoverColor,
                            topLeft = Offset(hx * cw, hy * ch),
                            size = Size(cw, ch),
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
            }
        }
    }
}

/** Crisp static pixel preview badge for difficulty chips and compact score cards. */
@Composable
fun DifficultyBadge(difficulty: MatchDifficulty, modifier: Modifier = Modifier) {
    val bg = when (difficulty) {
        MatchDifficulty.BEGINNER -> MeadowGreen.copy(alpha = 0.16f)
        MatchDifficulty.INTERMEDIATE -> OceanTeal.copy(alpha = 0.16f)
        MatchDifficulty.ADVANCED -> SunlitGold.copy(alpha = 0.22f)
        MatchDifficulty.EXPERT -> TerracottaCoral.copy(alpha = 0.18f)
    }
    val fg = when (difficulty) {
        MatchDifficulty.BEGINNER -> MeadowGreen
        MatchDifficulty.INTERMEDIATE -> OceanTeal
        MatchDifficulty.ADVANCED -> Color(0xFF9C6914)
        MatchDifficulty.EXPERT -> TerracottaCoral
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = difficulty.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ScoreMetricRow(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "$value%",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        LinearProgressIndicator(
            progress = { (value.coerceIn(0, 100)) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(1.dp))
    }
}
