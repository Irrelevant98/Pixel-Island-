package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.model.AnimationProject
import com.example.data.model.GameMode
import com.example.data.model.PixelAsset
import com.example.graphics.PixelBitmapUtils
import com.example.ui.theme.LocalAccessibilityPrefs
import com.example.ui.theme.SunlitGold
import kotlinx.coroutines.delay

@Composable
fun PixelSpriteImage(
    asset: PixelAsset?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    showCheckerboard: Boolean = false
) {
    val bmp = remember(asset?.id, asset?.updatedAt, asset?.width, asset?.height, asset?.layers) {
        asset?.let {
            val composited = PixelBitmapUtils.compositeLayers(it.width, it.height, it.layers)
            PixelBitmapUtils.getOrRenderBitmap("${it.id}_${it.updatedAt}", it.width, it.height, composited)
        }
    }
    Box(
        modifier = modifier
            .then(
                if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showCheckerboard) {
            CheckerboardBackground(modifier = Modifier.fillMaxSize())
        }
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.None,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun RawPixelFrameImage(
    cacheKey: String,
    width: Int,
    height: Int,
    pixels: IntArray,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    showCheckerboard: Boolean = false
) {
    val bmp = remember(cacheKey, width, height, pixels.contentHashCode()) {
        PixelBitmapUtils.getOrRenderBitmap(cacheKey, width, height, pixels)
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (showCheckerboard) {
            CheckerboardBackground(modifier = Modifier.fillMaxSize())
        }
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun AnimatedAssetSprite(
    asset: PixelAsset?,
    animation: AnimationProject?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalAccessibilityPrefs.current.reducedMotion
    var frameIndex by remember(animation?.id, animation?.frames?.size) { mutableIntStateOf(0) }
    LaunchedEffect(animation?.id, animation?.frames?.size, reducedMotion) {
        if (animation != null && animation.frames.size > 1 && !reducedMotion) {
            while (true) {
                val dur = animation.frames.getOrNull(frameIndex)?.durationMs?.toLong()?.coerceAtLeast(80L) ?: 260L
                delay(dur)
                frameIndex = (frameIndex + 1) % animation.frames.size
            }
        } else {
            frameIndex = 0
        }
    }
    val frame = animation?.frames?.getOrNull(frameIndex)
    if (animation != null && frame != null) {
        RawPixelFrameImage(
            cacheKey = "anim_${animation.id}_${animation.updatedAt}_$frameIndex",
            width = animation.width,
            height = animation.height,
            pixels = frame.pixels,
            contentDescription = contentDescription,
            modifier = modifier
        )
    } else {
        PixelSpriteImage(asset = asset, contentDescription = contentDescription, modifier = modifier)
    }
}

@Composable
fun LayeredCharacterSprite(
    baseSprite: PixelAsset?,
    hairOverlay: PixelAsset?,
    outfitOverlay: PixelAsset?,
    accessoryOverlay: PixelAsset?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    extraOverlays: List<PixelAsset> = emptyList(),
    animation: AnimationProject? = null,
    flipHorizontal: Boolean = false,
    showCheckerboard: Boolean = false
) {
    val reducedMotion = LocalAccessibilityPrefs.current.reducedMotion
    var frameIndex by remember(animation?.id, animation?.frames?.size) { mutableIntStateOf(0) }
    LaunchedEffect(animation?.id, animation?.frames?.size, reducedMotion) {
        if (animation != null && animation.frames.size > 1 && !reducedMotion) {
            while (true) {
                val dur = animation.frames.getOrNull(frameIndex)?.durationMs?.toLong()?.coerceAtLeast(80L) ?: 260L
                delay(dur)
                frameIndex = (frameIndex + 1) % animation.frames.size
            }
        } else {
            frameIndex = 0
        }
    }

    val extraKey = remember(extraOverlays) {
        extraOverlays.joinToString(",") { "${it.id}_${it.updatedAt}" }
    }
    val bmp = remember(
        baseSprite?.id, baseSprite?.updatedAt,
        hairOverlay?.id, hairOverlay?.updatedAt,
        outfitOverlay?.id, outfitOverlay?.updatedAt,
        accessoryOverlay?.id, accessoryOverlay?.updatedAt,
        extraKey,
        animation?.id, animation?.updatedAt, frameIndex, flipHorizontal
    ) {
        val activeFrame = animation?.frames?.getOrNull(frameIndex)
        val width = activeFrame?.let { animation.width } ?: baseSprite?.width ?: 16
        val height = activeFrame?.let { animation.height } ?: baseSprite?.height ?: 16
        val basePixels = when {
            activeFrame != null -> activeFrame.pixels
            baseSprite != null -> PixelBitmapUtils.compositeLayers(baseSprite.width, baseSprite.height, baseSprite.layers)
            else -> IntArray(width * height)
        }
        val overlays = (listOfNotNull(hairOverlay, outfitOverlay, accessoryOverlay) + extraOverlays).map { ov ->
            Triple(ov.width, ov.height, PixelBitmapUtils.compositeLayers(ov.width, ov.height, ov.layers))
        }
        val finalPixels = if (overlays.isEmpty()) basePixels else PixelBitmapUtils.compositeOverlays(width, height, basePixels, overlays)
        val key = buildString {
            append("lay_")
            append(animation?.id ?: baseSprite?.id ?: "none")
            append("_")
            append(animation?.updatedAt ?: baseSprite?.updatedAt ?: 0L)
            append("_f").append(frameIndex)
            append("_h").append(hairOverlay?.id ?: "").append(hairOverlay?.updatedAt ?: 0L)
            append("_o").append(outfitOverlay?.id ?: "").append(outfitOverlay?.updatedAt ?: 0L)
            append("_a").append(accessoryOverlay?.id ?: "").append(accessoryOverlay?.updatedAt ?: 0L)
            if (extraKey.isNotEmpty()) append("_x").append(extraKey)
        }
        val rendered = PixelBitmapUtils.getOrRenderBitmap(key, width, height, finalPixels)
        if (flipHorizontal) PixelBitmapUtils.getOrRenderFlippedBitmap(key, rendered) else rendered
    }

    Box(
        modifier = modifier.then(
            if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
            else Modifier
        ),
        contentAlignment = Alignment.Center
    ) {
        if (showCheckerboard) {
            CheckerboardBackground(modifier = Modifier.fillMaxSize())
        }
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun CheckerboardBackground(
    modifier: Modifier = Modifier,
    cellSizePx: Float = 16f
) {
    val c1 = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val c2 = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
    Canvas(modifier = modifier) {
        val cols = (size.width / cellSizePx).toInt() + 1
        val rows = (size.height / cellSizePx).toInt() + 1
        for (y in 0 until rows) {
            for (x in 0 until cols) {
                drawRect(
                    color = if ((x + y) % 2 == 0) c1 else c2,
                    topLeft = Offset(x * cellSizePx, y * cellSizePx),
                    size = Size(cellSizePx, cellSizePx)
                )
            }
        }
    }
}

@Composable
fun CozyCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val hc = LocalAccessibilityPrefs.current.highContrast
    val borderColor = if (hc) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (hc) 2.dp else 1.5.dp
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(borderWidth, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (hc) 0.dp else 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun ShellsModeBadge(
    shells: Int,
    gameMode: GameMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = when (gameMode) {
            GameMode.SANDBOX -> MaterialTheme.colorScheme.secondaryContainer
            GameMode.SELF_CARE -> MaterialTheme.colorScheme.primaryContainer
            GameMode.HYBRID -> MaterialTheme.colorScheme.tertiaryContainer
        },
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = when (gameMode) {
                    GameMode.SANDBOX -> Icons.Rounded.AllInclusive
                    GameMode.SELF_CARE -> Icons.Rounded.VolunteerActivism
                    GameMode.HYBRID -> Icons.Rounded.AutoAwesome
                },
                contentDescription = gameMode.label,
                modifier = Modifier.size(16.dp),
                tint = when (gameMode) {
                    GameMode.SANDBOX -> MaterialTheme.colorScheme.onSecondaryContainer
                    GameMode.SELF_CARE -> MaterialTheme.colorScheme.onPrimaryContainer
                    GameMode.HYBRID -> MaterialTheme.colorScheme.onTertiaryContainer
                }
            )
            Text(
                text = if (gameMode == GameMode.SANDBOX) "Sandbox" else "$shells Shells",
                style = MaterialTheme.typography.labelLarge,
                color = when (gameMode) {
                    GameMode.SANDBOX -> MaterialTheme.colorScheme.onSecondaryContainer
                    GameMode.SELF_CARE -> MaterialTheme.colorScheme.onPrimaryContainer
                    GameMode.HYBRID -> MaterialTheme.colorScheme.onTertiaryContainer
                }
            )
        }
    }
}

@Composable
fun MeterBar(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.weight(1f))
            Text("$value/100", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                .padding(1.dp)
                .size(width = 240.dp, height = 10.dp)
        ) {
            val fraction = (value.coerceIn(0, 100) / 100f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                        .fillMaxSize(fraction)
                )
            }
        }
    }
}

@Composable
fun PixelSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Color swatch"
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(color)
                .border(
                    width = if (selected) 3.dp else 1.5.dp,
                    color = if (selected) SunlitGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(6.dp)
                )
        )
    }
}
