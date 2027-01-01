package com.example.graphics

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import com.example.data.model.MatchDifficulty
import com.example.security.SecurityGuards
import com.example.simulation.PixelMatchEngine
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

/** Processed preview output of a user-uploaded PNG/JPG/WEBP image before saving as a challenge. */
data class PixelMatchConversionResult(
    val pixels: IntArray,
    val palette: List<Int>,
    val width: Int,
    val height: Int,
    val difficulty: MatchDifficulty
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PixelMatchConversionResult) return false
        return width == other.width &&
            height == other.height &&
            difficulty == other.difficulty &&
            palette == other.palette &&
            pixels.contentEquals(other.pixels)
    }

    override fun hashCode(): Int {
        var r = pixels.contentHashCode()
        r = 31 * r + palette.hashCode()
        r = 31 * r + width
        r = 31 * r + height
        r = 31 * r + difficulty.hashCode()
        return r
    }
}

/**
 * Local, offline-only image validator, cropper, resizer, and pixel-art converter
 * specifically supporting PNG, JPG, and WEBP uploads with strict safety limits.
 */
object PixelMatchImageProcessor {

    /** Strict magic-byte check restricting Pixel Matching uploads to PNG, JPG, or WEBP only. */
    fun isSupportedUploadFormat(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() && bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() && bytes[7] == 0x0A.toByte()
        if (isPng) return true
        val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        if (isJpeg) return true
        val isWebp = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return isWebp
    }

    /** Safely decodes an uploaded image into a bounded working Bitmap (max 1024 px longest side). */
    fun decodeUploadSafely(bytes: ByteArray, maxWorkingDim: Int = 1024): Bitmap? {
        if (bytes.isEmpty() || bytes.size.toLong() > SecurityGuards.MAX_IMAGE_IMPORT_BYTES) return null
        if (!isSupportedUploadFormat(bytes)) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (!SecurityGuards.isSafeImageDimensions(bounds.outWidth, bounds.outHeight)) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = SecurityGuards.computeSafeInSampleSize(bounds.outWidth, bounds.outHeight, maxWorkingDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    /** Encodes the preserved original Bitmap as PNG bytes bounded by [SecurityGuards.MAX_IMAGE_IMPORT_BYTES]. */
    fun encodePreservedOriginalPng(bitmap: Bitmap): ByteArray? {
        return try {
            val maxDim = 1024
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
                val nw = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
                val nh = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bitmap, nw, nh, true)
            } else bitmap
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
            val bytes = out.toByteArray()
            if (bytes.isEmpty() || bytes.size.toLong() > SecurityGuards.MAX_IMAGE_IMPORT_BYTES) null else bytes
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Computes a safe square crop [Rect] inside [srcWidth] x [srcHeight].
     * @param cropZoom 1f = largest inscribed square, up to 4f = tighter zoom
     * @param panX normalized offset in [0f, 1f] (0.5f = centered)
     * @param panY normalized offset in [0f, 1f] (0.5f = centered)
     */
    fun computeSquareCropRect(
        srcWidth: Int,
        srcHeight: Int,
        cropZoom: Float,
        panX: Float,
        panY: Float
    ): Rect {
        val baseSide = min(srcWidth, srcHeight).coerceAtLeast(1)
        val z = cropZoom.coerceIn(1f, 4f)
        val side = (baseSide / z).roundToInt().coerceIn(1, baseSide)
        val maxLeft = (srcWidth - side).coerceAtLeast(0)
        val maxTop = (srcHeight - side).coerceAtLeast(0)
        val left = (maxLeft * panX.coerceIn(0f, 1f)).roundToInt().coerceIn(0, maxLeft)
        val top = (maxTop * panY.coerceIn(0f, 1f)).roundToInt().coerceIn(0, maxTop)
        return Rect(left, top, left + side, top + side)
    }

    /**
     * Crops [source], resizes to [targetDim] x [targetDim], quantizes to [colorCount] colors,
     * and computes the resulting challenge difficulty.
     */
    fun convertToPixelReference(
        source: Bitmap,
        targetDim: Int,
        colorCount: Int,
        cropZoom: Float = 1f,
        panX: Float = 0.5f,
        panY: Float = 0.5f
    ): PixelMatchConversionResult {
        val dim = targetDim.coerceIn(8, 32)
        val crop = computeSquareCropRect(source.width, source.height, cropZoom, panX, panY)
        var cropped: Bitmap? = null
        var resized: Bitmap? = null
        return try {
            cropped = Bitmap.createBitmap(source, crop.left, crop.top, crop.width().coerceAtLeast(1), crop.height().coerceAtLeast(1))
            resized = Bitmap.createScaledBitmap(cropped, dim, dim, true)
            val rawPixels = IntArray(dim * dim)
            resized.getPixels(rawPixels, 0, dim, 0, 0, dim, dim)
            val (quantized, palette) = PixelMatchEngine.quantizeColors(rawPixels, colorCount)
            val difficulty = PixelMatchEngine.classifyDifficulty(dim, dim, quantized)
            PixelMatchConversionResult(
                pixels = quantized,
                palette = palette,
                width = dim,
                height = dim,
                difficulty = difficulty
            )
        } finally {
            if (resized != null && resized !== cropped && resized !== source && !resized.isRecycled) resized.recycle()
            if (cropped != null && cropped !== source && !cropped.isRecycled) cropped.recycle()
        }
    }
}
