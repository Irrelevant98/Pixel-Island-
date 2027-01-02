package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DayLightingMode
import com.example.data.model.FishCatchResult
import com.example.data.model.FishSpecies
import com.example.data.model.FishWaterKind
import com.example.ui.theme.LocalAccessibilityPrefs
import com.example.ui.theme.SunlitGold
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private enum class FishingPhase { READY, WAITING, BITE, CAUGHT }

/**
 * Full-screen, relaxing, no-fail pixel-art fishing mini-game for rivers, ponds, and ocean shores.
 * Players cast a bobber, watch fish shadows nibble with concentric ripples, and tap
 * Reel (or anywhere on the water) when a fish bites. Landing inside the golden sweet spot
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
    val lightingLabel = when (lightingPhase) {
        DayLightingMode.EVENING -> "Evening Glow • More rare fish"
        DayLightingMode.SUNSET -> "Sunset Ripples"
        else -> if (isOcean) "Sunny Coastline" else "Shady Riverbend"
    }

    Dialog(
        onDismissRequest = {
            if (showLog) showLog = false else onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(enabled = showLog) { showLog = false }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !showLog
                ) {
                    when (phase) {
                        FishingPhase.READY, FishingPhase.CAUGHT -> startCast()
                        FishingPhase.BITE -> reelIn()
                        FishingPhase.WAITING -> Unit
                    }
                }
                .testTag("fishing_water_canvas")
        ) {
            // Full-bleed animated pixel-art River / Pond / Ocean canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val u = min(w, h)
                val horizonY = h * 0.34f
                val isEvening = lightingPhase == DayLightingMode.EVENING
                val isSunset = lightingPhase == DayLightingMode.SUNSET

                // Sky gradient
                val skyColors = when {
                    isEvening -> listOf(Color(0xFF1A2548), Color(0xFF334776))
                    isSunset -> listOf(Color(0xFFFF8C69), Color(0xFFFFC890))
                    else -> listOf(Color(0xFF8CD9F0), Color(0xFFD6F2FA))
                }
                drawRect(Brush.verticalGradient(skyColors, startY = 0f, endY = horizonY))

                // Soft drifting pixel clouds during daytime / sunset
                if (!isEvening) {
                    val cloudColor = if (isSunset) Color(0xFFFFE5CC).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.72f)
                    for (c in 0..2) {
                        val cx = ((w * (0.18f + c * 0.34f) + animTime * (6f + c * 2f)) % (w + u * 0.3f)) - u * 0.15f
                        val cy = horizonY * (0.34f + (c % 2) * 0.24f)
                        val cw = u * (0.16f + (c % 2) * 0.06f)
                        val ch = u * 0.055f
                        drawRoundRect(
                            color = cloudColor,
                            topLeft = Offset(cx, cy),
                            size = Size(cw, ch),
                            cornerRadius = CornerRadius(ch * 0.45f, ch * 0.45f)
                        )
                        drawRoundRect(
                            color = cloudColor,
                            topLeft = Offset(cx + cw * 0.2f, cy - ch * 0.48f),
                            size = Size(cw * 0.56f, ch * 0.85f),
                            cornerRadius = CornerRadius(ch * 0.4f, ch * 0.4f)
                        )
                    }
                }

                // Distant gentle hills (river/pond) or horizon haze (ocean)
                if (!isOcean) {
                    val hillColor = when {
                        isEvening -> Color(0xFF213A44)
                        isSunset -> Color(0xFF6B6A5A)
                        else -> Color(0xFF68B072)
                    }
                    val hillPath = Path().apply {
                        moveTo(0f, horizonY)
                        lineTo(0f, horizonY - h * 0.05f)
                        lineTo(w * 0.22f, horizonY - h * 0.08f)
                        lineTo(w * 0.48f, horizonY - h * 0.025f)
                        lineTo(w * 0.74f, horizonY - h * 0.09f)
                        lineTo(w, horizonY - h * 0.04f)
                        lineTo(w, horizonY)
                        close()
                    }
                    drawPath(hillPath, hillColor)
                }

                // Soft sun or crescent moon
                if (isEvening) {
                    val moonR = (u * 0.045f).coerceIn(14f, 42f)
                    val moonC = Offset(w * 0.80f, horizonY * 0.50f)
                    drawCircle(Color(0xFFFFF3C4), radius = moonR, center = moonC)
                    drawCircle(Color(0xFF223359), radius = moonR * 0.8f, center = Offset(moonC.x + moonR * 0.35f, moonC.y - moonR * 0.2f))
                } else {
                    val sunR = (u * (if (isSunset) 0.062f else 0.05f)).coerceIn(16f, 52f)
                    drawCircle(
                        if (isSunset) Color(0xFFFFE082) else Color(0xFFFFF59D),
                        radius = sunR,
                        center = Offset(w * 0.78f, horizonY * (if (isSunset) 0.78f else 0.48f))
                    )
                }

                // Water body
                val waterColors = when {
                    isOcean && isEvening -> listOf(Color(0xFF1B456B), Color(0xFF0E253D))
                    isOcean && isSunset -> listOf(Color(0xFF2D7694), Color(0xFF1A4B66))
                    isOcean -> listOf(Color(0xFF2A97C2), Color(0xFF17658A))
                    isEvening -> listOf(Color(0xFF215269), Color(0xFF122F40))
                    isSunset -> listOf(Color(0xFF3A8296), Color(0xFF225064))
                    else -> listOf(Color(0xFF45B3C4), Color(0xFF267D96))
                }
                drawRect(
                    Brush.verticalGradient(waterColors, startY = horizonY, endY = h),
                    topLeft = Offset(0f, horizonY),
                    size = Size(w, h - horizonY)
                )

                // Sun / moon reflection shimmer on water
                val reflectColor = if (isEvening) Color(0xFFFFF3C4) else Color(0xFFFFE59D)
                for (i in 0..4) {
                    val ry = horizonY + (h - horizonY) * (0.04f + i * 0.055f)
                    val rw = u * (0.14f - i * 0.015f)
                    val rx = w * 0.78f - rw / 2f + sin(animTime * 1.4f + i) * 10f
                    drawRoundRect(
                        color = reflectColor.copy(alpha = 0.28f - i * 0.04f),
                        topLeft = Offset(rx, ry),
                        size = Size(rw, (u * 0.008f).coerceAtLeast(3f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                // Gentle horizontal pixel shimmer bars
                val shimmerColor = Color.White.copy(alpha = if (highContrast) 0.36f else 0.22f)
                for (i in 0..9) {
                    val sy = horizonY + (h - horizonY) * (0.07f + i * 0.088f)
                    val span = (w - 60f).coerceAtLeast(40f)
                    val sx = ((w * 0.12f + i * 97f + sin(animTime * 1.05f + i) * 18f) % span).coerceAtLeast(12f)
                    drawRoundRect(
                        color = shimmerColor,
                        topLeft = Offset(sx, sy),
                        size = Size((u * (0.08f + (i % 3) * 0.03f)), (u * 0.008f).coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }

                // Foreground Bank / Shoreline
                val bankColor = if (isOcean) Color(0xFFE6C892) else Color(0xFF5FA360)
                val bankTrim = if (isOcean) Color(0xFFD0AE73) else Color(0xFF437D46)
                val bankPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, horizonY - h * 0.015f)
                    lineTo(w * 0.16f, horizonY + h * 0.03f)
                    lineTo(w * 0.24f, h * 0.56f)
                    lineTo(w * 0.12f, h)
                    close()
                }
                drawPath(bankPath, bankColor)
                drawLine(
                    bankTrim,
                    Offset(w * 0.16f, horizonY + h * 0.03f),
                    Offset(w * 0.24f, h * 0.56f),
                    strokeWidth = (u * 0.01f).coerceAtLeast(4f)
                )

                // Lily pads & lotus blossom on river/pond
                if (!isOcean) {
                    val padR1 = (u * 0.042f).coerceIn(13f, 38f)
                    val pad1 = Offset(w * 0.34f, horizonY + (h - horizonY) * 0.16f + sin(animTime) * 3f)
                    drawCircle(Color(0xFF3E8E4E), radius = padR1, center = pad1)
                    drawArc(
                        color = waterColors.first(),
                        startAngle = -20f,
                        sweepAngle = 40f,
                        useCenter = true,
                        topLeft = Offset(pad1.x - padR1 * 1.05f, pad1.y - padR1 * 1.05f),
                        size = Size(padR1 * 2.1f, padR1 * 2.1f)
                    )

                    val padR2 = (u * 0.052f).coerceIn(15f, 44f)
                    val pad2 = Offset(w * 0.80f, h * 0.62f + cos(animTime * 0.9f) * 3f)
                    drawCircle(Color(0xFF4AA05A), radius = padR2, center = pad2)
                    drawCircle(Color(0xFFF7A8C4), radius = padR2 * 0.42f, center = Offset(pad2.x + padR2 * 0.12f, pad2.y - padR2 * 0.12f))
                    drawCircle(Color(0xFFFFE082), radius = padR2 * 0.18f, center = Offset(pad2.x + padR2 * 0.12f, pad2.y - padR2 * 0.12f))
                } else {
                    // Gentle foam edge along ocean sand
                    val foamOffset = sin(animTime * 1.3f) * 6f
                    drawLine(
                        Color.White.copy(alpha = 0.65f),
                        Offset(w * 0.17f + foamOffset, horizonY + h * 0.04f),
                        Offset(w * 0.25f + foamOffset, h * 0.56f),
                        strokeWidth = (u * 0.012f).coerceAtLeast(5f),
                        cap = StrokeCap.Round
                    )
                }

                val bobberX = w * 0.56f
                val bobDip = when {
                    phase == FishingPhase.BITE -> 14f + abs(sin(animTime * 11f)) * 9f
                    nibbleActive -> 6f + abs(sin(animTime * 6f)) * 3f
                    else -> sin(animTime * 2.2f) * 4f
                }
                val bobberY = h * 0.53f + bobDip

                // Shadow fish gliding beneath the surface
                if (phase == FishingPhase.WAITING || phase == FishingPhase.BITE) {
                    val approach = if (phase == FishingPhase.BITE) 1f else waitProgress
                    val fishLen = (u * 0.11f).coerceIn(36f, 88f)
                    val fishH = fishLen * 0.42f
                    val fishX = bobberX + (1f - approach) * w * 0.24f + sin(animTime * 2f) * 6f
                    val fishY = bobberY + fishH * 1.15f + cos(animTime * 2.4f) * 4f
                    drawOval(
                        color = Color(0xFF0A2433).copy(alpha = 0.52f),
                        topLeft = Offset(fishX - fishLen * 0.5f, fishY - fishH * 0.5f),
                        size = Size(fishLen, fishH)
                    )
                    val tail = Path().apply {
                        moveTo(fishX + fishLen * 0.4f, fishY)
                        lineTo(fishX + fishLen * 0.72f, fishY - fishH * 0.55f)
                        lineTo(fishX + fishLen * 0.72f, fishY + fishH * 0.55f)
                        close()
                    }
                    drawPath(tail, Color(0xFF0A2433).copy(alpha = 0.52f))
                }

                // Concentric water ripple rings around the bobber
                if (phase != FishingPhase.READY) {
                    val rippleSpeed = if (phase == FishingPhase.BITE) 2.4f else 0.9f
                    val maxR = u * (if (phase == FishingPhase.BITE) 0.18f else 0.11f)
                    for (rIdx in 0..2) {
                        val t = ((animTime * rippleSpeed + rIdx * 0.33f) % 1f)
                        val radius = u * 0.025f + t * maxR
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - t) * (if (phase == FishingPhase.BITE) 0.74f else 0.42f)),
                            radius = radius,
                            center = Offset(bobberX, bobberY + 2f),
                            style = Stroke(width = if (phase == FishingPhase.BITE) 4f else 2.5f)
                        )
                    }
                }

                // Wooden fishing rod & gentle curved line
                val rodBase = Offset(w * 0.05f, h * 0.68f)
                val rodTip = Offset(w * 0.34f, h * 0.25f)
                drawLine(
                    Color(0xFF7B4F2A),
                    rodBase,
                    rodTip,
                    strokeWidth = (u * 0.016f).coerceIn(6f, 14f),
                    cap = StrokeCap.Round
                )
                if (phase != FishingPhase.READY && phase != FishingPhase.CAUGHT) {
                    val linePath = Path().apply {
                        moveTo(rodTip.x, rodTip.y)
                        quadraticTo(
                            (rodTip.x + bobberX) * 0.5f - u * 0.03f,
                            (rodTip.y + bobberY) * 0.55f + (if (phase == FishingPhase.BITE) -u * 0.02f else u * 0.045f),
                            bobberX,
                            bobberY - 8f
                        )
                    }
                    drawPath(linePath, Color.White.copy(alpha = 0.88f), style = Stroke(width = 3f))

                    val bobR = (u * 0.026f).coerceIn(9f, 22f)
                    drawCircle(Color(0xFFE5534B), radius = bobR, center = Offset(bobberX, bobberY))
                    drawArc(
                        color = Color.White,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(bobberX - bobR, bobberY - bobR),
                        size = Size(bobR * 2f, bobR * 2f)
                    )
                    drawCircle(
                        color = Color(0xFF2B2118),
                        radius = bobR,
                        center = Offset(bobberX, bobberY),
                        style = Stroke(width = 2f)
                    )
                }

                // Evening fireflies drifting softly over the river/pond
                if (isEvening && !reducedMotion) {
                    for (f in 0..7) {
                        val fx = w * (0.20f + f * 0.10f) + sin(animTime * (0.9f + f * 0.2f)) * 16f
                        val fy = h * (0.24f + (f % 4) * 0.14f) + cos(animTime * (1.1f + f * 0.15f)) * 12f
                        drawCircle(
                            color = Color(0xFFFFE57F).copy(alpha = 0.42f + 0.35f * sin(animTime * 2f + f)),
                            radius = (u * 0.012f).coerceIn(4f, 10f),
                            center = Offset(fx, fy)
                        )
                    }
                }
            }

            // Floating Top Bar (respects status bar cutouts/insets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = { if (showLog) showLog = false else onDismiss() },
                        modifier = Modifier.testTag("fishing_close_btn")
                    ) {
                        Icon(
                            imageVector = if (showLog) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
                            contentDescription = if (showLog) "Back to Water" else "Close Fishing"
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        Text(
                            if (isOcean) "Ocean Shore Fishing" else "River & Pond Fishing",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            lightingLabel + if (sessionCaught > 0) " • $sessionCaught caught" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilterChip(
                    selected = showLog,
                    onClick = { showLog = !showLog },
                    label = { Text(if (showLog) "Water" else "Fish Log", maxLines = 1) },
                    modifier = Modifier.testTag("fishing_log_toggle")
                )
            }

            // Center Bite Banner over the water
            AnimatedVisibility(
                visible = !showLog && phase == FishingPhase.BITE,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 140.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SunlitGold,
                    border = BorderStroke(2.dp, Color(0xFF5A4000)),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        "❗ BITE! TAP TO REEL!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2B2000),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }

            // Fish Log Overlay
            if (showLog) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(top = 74.dp, start = 16.dp, end = 16.dp, bottom = 20.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (isOcean) "Ocean Fish Log" else "River & Pond Fish Log",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                TextButton(onClick = { showLog = false }) { Text("Back to Water") }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 460.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(kindSpecies, key = { it.id }) { sp ->
                                    val best = bestSizes[sp.id]
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                        }
                    }
                }
            }

            // Floating Bottom HUD Panel (respects navigation bar insets)
            if (!showLog) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                statusText,
                                style = MaterialTheme.typography.bodyMedium,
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
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                    ) {
                                        drawRoundRect(Color(0xFF294356), cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()))
                                        val zoneLeft = ((sweetCenter - sweetHalfWidth).coerceIn(0f, 1f)) * size.width
                                        val zoneW = (sweetHalfWidth * 2f * size.width).coerceAtMost(size.width - zoneLeft)
                                        drawRoundRect(
                                            color = SunlitGold,
                                            topLeft = Offset(zoneLeft, 2f),
                                            size = Size(zoneW, size.height - 4f),
                                            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                                        )
                                        val markerX = reelMarker.coerceIn(0.03f, 0.97f) * size.width
                                        drawRoundRect(
                                            color = Color.White,
                                            topLeft = Offset(markerX - 6f, 0f),
                                            size = Size(12f, size.height),
                                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                        )
                                    }
                                    Text(
                                        "Golden zone = Perfect Catch (+5 Shells & bigger fish!)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { reelIn() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("fishing_reel_btn")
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
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(caught.species.emoji, fontSize = 38.sp)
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

                            when (phase) {
                                FishingPhase.READY -> {
                                    Button(
                                        onClick = { startCast() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("fishing_cast_btn")
                                    ) {
                                        Text("Cast Line 🎣")
                                    }
                                }
                                FishingPhase.WAITING -> {
                                    OutlinedButton(
                                        onClick = {
                                            phase = FishingPhase.READY
                                            statusText = "Line reeled back in. Cast whenever you're ready!"
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("fishing_cancel_cast_btn")
                                    ) {
                                        Text("Pull Back")
                                    }
                                }
                                FishingPhase.CAUGHT -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onDismiss,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text("Done")
                                        }
                                        Button(
                                            onClick = { startCast() },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("fishing_cast_again_btn")
                                        ) {
                                            Text("Cast Again")
                                        }
                                    }
                                }
                                FishingPhase.BITE -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
