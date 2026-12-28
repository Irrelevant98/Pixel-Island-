package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DayLightingMode
import com.example.data.model.FishCatchResult
import com.example.data.model.FishSpecies
import com.example.data.model.FishWaterKind
import com.example.ui.theme.LocalAccessibilityPrefs
import com.example.ui.theme.SunlitGold
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class FishingPhase { READY, WAITING, BITE, CAUGHT }

/**
 * Relaxing, no-fail pixel-art fishing mini-game for rivers, ponds, and ocean shores.
 * Players cast a bobber, watch fish shadows nibble with concentric ripples, and tap
 * Reel (or the water canvas) when a fish bites. Landing inside the golden sweet spot
 * awards a Perfect Catch bonus (+5 Shells & bigger fish), while missing still lands the catch!
 */
@Composable
fun FishingMiniGameDialog(
    isOcean: Boolean,
    lightingPhase: DayLightingMode,
    bestSizes: Map<String, Float>,
    onCastSfx: () -> Unit,
    onBiteSfx: () -> Unit,
    onCatch: (isPerfect: Boolean) -> FishCatchResult,
    onDismiss: () -> Unit
) {
    val a11y = LocalAccessibilityPrefs.current
    val reducedMotion = a11y.reducedMotion
    val highContrast = a11y.highContrast

    var phase by remember { mutableStateOf(FishingPhase.READY) }
    var castCount by remember { mutableIntStateOf(0) }
    var sessionCaught by remember { mutableIntStateOf(0) }
    var lastCatch by remember { mutableStateOf<FishCatchResult?>(null) }
    var showLog by remember { mutableStateOf(false) }

    // Ambient scene animation state
    var animTime by remember { mutableFloatStateOf(0f) }
    var waitProgress by remember { mutableFloatStateOf(0f) }
    var nibbleActive by remember { mutableStateOf(false) }
    var reelMarker by remember { mutableFloatStateOf(0.5f) } // oscillates 0..1 during BITE
    var statusText by remember(isOcean) {
        mutableStateOf(
            if (isOcean) "Calm waves are rolling in. Tap Cast Line to begin!"
            else "A quiet bend in the river. Tap Cast Line to relax and fish!"
        )
    }

    // Sweet spot center for the forgiving golden bonus zone
    val sweetCenter = remember(castCount) { 0.38f + Random.nextFloat() * 0.24f }
    val sweetHalfWidth = 0.16f // Wide, cozy golden zone

    // Smooth ambient loop for ripples, swimming fish shadow, bobber float, and fireflies
    LaunchedEffect(phase, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        while (true) {
            delay(32L)
            animTime += 0.032f
            if (phase == FishingPhase.BITE) {
                reelMarker = 0.5f + 0.46f * sin(animTime * 2.5f)
            }
        }
    }

    // Gentle cast -> nibble -> bite sequence
    LaunchedEffect(castCount, phase) {
        if (phase != FishingPhase.WAITING) return@LaunchedEffect
        waitProgress = 0f
        nibbleActive = false
        statusText = "Bobber resting gently on the water..."

        val waitMs = (1600L..2900L).random()
        val nibbleAt = (waitMs * 0.58f).toLong()
        val stepMs = 60L
        var elapsed = 0L
        var nibbled = false
        while (elapsed < waitMs && phase == FishingPhase.WAITING) {
            delay(stepMs)
            elapsed += stepMs
            waitProgress = (elapsed.toFloat() / waitMs.toFloat()).coerceIn(0f, 1f)
            if (!nibbled && elapsed >= nibbleAt) {
                nibbled = true
                nibbleActive = true
                statusText = "Plip... a fish is curious!"
                onCastSfx()
            }
        }
        if (phase == FishingPhase.WAITING) {
            nibbleActive = false
            phase = FishingPhase.BITE
            statusText = "A bite! Tap Reel (or the water)!"
            onBiteSfx()
        }
    }

    fun startCast() {
        lastCatch = null
        showLog = false
        castCount++
        phase = FishingPhase.WAITING
        onCastSfx()
    }

    fun reelIn() {
        if (phase != FishingPhase.BITE) return
        val isPerfect = if (reducedMotion) true else abs(reelMarker - sweetCenter) <= sweetHalfWidth
        val result = onCatch(isPerfect)
        lastCatch = result
        sessionCaught++
        phase = FishingPhase.CAUGHT
        statusText = if (isPerfect) "Perfect catch! Calm, steady hands!" else "Nice gentle catch!"
    }

    val waterKind = if (isOcean) FishWaterKind.OCEAN else FishWaterKind.RIVER_POND
    val kindSpecies = remember(waterKind) { FishSpecies.entries.filter { it.waterKind == waterKind } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isOcean) "Ocean Shore Fishing" else "River & Pond Fishing")
                if (sessionCaught > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            "$sessionCaught caught",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when (lightingPhase) {
                            DayLightingMode.EVENING -> "Evening Glow • More rare fish"
                            DayLightingMode.SUNSET -> "Sunset Ripples"
                            else -> if (isOcean) "Sunny Coastline" else "Shady Riverbend"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilterChip(
                        selected = showLog,
                        onClick = { showLog = !showLog },
                        label = { Text(if (showLog) "Back to Pond" else "Fish Log") },
                        modifier = Modifier.testTag("fishing_log_toggle")
                    )
                }

                if (showLog) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(kindSpecies, key = { it.id }) { sp ->
                            val best = bestSizes[sp.id]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${sp.emoji} ${sp.label}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${sp.rarity} • +${sp.shellValue} Shells",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        if (best != null) "Best ${best}cm" else "Not caught",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (best != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Animated Cozy Pixel-Art River/Pond/Ocean Scene
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                when (phase) {
                                    FishingPhase.READY, FishingPhase.CAUGHT -> startCast()
                                    FishingPhase.BITE -> reelIn()
                                    FishingPhase.WAITING -> Unit
                                }
                            }
                            .testTag("fishing_water_canvas")
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val horizonY = h * 0.34f
                            val isEvening = lightingPhase == DayLightingMode.EVENING
                            val isSunset = lightingPhase == DayLightingMode.SUNSET

                            // Sky gradient
                            val skyColors = when {
                                isEvening -> listOf(Color(0xFF1A2548), Color(0xFF334776))
                                isSunset -> listOf(Color(0xFFFF8C69), Color(0xFFFFC890))
                                else -> listOf(Color(0xFF9EDFF2), Color(0xFFD6F2FA))
                            }
                            drawRect(Brush.verticalGradient(skyColors, startY = 0f, endY = horizonY))

                            // Soft sun or crescent moon
                            if (isEvening) {
                                drawCircle(Color(0xFFFFF3C4), radius = 14f, center = Offset(w * 0.80f, horizonY * 0.48f))
                                drawCircle(Color(0xFF213158), radius = 11f, center = Offset(w * 0.83f, horizonY * 0.44f))
                            } else {
                                drawCircle(
                                    if (isSunset) Color(0xFFFFE082) else Color(0xFFFFF59D),
                                    radius = if (isSunset) 18f else 15f,
                                    center = Offset(w * 0.78f, horizonY * (if (isSunset) 0.72f else 0.45f))
                                )
                            }

                            // Water body
                            val waterColors = when {
                                isOcean && isEvening -> listOf(Color(0xFF1B456B), Color(0xFF102A45))
                                isOcean -> listOf(Color(0xFF2A97C2), Color(0xFF1A6E96))
                                isEvening -> listOf(Color(0xFF215269), Color(0xFF153749))
                                isSunset -> listOf(Color(0xFF3A8296), Color(0xFF25596D))
                                else -> listOf(Color(0xFF45B3C4), Color(0xFF2D88A3))
                            }
                            drawRect(
                                Brush.verticalGradient(waterColors, startY = horizonY, endY = h),
                                topLeft = Offset(0f, horizonY),
                                size = Size(w, h - horizonY)
                            )

                            // Gentle horizontal pixel shimmer bars
                            val shimmerColor = Color.White.copy(alpha = if (highContrast) 0.35f else 0.22f)
                            for (i in 0..5) {
                                val sy = horizonY + 18f + i * ((h - horizonY - 28f) / 6f)
                                val sx = ((w * 0.14f + i * 58f + sin(animTime * 1.1f + i) * 14f) % (w - 40f)).coerceAtLeast(8f)
                                drawRoundRect(
                                    color = shimmerColor,
                                    topLeft = Offset(sx, sy),
                                    size = Size(28f + (i % 2) * 16f, 4f),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }

                            // Bank / Shoreline (grassy riverbank for river/pond, sandy dune for ocean)
                            val bankColor = if (isOcean) Color(0xFFE6C892) else Color(0xFF5FA360)
                            val bankTrim = if (isOcean) Color(0xFFD0AE73) else Color(0xFF437D46)
                            val bankPath = Path().apply {
                                moveTo(0f, h)
                                lineTo(0f, horizonY - 8f)
                                lineTo(w * 0.18f, horizonY + 4f)
                                lineTo(w * 0.26f, horizonY + h * 0.28f)
                                lineTo(w * 0.14f, h)
                                close()
                            }
                            drawPath(bankPath, bankColor)
                            drawLine(bankTrim, Offset(w * 0.18f, horizonY + 4f), Offset(w * 0.26f, horizonY + h * 0.28f), strokeWidth = 4f)

                            // Lily pads & tiny lotus blossom on river/pond
                            if (!isOcean) {
                                val pad1 = Offset(w * 0.34f, horizonY + 34f + sin(animTime) * 2f)
                                drawCircle(Color(0xFF3E8E4E), radius = 13f, center = pad1)
                                drawArc(
                                    color = waterColors.first(),
                                    startAngle = -20f,
                                    sweepAngle = 40f,
                                    useCenter = true,
                                    topLeft = Offset(pad1.x - 14f, pad1.y - 14f),
                                    size = Size(28f, 28f)
                                )
                                val pad2 = Offset(w * 0.82f, h * 0.74f + cos(animTime * 0.9f) * 2f)
                                drawCircle(Color(0xFF4AA05A), radius = 15f, center = pad2)
                                drawCircle(Color(0xFFF7A8C4), radius = 6f, center = Offset(pad2.x + 2f, pad2.y - 2f))
                                drawCircle(Color(0xFFFFE082), radius = 2.5f, center = Offset(pad2.x + 2f, pad2.y - 2f))
                            }

                            val bobberX = w * 0.56f
                            val bobDip = when {
                                phase == FishingPhase.BITE -> 9f + abs(sin(animTime * 11f)) * 5f
                                nibbleActive -> 4f + abs(sin(animTime * 6f)) * 2f
                                else -> sin(animTime * 2.2f) * 2.5f
                            }
                            val bobberY = h * 0.62f + bobDip

                            // Shadow fish gliding beneath the surface
                            if (phase == FishingPhase.WAITING || phase == FishingPhase.BITE) {
                                val approach = if (phase == FishingPhase.BITE) 1f else waitProgress
                                val fishX = bobberX + (1f - approach) * w * 0.24f + sin(animTime * 2f) * 4f
                                val fishY = bobberY + 12f + cos(animTime * 2.4f) * 3f
                                drawOval(
                                    color = Color(0xFF0A2433).copy(alpha = 0.52f),
                                    topLeft = Offset(fishX - 18f, fishY - 7f),
                                    size = Size(36f, 14f)
                                )
                                // Tiny fish tail
                                val tail = Path().apply {
                                    moveTo(fishX + 14f, fishY)
                                    lineTo(fishX + 26f, fishY - 7f)
                                    lineTo(fishX + 26f, fishY + 7f)
                                    close()
                                }
                                drawPath(tail, Color(0xFF0A2433).copy(alpha = 0.52f))
                            }

                            // Concentric water ripple rings around the bobber
                            if (phase != FishingPhase.READY) {
                                val rippleSpeed = if (phase == FishingPhase.BITE) 2.4f else 0.9f
                                val maxR = if (phase == FishingPhase.BITE) 54f else 34f
                                for (rIdx in 0..1) {
                                    val t = ((animTime * rippleSpeed + rIdx * 0.5f) % 1f)
                                    val radius = 8f + t * maxR
                                    drawCircle(
                                        color = Color.White.copy(alpha = (1f - t) * (if (phase == FishingPhase.BITE) 0.72f else 0.42f)),
                                        radius = radius,
                                        center = Offset(bobberX, bobberY + 2f),
                                        style = Stroke(width = if (phase == FishingPhase.BITE) 3f else 2f)
                                    )
                                }
                            }

                            // Wooden fishing rod & gentle curved line
                            val rodBase = Offset(w * 0.08f, h * 0.72f)
                            val rodTip = Offset(w * 0.36f, h * 0.24f)
                            drawLine(Color(0xFF7B4F2A), rodBase, rodTip, strokeWidth = 6f, cap = StrokeCap.Round)
                            if (phase != FishingPhase.READY && phase != FishingPhase.CAUGHT) {
                                val linePath = Path().apply {
                                    moveTo(rodTip.x, rodTip.y)
                                    quadraticTo(
                                        (rodTip.x + bobberX) * 0.5f - 8f,
                                        (rodTip.y + bobberY) * 0.55f + (if (phase == FishingPhase.BITE) -10f else 18f),
                                        bobberX,
                                        bobberY - 6f
                                    )
                                }
                                drawPath(linePath, Color.White.copy(alpha = 0.85f), style = Stroke(width = 2f))

                                // Red & white bobber
                                drawCircle(Color(0xFFE5534B), radius = 7f, center = Offset(bobberX, bobberY))
                                drawArc(
                                    color = Color.White,
                                    startAngle = 0f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(bobberX - 7f, bobberY - 7f),
                                    size = Size(14f, 14f)
                                )
                            }

                            // Evening fireflies drifting softly over the river/pond
                            if (isEvening && !reducedMotion) {
                                for (f in 0..4) {
                                    val fx = w * (0.28f + f * 0.16f) + sin(animTime * (0.9f + f * 0.2f)) * 12f
                                    val fy = h * (0.26f + (f % 3) * 0.18f) + cos(animTime * (1.1f + f * 0.15f)) * 9f
                                    drawCircle(
                                        color = Color(0xFFFFE57F).copy(alpha = 0.45f + 0.35f * sin(animTime * 2f + f)),
                                        radius = 4f,
                                        center = Offset(fx, fy)
                                    )
                                }
                            }
                        }

                        // Crisp status pill in the top-left of the pond canvas
                        if (phase == FishingPhase.BITE) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SunlitGold,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                            ) {
                                Text(
                                    "❗ BITE! REEL NOW!",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2B2000),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (phase == FishingPhase.BITE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Relaxing forgiving timing bar during BITE (never fails; golden zone gives bonus!)
                    AnimatedVisibility(visible = phase == FishingPhase.BITE) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(11.dp))
                            ) {
                                drawRoundRect(Color(0xFF294356), cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()))
                                val zoneLeft = ((sweetCenter - sweetHalfWidth).coerceIn(0f, 1f)) * size.width
                                val zoneW = (sweetHalfWidth * 2f * size.width).coerceAtMost(size.width - zoneLeft)
                                drawRoundRect(
                                    color = SunlitGold,
                                    topLeft = Offset(zoneLeft, 2f),
                                    size = Size(zoneW, size.height - 4f),
                                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                                )
                                val markerX = reelMarker.coerceIn(0.03f, 0.97f) * size.width
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(markerX - 5f, 0f),
                                    size = Size(10f, size.height),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                            Text(
                                "Golden zone = Perfect Catch (+5 Shells & bigger fish!)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { reelIn() },
                                modifier = Modifier.fillMaxWidth().testTag("fishing_reel_btn")
                            ) {
                                Text("Reel In! 🎣")
                            }
                        }
                    }

                    // Caught celebration card
                    val caught = lastCatch
                    AnimatedVisibility(visible = phase == FishingPhase.CAUGHT && caught != null) {
                        if (caught != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(caught.species.emoji, fontSize = 36.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            caught.species.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "${caught.species.rarity} • ${caught.sizeCm} cm" + if (caught.isNewRecord) " • New Record!" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            "+${caught.totalShells} Shells" +
                                                (if (caught.isPerfect) " (includes +${caught.bonusShells} Perfect!)" else "") +
                                                " • Saved to Pantry",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (phase == FishingPhase.READY) {
                        Button(
                            onClick = { startCast() },
                            modifier = Modifier.fillMaxWidth().testTag("fishing_cast_btn")
                        ) {
                            Text("Cast Line 🎣")
                        }
                    } else if (phase == FishingPhase.WAITING) {
                        OutlinedButton(
                            onClick = { phase = FishingPhase.READY; statusText = "Line reeled back in. Cast whenever you're ready!" },
                            modifier = Modifier.fillMaxWidth().testTag("fishing_cancel_cast_btn")
                        ) {
                            Text("Pull Back")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!showLog && phase == FishingPhase.CAUGHT) {
                Button(
                    onClick = { startCast() },
                    modifier = Modifier.testTag("fishing_cast_again_btn")
                ) {
                    Text("Cast Again")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
