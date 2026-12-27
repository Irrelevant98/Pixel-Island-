package com.example.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.local.CharacterEntity
import com.example.data.local.IslandTileEntity
import com.example.data.local.PlacedObjectEntity
import com.example.data.model.DayLightingMode
import com.example.data.model.IslandCharacterState
import com.example.data.model.PixelAsset
import com.example.data.model.SeasonMode
import com.example.data.model.TileType
import com.example.data.model.WeatherMode
import com.example.ui.screens.IslandAtmosphere
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders a framed, shareable PNG postcard snapshot directly from the live island state.
 * 100% offline, zero permissions required.
 */
object PostcardRenderer {

    fun renderPostcard(
        islandName: String,
        caption: String,
        season: SeasonMode,
        weather: WeatherMode,
        lighting: DayLightingMode,
        mapW: Int,
        mapH: Int,
        tiles: List<IslandTileEntity>,
        objects: List<PlacedObjectEntity>,
        characters: List<CharacterEntity>,
        charPositions: Map<String, IslandCharacterState>,
        assetMap: Map<String, PixelAsset>,
        tileElevations: Map<String, Int> = emptyMap(),
        bridgeTiles: Set<String> = emptySet(),
        stairTiles: Set<String> = emptySet()
    ): Bitmap {
        val outW = 960
        val outH = 740
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Cozy cream postcard paper background
        canvas.drawColor(Color.parseColor("#FBF5E8"))

        val framePad = 36f
        val footerH = 128f
        val mapRect = RectF(framePad, framePad, outW - framePad, outH - framePad - footerH)

        // Subtle inner border around photo window
        val borderPaint = Paint().apply {
            color = Color.parseColor("#8A735A")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val waterBgPaint = Paint().apply {
            color = if (season == SeasonMode.WINTER) Color.parseColor("#28557A") else Color.parseColor("#25627D")
        }
        canvas.drawRect(mapRect, waterBgPaint)

        // Fit map cleanly inside mapRect
        val tilePx = minOf(mapRect.width() / mapW.coerceAtLeast(1), mapRect.height() / mapH.coerceAtLeast(1))
        val drawW = tilePx * mapW
        val drawH = tilePx * mapH
        val ox = mapRect.left + (mapRect.width() - drawW) / 2f
        val oy = mapRect.top + (mapRect.height() - drawH) / 2f

        val tileMap = tiles.associateBy { it.x to it.y }
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isAntiAlias = false }
        val pixelPaint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }

        // 1. Seasonal terrain with cliff elevations, wooden bridges, and stair ramps
        val cliffRockDark = Color.parseColor("#7A5E42")
        val cliffRockLight = Color.parseColor("#9B7A57")
        val bridgeWood = Color.parseColor("#B07A49")
        val bridgeRail = Color.parseColor("#6E4928")
        val stairWood = Color.parseColor("#C99763")
        val stairLine = Color.parseColor("#735032")

        for (y in 0 until mapH) {
            for (x in 0 until mapW) {
                val key = "${x}_${y}"
                val type = tileMap[x to y]?.tileType?.let { runCatching { TileType.valueOf(it) }.getOrNull() } ?: TileType.GRASS
                val c = IslandAtmosphere.seasonalTileColor(type, (x + y) % 2 == 0, season)
                tilePaint.color = toAndroidColor(c)
                val px = ox + x * tilePx
                val py = oy + y * tilePx
                canvas.drawRect(px, py, px + tilePx + 0.8f, py + tilePx + 0.8f, tilePaint)

                val elev = (tileElevations[key] ?: 0).coerceIn(0, 2)
                if (elev > 0 && type != TileType.WATER && type != TileType.DEEP_WATER) {
                    val lift = elev * tilePx * 0.14f
                    val southElev = tileElevations["${x}_${y + 1}"] ?: 0
                    if (southElev < elev) {
                        val faceH = ((elev - southElev) * tilePx * 0.22f).coerceAtLeast(tilePx * 0.18f)
                        tilePaint.color = cliffRockDark
                        canvas.drawRect(px, py + tilePx - faceH, px + tilePx + 0.6f, py + tilePx + 0.6f, tilePaint)
                        tilePaint.color = cliffRockLight
                        canvas.drawRect(px, py + tilePx - faceH, px + tilePx + 0.6f, py + tilePx - faceH + tilePx * 0.08f, tilePaint)
                    }
                    // Subtle sunlit top-level highlight
                    tilePaint.color = Color.argb(28 * elev, 255, 252, 230)
                    canvas.drawRect(px, py - lift * 0.25f, px + tilePx, py + tilePx - lift * 0.6f, tilePaint)
                    tilePaint.color = Color.argb(65, 255, 255, 255)
                    canvas.drawRect(px, py, px + tilePx, py + 2.5f, tilePaint)
                }

                if (key in bridgeTiles) {
                    tilePaint.color = bridgeRail
                    canvas.drawRect(px, py + tilePx * 0.10f, px + tilePx, py + tilePx * 0.90f, tilePaint)
                    val plankCount = 4
                    val pw = tilePx / plankCount
                    for (p in 0 until plankCount) {
                        tilePaint.color = if (p % 2 == 0) bridgeWood else Color.parseColor("#9C6839")
                        canvas.drawRect(px + p * pw + 1f, py + tilePx * 0.18f, px + (p + 1) * pw - 1f, py + tilePx * 0.82f, tilePaint)
                    }
                } else if (key in stairTiles) {
                    val steps = 4
                    val sh = tilePx / steps
                    for (s in 0 until steps) {
                        tilePaint.color = if (s % 2 == 0) stairWood else Color.parseColor("#B68452")
                        canvas.drawRect(px + tilePx * 0.12f, py + s * sh, px + tilePx * 0.88f, py + (s + 1) * sh, tilePaint)
                        tilePaint.color = stairLine
                        canvas.drawRect(px + tilePx * 0.12f, py + (s + 1) * sh - 2f, px + tilePx * 0.88f, py + (s + 1) * sh, tilePaint)
                    }
                }
            }
        }

        // 2. Objects in painter's order
        objects.sortedBy { it.tileY + it.spanY }.forEach { obj ->
            val asset = assetMap[obj.assetId] ?: return@forEach
            val comp = PixelBitmapUtils.compositeLayers(asset.width, asset.height, asset.layers)
            val sprite = PixelBitmapUtils.getOrRenderBitmap("pc_${asset.id}_${asset.updatedAt}", asset.width, asset.height, comp)
            val dst = Rect(
                (ox + obj.tileX * tilePx).roundToInt(),
                (oy + obj.tileY * tilePx).roundToInt(),
                (ox + (obj.tileX + obj.spanX) * tilePx).roundToInt(),
                (oy + (obj.tileY + obj.spanY) * tilePx).roundToInt()
            )
            canvas.drawBitmap(sprite, null, dst, pixelPaint)
        }

        // 3. Characters with layered hair/clothing/accessories
        characters.forEach { ch ->
            val state = charPositions[ch.id]
            val cx = ox + (state?.x ?: (mapW / 2f)) * tilePx
            val cy = oy + (state?.y ?: (mapH / 2f)) * tilePx
            val base = assetMap[ch.spriteAssetId] ?: return@forEach
            val basePx = PixelBitmapUtils.compositeLayers(base.width, base.height, base.layers)
            val overlays = listOfNotNull(
                ch.hairAssetId?.let { assetMap[it] },
                ch.outfitAssetId?.let { assetMap[it] },
                ch.accessoryAssetId?.let { assetMap[it] }
            ).map { Triple(it.width, it.height, PixelBitmapUtils.compositeLayers(it.width, it.height, it.layers)) }
            val comp = if (overlays.isEmpty()) basePx else PixelBitmapUtils.compositeOverlays(base.width, base.height, basePx, overlays)
            val raw = PixelBitmapUtils.getOrRenderBitmap("pcc_${ch.id}_${base.updatedAt}_${ch.hairAssetId}_${ch.outfitAssetId}_${ch.accessoryAssetId}", base.width, base.height, comp)
            val bmpChar = if (state?.facingLeft == true) PixelBitmapUtils.getOrRenderFlippedBitmap("pccf_${ch.id}", raw) else raw
            val dst = Rect(
                cx.roundToInt(),
                (cy - tilePx * 0.12f).roundToInt(),
                (cx + tilePx).roundToInt(),
                (cy + tilePx * 0.96f).roundToInt()
            )
            canvas.drawBitmap(bmpChar, null, dst, pixelPaint)
        }

        // 4. Lighting tint
        if (lighting == DayLightingMode.SUNSET) {
            canvas.drawRect(mapRect, Paint().apply { color = Color.argb(52, 255, 143, 92) })
        } else if (lighting == DayLightingMode.EVENING) {
            canvas.drawRect(mapRect, Paint().apply { color = Color.argb(95, 26, 37, 72) })
        }

        // 5. Crisp weather accents
        val wxPaint = Paint().apply { isAntiAlias = true }
        when (weather) {
            WeatherMode.RAIN -> {
                wxPaint.color = Color.argb(145, 205, 232, 255)
                wxPaint.strokeWidth = 3f
                for (i in 0 until 45) {
                    val x = mapRect.left + ((i * 73f) % mapRect.width())
                    val y = mapRect.top + ((i * 97f) % mapRect.height())
                    canvas.drawLine(x, y, x - 8f, y + 22f, wxPaint)
                }
            }
            WeatherMode.PETALS -> {
                wxPaint.color = if (season == SeasonMode.AUTUMN) Color.argb(215, 224, 122, 63) else Color.argb(215, 255, 181, 202)
                for (i in 0 until 32) {
                    val x = mapRect.left + ((i * 89f) % mapRect.width())
                    val y = mapRect.top + ((i * 61f) % mapRect.height())
                    canvas.drawRect(x, y, x + 9f, y + 7f, wxPaint)
                }
            }
            WeatherMode.SNOW -> {
                wxPaint.color = Color.argb(220, 255, 255, 255)
                for (i in 0 until 40) {
                    val x = mapRect.left + ((i * 67f) % mapRect.width())
                    val y = mapRect.top + ((i * 83f) % mapRect.height())
                    canvas.drawRect(x, y, x + 7f, y + 7f, wxPaint)
                }
            }
            WeatherMode.FIREFLIES -> {
                wxPaint.color = Color.argb(220, 255, 240, 138)
                for (i in 0 until 24) {
                    val x = mapRect.left + ((i * 91f) % mapRect.width())
                    val y = mapRect.top + ((i * 79f) % mapRect.height())
                    canvas.drawCircle(x, y, 5f, wxPaint)
                }
            }
            else -> {}
        }

        // Photo border on top
        canvas.drawRect(mapRect, borderPaint)

        // Footer: Postcard typography + stamp badge
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B332A")
            textSize = 36f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E6050")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3E6E52")
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText(islandName.ifBlank { "Pixel Island" }, framePad, outH - framePad - 58f, titlePaint)
        val shownCaption = caption.trim().ifBlank { "Greetings from ${season.label} on our cozy island!" }
        canvas.drawText(shownCaption.take(54), framePad, outH - framePad - 18f, subPaint)

        // Vintage stamp box on bottom right
        val stampRect = RectF(outW - framePad - 210f, outH - framePad - 94f, outW - framePad, outH - framePad - 12f)
        canvas.drawRoundRect(
            stampRect,
            12f,
            12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFE5D1") }
        )
        canvas.drawRoundRect(
            stampRect,
            12f,
            12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B59E82")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )
        canvas.drawText("${season.label.uppercase()} • ${lighting.label.uppercase()}", outW - framePad - 14f, outH - framePad - 58f, badgePaint)
        canvas.drawText(dateStr, outW - framePad - 14f, outH - framePad - 28f, Paint(subPaint).apply { textAlign = Paint.Align.RIGHT; textSize = 18f })

        return bmp
    }

    fun bitmapToPngBytes(bmp: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun toAndroidColor(c: androidx.compose.ui.graphics.Color): Int = Color.argb(
        (c.alpha * 255f).toInt().coerceIn(0, 255),
        (c.red * 255f).toInt().coerceIn(0, 255),
        (c.green * 255f).toInt().coerceIn(0, 255),
        (c.blue * 255f).toInt().coerceIn(0, 255)
    )
}
