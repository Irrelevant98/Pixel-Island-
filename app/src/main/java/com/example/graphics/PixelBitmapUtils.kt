package com.example.graphics

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.util.Base64
import android.util.LruCache
import com.example.data.model.AnimationFrame
import com.example.data.model.PixelLayer
import com.example.data.model.PixelPoint
import com.example.data.model.PixelRect
import com.example.security.SecurityGuards
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.ArrayDeque
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.abs

object PixelBitmapUtils {

    private val bitmapCache = LruCache<String, Bitmap>(160)

    fun invalidateCache(prefix: String? = null) {
        if (prefix == null) {
            bitmapCache.evictAll()
        } else {
            val keys = bitmapCache.snapshot().keys.filter { it.startsWith(prefix) }
            keys.forEach { bitmapCache.remove(it) }
        }
    }

    fun getOrRenderBitmap(
        cacheKey: String,
        width: Int,
        height: Int,
        pixels: IntArray
    ): Bitmap = getOrRenderLazyBitmap(cacheKey, width, height) { pixels }

    fun getOrRenderLazyBitmap(
        cacheKey: String,
        width: Int,
        height: Int,
        pixelsProvider: () -> IntArray
    ): Bitmap {
        bitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled && cached.width == width && cached.height == height) {
                return cached
            }
        }
        val pixels = pixelsProvider()
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        if (pixels.size == width * height) {
            bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        }
        bitmapCache.put(cacheKey, bmp)
        return bmp
    }

    private fun argbAlpha(c: Int): Int = (c ushr 24) and 0xFF
    private fun argbRed(c: Int): Int = (c ushr 16) and 0xFF
    private fun argbGreen(c: Int): Int = (c ushr 8) and 0xFF
    private fun argbBlue(c: Int): Int = c and 0xFF
    private fun makeArgb(a: Int, r: Int, g: Int, b: Int): Int =
        ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    fun compositeLayers(width: Int, height: Int, layers: List<PixelLayer>): IntArray {
        val total = (width * height).coerceAtLeast(1)
        val out = IntArray(total)
        for (layer in layers) {
            if (!layer.visible || layer.pixels.size != total || layer.opacity <= 0.001f) continue
            val opacityFactor = layer.opacity.coerceIn(0f, 1f)
            for (i in 0 until total) {
                val raw = layer.pixels[i]
                val rawA = argbAlpha(raw)
                if (rawA == 0) continue
                val sa = (rawA * opacityFactor).toInt().coerceIn(0, 255)
                if (sa == 0) continue
                val src = if (sa == rawA) raw else makeArgb(sa, argbRed(raw), argbGreen(raw), argbBlue(raw))
                if (sa == 255 || argbAlpha(out[i]) == 0) {
                    out[i] = src
                } else {
                    out[i] = blendOver(src, out[i])
                }
            }
        }
        return out
    }

    private fun blendOver(src: Int, dst: Int): Int {
        val sa = argbAlpha(src) / 255f
        val da = argbAlpha(dst) / 255f
        val outA = sa + da * (1f - sa)
        if (outA <= 0.001f) return 0
        val r = ((argbRed(src) * sa + argbRed(dst) * da * (1f - sa)) / outA).toInt().coerceIn(0, 255)
        val g = ((argbGreen(src) * sa + argbGreen(dst) * da * (1f - sa)) / outA).toInt().coerceIn(0, 255)
        val b = ((argbBlue(src) * sa + argbBlue(dst) * da * (1f - sa)) / outA).toInt().coerceIn(0, 255)
        return makeArgb((outA * 255f).toInt().coerceIn(0, 255), r, g, b)
    }

    /** Lossless compressed ARGB pixel buffer -> Base64 string for compact Room/JSON persistence. */
    fun encodePixels(pixels: IntArray): String {
        val bytes = ByteArray(pixels.size * 4)
        for (i in pixels.indices) {
            val c = pixels[i]
            val o = i * 4
            bytes[o] = (c ushr 24).toByte()
            bytes[o + 1] = (c ushr 16).toByte()
            bytes[o + 2] = (c ushr 8).toByte()
            bytes[o + 3] = c.toByte()
        }
        val deflater = Deflater(Deflater.BEST_SPEED)
        return try {
            deflater.setInput(bytes)
            deflater.finish()
            val out = ByteArrayOutputStream(bytes.size / 2 + 16)
            val buf = ByteArray(1024)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                out.write(buf, 0, count)
            }
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } finally {
            deflater.end()
        }
    }

    /**
     * Strictly decodes a compressed Base64 ARGB pixel buffer while guarding against
     * oversized inputs and decompression bombs. Returns null if invalid or overflowing.
     */
    fun decodePixelsStrict(encoded: String, expectedSize: Int): IntArray? {
        if (expectedSize !in 1..SecurityGuards.MAX_PIXEL_GRID_CELLS) return null
        if (encoded.isBlank()) return IntArray(expectedSize)
        if (encoded.length > SecurityGuards.MAX_BASE64_PIXEL_CHARS) return null
        val maxOutputBytes = expectedSize * 4
        val compressed = try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (compressed.isEmpty() || compressed.size > SecurityGuards.MAX_BASE64_PIXEL_CHARS) return null
        val inflater = Inflater()
        return try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream(minOf(maxOutputBytes, 16 * 1024))
            val buf = ByteArray(1024)
            var total = 0
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                }
                total += count
                if (total > maxOutputBytes) return null
                if (count > 0) out.write(buf, 0, count)
            }
            val bytes = out.toByteArray()
            if (bytes.isEmpty() || bytes.size % 4 != 0) return null
            val pixels = IntArray(expectedSize)
            val count = minOf(expectedSize, bytes.size / 4)
            for (i in 0 until count) {
                val o = i * 4
                pixels[i] =
                    ((bytes[o].toInt() and 0xFF) shl 24) or
                        ((bytes[o + 1].toInt() and 0xFF) shl 16) or
                        ((bytes[o + 2].toInt() and 0xFF) shl 8) or
                        (bytes[o + 3].toInt() and 0xFF)
            }
            pixels
        } catch (_: Exception) {
            null
        } finally {
            inflater.end()
        }
    }

    fun decodePixels(encoded: String, expectedSize: Int): IntArray {
        val safeSize = expectedSize.coerceIn(1, SecurityGuards.MAX_PIXEL_GRID_CELLS)
        return decodePixelsStrict(encoded, safeSize) ?: IntArray(safeSize)
    }

    fun floodFill(pixels: IntArray, width: Int, height: Int, startX: Int, startY: Int, newColor: Int): IntArray {
        if (startX !in 0 until width || startY !in 0 until height) return pixels
        val out = pixels.copyOf()
        val targetColor = out[startY * width + startX]
        if (targetColor == newColor) return out
        val queue = ArrayDeque<Int>()
        queue.add(startY * width + startX)
        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            if (out[idx] != targetColor) continue
            out[idx] = newColor
            val x = idx % width
            val y = idx / width
            if (x > 0 && out[idx - 1] == targetColor) queue.add(idx - 1)
            if (x < width - 1 && out[idx + 1] == targetColor) queue.add(idx + 1)
            if (y > 0 && out[idx - width] == targetColor) queue.add(idx - width)
            if (y < height - 1 && out[idx + width] == targetColor) queue.add(idx + width)
        }
        return out
    }

    fun bresenhamLine(x0: Int, y0: Int, x1: Int, y1: Int): List<PixelPoint> {
        val points = mutableListOf<PixelPoint>()
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val dy = abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx - dy
        while (true) {
            points.add(PixelPoint(cx, cy))
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy
                cx += sx
            }
            if (e2 < dx) {
                err += dx
                cy += sy
            }
        }
        return points
    }

    /** Removes L-shaped corner jaggies from a freehand stroke path (pixel-perfect drawing). */
    fun filterPixelPerfect(points: List<PixelPoint>): List<PixelPoint> {
        if (points.size < 3) return points
        val out = mutableListOf<PixelPoint>()
        out.add(points.first())
        var i = 1
        while (i < points.size - 1) {
            val prev = out.last()
            val curr = points[i]
            val next = points[i + 1]
            val isCorner =
                (prev.x == curr.x || prev.y == curr.y) &&
                    (next.x == curr.x || next.y == curr.y) &&
                    prev.x != next.x &&
                    prev.y != next.y &&
                    abs(prev.x - next.x) == 1 &&
                    abs(prev.y - next.y) == 1
            if (!isCorner) {
                out.add(curr)
            }
            i++
        }
        if (out.last() != points.last()) {
            out.add(points.last())
        }
        return out
    }

    fun moveRectPixels(
        source: IntArray,
        width: Int,
        height: Int,
        rect: PixelRect,
        dx: Int,
        dy: Int
    ): IntArray {
        if (dx == 0 && dy == 0) return source
        val out = source.copyOf()
        val captured = IntArray(rect.width * rect.height)
        for (y in rect.top..rect.bottom) {
            for (x in rect.left..rect.right) {
                if (x in 0 until width && y in 0 until height) {
                    captured[(y - rect.top) * rect.width + (x - rect.left)] = source[y * width + x]
                    out[y * width + x] = 0
                }
            }
        }
        for (y in 0 until rect.height) {
            for (x in 0 until rect.width) {
                val tx = rect.left + x + dx
                val ty = rect.top + y + dy
                if (tx in 0 until width && ty in 0 until height) {
                    out[ty * width + tx] = captured[y * rect.width + x]
                }
            }
        }
        return out
    }

    fun exportPngBytes(width: Int, height: Int, pixels: IntArray, exportScale: Int = 8): ByteArray {
        val raw = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        raw.setPixels(pixels, 0, width, 0, 0, width, height)
        val scaled = if (exportScale > 1) {
            Bitmap.createScaledBitmap(raw, width * exportScale, height * exportScale, false)
        } else raw
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        if (scaled !== raw) scaled.recycle()
        raw.recycle()
        return out.toByteArray()
    }

    fun exportSpriteSheetPng(
        width: Int,
        height: Int,
        frames: List<AnimationFrame>,
        exportScale: Int = 4
    ): ByteArray {
        val count = frames.size.coerceAtLeast(1)
        val sheet = Bitmap.createBitmap(width * count, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        val paint = Paint().apply { isFilterBitmap = false }
        frames.forEachIndexed { idx, frame ->
            val frameBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            if (frame.pixels.size == width * height) {
                frameBmp.setPixels(frame.pixels, 0, width, 0, 0, width, height)
            }
            canvas.drawBitmap(
                frameBmp,
                Rect(0, 0, width, height),
                Rect(idx * width, 0, (idx + 1) * width, height),
                paint
            )
            frameBmp.recycle()
        }
        val scaled = if (exportScale > 1) {
            Bitmap.createScaledBitmap(sheet, sheet.width * exportScale, sheet.height * exportScale, false)
        } else sheet
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
        if (scaled !== sheet) scaled.recycle()
        sheet.recycle()
        return out.toByteArray()
    }

    /**
     * Safely decodes an imported image into a [targetWidth] x [targetHeight] pixel grid.
     * Enforces maximum byte size, pre-decode dimension bounds, and power-of-two downsampling.
     */
    fun importPngToGrid(pngBytes: ByteArray, targetWidth: Int, targetHeight: Int): IntArray? {
        if (pngBytes.isEmpty() || pngBytes.size.toLong() > SecurityGuards.MAX_IMAGE_IMPORT_BYTES) return null
        if (!SecurityGuards.hasSupportedImageHeader(pngBytes)) return null
        if (targetWidth !in 1..SecurityGuards.MAX_PIXEL_GRID_DIM || targetHeight !in 1..SecurityGuards.MAX_PIXEL_GRID_DIM) {
            return null
        }
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, boundsOpts)
        if (!SecurityGuards.isSafeImageDimensions(boundsOpts.outWidth, boundsOpts.outHeight)) {
            return null
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = SecurityGuards.computeSafeInSampleSize(
                boundsOpts.outWidth,
                boundsOpts.outHeight,
                maxOf(targetWidth, targetHeight) * 2
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = try {
            BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, decodeOpts)
        } catch (_: OutOfMemoryError) {
            null
        } ?: return null
        var scaled: Bitmap? = null
        return try {
            scaled = Bitmap.createScaledBitmap(decoded, targetWidth, targetHeight, false)
            val pixels = IntArray(targetWidth * targetHeight)
            scaled.getPixels(pixels, 0, targetWidth, 0, 0, targetWidth, targetHeight)
            pixels
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } finally {
            if (scaled != null && scaled !== decoded && !scaled.isRecycled) scaled.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    /** Safely decodes a local image file (e.g., saved postcard) enforcing size and dimension limits. */
    fun decodeFileSafely(file: File?, maxDim: Int = 1280): Bitmap? {
        if (file == null || !file.exists() || !file.isFile) return null
        val len = file.length()
        if (len <= 0L || len > SecurityGuards.MAX_IMAGE_IMPORT_BYTES) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (!SecurityGuards.isSafeImageDimensions(bounds.outWidth, bounds.outHeight)) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = SecurityGuards.computeSafeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    fun resizeGrid(source: IntArray, oldW: Int, oldH: Int, newW: Int, newH: Int): IntArray {
        val out = IntArray(newW * newH)
        for (y in 0 until minOf(oldH, newH)) {
            for (x in 0 until minOf(oldW, newW)) {
                out[y * newW + x] = source[y * oldW + x]
            }
        }
        return out
    }

    fun scaleGridNearest(source: IntArray, oldW: Int, oldH: Int, newW: Int, newH: Int): IntArray {
        if (oldW == newW && oldH == newH) return source.copyOf()
        val out = IntArray(newW * newH)
        for (y in 0 until newH) {
            val sy = (y * oldH / newH).coerceIn(0, oldH - 1)
            for (x in 0 until newW) {
                val sx = (x * oldW / newW).coerceIn(0, oldW - 1)
                out[y * newW + x] = source[sy * oldW + sx]
            }
        }
        return out
    }

    /** Expands a list of pixel points across horizontal and/or vertical symmetry axes. */
    fun mirrorPoints(
        points: List<PixelPoint>,
        width: Int,
        height: Int,
        mirrorX: Boolean,
        mirrorY: Boolean
    ): List<PixelPoint> {
        if (!mirrorX && !mirrorY) return points
        val out = LinkedHashSet<PixelPoint>(points.size * 4)
        for (p in points) {
            val mx = width - 1 - p.x
            val my = height - 1 - p.y
            out.add(p)
            if (mirrorX) out.add(PixelPoint(mx, p.y))
            if (mirrorY) out.add(PixelPoint(p.x, my))
            if (mirrorX && mirrorY) out.add(PixelPoint(mx, my))
        }
        return out.toList()
    }

    /** Rasterizes an axis-aligned rectangle outline or filled box. */
    fun rectanglePoints(x0: Int, y0: Int, x1: Int, y1: Int, filled: Boolean): List<PixelPoint> {
        val left = minOf(x0, x1)
        val right = maxOf(x0, x1)
        val top = minOf(y0, y1)
        val bottom = maxOf(y0, y1)
        val out = mutableListOf<PixelPoint>()
        for (y in top..bottom) {
            for (x in left..right) {
                if (filled || y == top || y == bottom || x == left || x == right) {
                    out.add(PixelPoint(x, y))
                }
            }
        }
        return out
    }

    /** Rasterizes an ellipse/circle fitted cleanly inside the bounding box (x0,y0)-(x1,y1). */
    fun ellipsePoints(x0: Int, y0: Int, x1: Int, y1: Int, filled: Boolean): List<PixelPoint> {
        val left = minOf(x0, x1)
        val right = maxOf(x0, x1)
        val top = minOf(y0, y1)
        val bottom = maxOf(y0, y1)
        val cx = (left + right) / 2.0
        val cy = (top + bottom) / 2.0
        val rx = ((right - left) / 2.0).coerceAtLeast(0.5)
        val ry = ((bottom - top) / 2.0).coerceAtLeast(0.5)
        val out = LinkedHashSet<PixelPoint>()
        if (filled) {
            for (y in top..bottom) {
                for (x in left..right) {
                    val nx = (x - cx) / (rx + 0.3)
                    val ny = (y - cy) / (ry + 0.3)
                    if (nx * nx + ny * ny <= 1.0) out.add(PixelPoint(x, y))
                }
            }
        } else {
            val steps = ((maxOf(rx, ry) + 1.0) * 16.0).toInt().coerceIn(24, 360)
            for (i in 0..steps) {
                val theta = (2.0 * Math.PI * i) / steps
                val px = Math.round(cx + rx * kotlin.math.cos(theta)).toInt()
                val py = Math.round(cy + ry * kotlin.math.sin(theta)).toInt()
                out.add(PixelPoint(px, py))
            }
        }
        return out.toList()
    }

    /** Composites a base pixel array with optional overlay arrays (hair, clothing, accessory). */
    fun compositeOverlays(
        width: Int,
        height: Int,
        base: IntArray,
        overlays: List<Triple<Int, Int, IntArray>>
    ): IntArray {
        val out = if (base.size == width * height) base.copyOf() else IntArray(width * height)
        for ((ow, oh, opx) in overlays) {
            val scaled = if (ow == width && oh == height) opx else scaleGridNearest(opx, ow, oh, width, height)
            for (i in out.indices) {
                val src = scaled.getOrElse(i) { 0 }
                val sa = argbAlpha(src)
                if (sa == 0) continue
                out[i] = if (sa == 255 || argbAlpha(out[i]) == 0) src else blendOver(src, out[i])
            }
        }
        return out
    }

    fun getOrRenderFlippedBitmap(
        cacheKey: String,
        source: Bitmap
    ): Bitmap {
        val flippedKey = "${cacheKey}_flipH"
        bitmapCache.get(flippedKey)?.let { cached ->
            if (!cached.isRecycled && cached.width == source.width && cached.height == source.height) {
                return cached
            }
        }
        val matrix = android.graphics.Matrix().apply { postScale(-1f, 1f, source.width / 2f, source.height / 2f) }
        val flipped = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, false)
        bitmapCache.put(flippedKey, flipped)
        return flipped
    }

    /** Flips a pixel buffer horizontally across its vertical center axis. */
    fun flipHorizontal(pixels: IntArray, width: Int, height: Int): IntArray {
        if (pixels.size != width * height || width <= 1) return pixels.copyOf()
        val out = IntArray(pixels.size)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                out[row + (width - 1 - x)] = pixels[row + x]
            }
        }
        return out
    }

    /** Flips a pixel buffer vertically across its horizontal center axis. */
    fun flipVertical(pixels: IntArray, width: Int, height: Int): IntArray {
        if (pixels.size != width * height || height <= 1) return pixels.copyOf()
        val out = IntArray(pixels.size)
        for (y in 0 until height) {
            val srcRow = y * width
            val dstRow = (height - 1 - y) * width
            System.arraycopy(pixels, srcRow, out, dstRow, width)
        }
        return out
    }

    /** Rotates a pixel buffer 90 degrees clockwise (returns a new width/height pair if non-square). */
    fun rotate90Cw(pixels: IntArray, width: Int, height: Int): Triple<Int, Int, IntArray> {
        if (pixels.size != width * height) return Triple(width, height, pixels.copyOf())
        val newW = height
        val newH = width
        val out = IntArray(newW * newH)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val dstX = height - 1 - y
                val dstY = x
                out[dstY * newW + dstX] = pixels[y * width + x]
            }
        }
        return Triple(newW, newH, out)
    }

    /** Shifts all pixels by (dx, dy) with wrap-around so nothing is lost when nudging. */
    fun nudgePixels(pixels: IntArray, width: Int, height: Int, dx: Int, dy: Int): IntArray {
        if (pixels.size != width * height || (dx == 0 && dy == 0)) return pixels.copyOf()
        val out = IntArray(pixels.size)
        for (y in 0 until height) {
            val ny = ((y + dy) % height + height) % height
            for (x in 0 until width) {
                val nx = ((x + dx) % width + width) % width
                out[ny * width + nx] = pixels[y * width + x]
            }
        }
        return out
    }
}

