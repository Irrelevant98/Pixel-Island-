package com.example.security

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets

/**
 * Centralized validation, path confinement, bounded I/O, and atomic persistence
 * helpers for Pixel Island. Pure JVM-compatible so every safeguard is unit-testable.
 */
object SecurityGuards {
    const val MAX_IMAGE_IMPORT_BYTES: Long = 10L * 1024L * 1024L        // 10 MB
    const val MAX_IMAGE_DIMENSION: Int = 4096
    const val MAX_IMAGE_TOTAL_PIXELS: Long = 16_777_216L                // 4096 x 4096
    const val MAX_PIXEL_GRID_DIM: Int = 64
    const val MIN_PIXEL_GRID_DIM: Int = 8
    const val MAX_PIXEL_GRID_CELLS: Int = MAX_PIXEL_GRID_DIM * MAX_PIXEL_GRID_DIM
    const val MAX_BACKUP_JSON_BYTES: Long = 16L * 1024L * 1024L         // 16 MB
    const val MAX_CHAR_JSON_BYTES: Long = 2L * 1024L * 1024L            // 2 MB
    const val MAX_LOCAL_STORE_BYTES: Long = 8L * 1024L * 1024L          // 8 MB
    const val MAX_SHARE_EXPORT_BYTES: Long = 25L * 1024L * 1024L        // 25 MB
    const val MAX_BASE64_PIXEL_CHARS: Int = 64 * 1024                   // generous cap for 64x64 ARGB compressed
    const val MAX_BACKUP_ENTITIES_PER_TABLE: Int = 10_000
    const val MAX_TEXT_FIELD_LEN: Int = 4_000
    const val MAX_NAME_LEN: Int = 80
    const val STALE_CACHE_MAX_AGE_MS: Long = 24L * 60L * 60L * 1000L    // 24 hours

    private val SAFE_POSTCARD_NAME = Regex("^[a-zA-Z0-9][a-zA-Z0-9_-]{0,63}\\.png$")
    private val SAFE_SHARE_NAME = Regex("^[a-zA-Z0-9][a-zA-Z0-9._-]{0,79}$")
    private val INVALID_PATH_CHARS = Regex("[^a-zA-Z0-9._-]")

    /** Returns true only for flat PNG filenames with no separators, traversal, or control chars. */
    fun isSafePostcardFileName(fileName: String?): Boolean {
        if (fileName.isNullOrBlank()) return false
        if (fileName.contains('\u0000') || fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) {
            return false
        }
        return SAFE_POSTCARD_NAME.matches(fileName)
    }

    /**
     * Resolves [childName] strictly inside [baseDir] using canonical path verification.
     * Returns null if [childName] attempts traversal, uses separators, or escapes [baseDir].
     */
    fun resolveConfinedFile(baseDir: File, childName: String?): File? {
        if (childName.isNullOrBlank()) return null
        if (childName.contains('\u0000') || childName.contains('/') || childName.contains('\\') || childName.contains("..")) {
            return null
        }
        if (childName == "." || childName == "..") return null
        return runCatching {
            val canonicalBase = baseDir.canonicalFile
            val candidate = File(canonicalBase, childName)
            val canonicalCandidate = candidate.canonicalFile
            val basePrefix = if (canonicalBase.path.endsWith(File.separator)) {
                canonicalBase.path
            } else {
                canonicalBase.path + File.separator
            }
            if (!canonicalCandidate.path.startsWith(basePrefix)) return@runCatching null
            if (canonicalCandidate.parentFile != canonicalBase) return@runCatching null
            canonicalCandidate
        }.getOrNull()
    }

    /** Resolves a postcard PNG strictly inside [postcardsDir], rejecting malicious filenames. */
    fun resolvePostcardFile(postcardsDir: File, fileName: String?): File? {
        if (!isSafePostcardFileName(fileName)) return null
        return resolveConfinedFile(postcardsDir, fileName)
    }

    /** Sanitizes an export filename for FileProvider sharing, guaranteeing no traversal or empty names. */
    fun sanitizeShareFileName(rawName: String?, fallback: String = "pixel_island_export.bin"): String {
        val base = rawName?.trim().orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace('\u0000', '_')
            .replace("..", "_")
            .replace(INVALID_PATH_CHARS, "_")
            .trimStart('.', '_')
            .take(80)
        return if (base.isNotEmpty() && SAFE_SHARE_NAME.matches(base)) base else fallback
    }

    /**
     * Reads at most [maxBytes] from [input]. Throws [FileTooLargeException] if the stream
     * exceeds [maxBytes] so oversized imports cannot exhaust application memory.
     */
    fun readBytesWithLimit(input: InputStream, maxBytes: Long): ByteArray {
        require(maxBytes > 0) { "maxBytes must be positive" }
        val out = ByteArrayOutputStream(minOf(maxBytes, 64L * 1024L).toInt())
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw FileTooLargeException("File exceeds maximum allowed size (${maxBytes / (1024 * 1024)} MB).")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    /** Reads UTF-8 text from [input] enforcing [maxBytes]. */
    fun readTextWithLimit(input: InputStream, maxBytes: Long): String {
        val bytes = readBytesWithLimit(input, maxBytes)
        return String(bytes, StandardCharsets.UTF_8)
    }

    /** Reads UTF-8 text from a local [file] enforcing [maxBytes], returning null if absent or oversized. */
    fun readLocalTextSafely(file: File, maxBytes: Long = MAX_LOCAL_STORE_BYTES): String? {
        if (!file.exists() || !file.isFile) return null
        if (file.length() > maxBytes) return null
        return runCatching {
            file.inputStream().use { readTextWithLimit(it, maxBytes) }
        }.getOrNull()
    }

    /**
     * Writes [bytes] atomically using a temporary sibling file and fsync before renaming,
     * protecting existing player progress against mid-write crashes or low storage.
     */
    fun writeBytesAtomic(target: File, bytes: ByteArray): Boolean {
        val parent = target.parentFile ?: return false
        if (!parent.exists() && !parent.mkdirs()) return false
        val temp = File(parent, "${target.name}.tmp")
        return try {
            FileOutputStream(temp).use { fos ->
                fos.write(bytes)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (target.exists() && !temp.renameTo(target)) {
                // Fallback on filesystems where renameTo won't overwrite an existing file
                val backup = File(parent, "${target.name}.bak")
                if (backup.exists()) backup.delete()
                if (!target.renameTo(backup)) {
                    temp.delete()
                    return false
                }
                if (!temp.renameTo(target)) {
                    backup.renameTo(target)
                    temp.delete()
                    return false
                }
                backup.delete()
            } else if (!target.exists() && !temp.renameTo(target)) {
                temp.delete()
                return false
            }
            true
        } catch (_: IOException) {
            runCatching { temp.delete() }
            false
        } catch (_: SecurityException) {
            runCatching { temp.delete() }
            false
        }
    }

    /** Writes UTF-8 [text] atomically to [target]. */
    fun writeTextAtomic(target: File, text: String): Boolean =
        writeBytesAtomic(target, text.toByteArray(StandardCharsets.UTF_8))

    /** Removes stale temporary export files inside [cacheExportsDir]. */
    fun pruneStaleFiles(dir: File, maxAgeMs: Long = STALE_CACHE_MAX_AGE_MS, nowMs: Long = System.currentTimeMillis()) {
        if (!dir.exists() || !dir.isDirectory) return
        val cutoff = nowMs - maxAgeMs
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff) {
                runCatching { f.delete() }
            }
        }
    }

    /** Validates image dimensions before decoding to prevent allocation bombs. */
    fun isSafeImageDimensions(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        if (width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION) return false
        return width.toLong() * height.toLong() <= MAX_IMAGE_TOTAL_PIXELS
    }

    /** Lightweight magic-byte check so non-image payloads are rejected before invoking native decoders. */
    fun hasSupportedImageHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() && bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() && bytes[7] == 0x0A.toByte()
        if (isPng) return true
        // JPEG: FF D8 FF
        val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        if (isJpeg) return true
        // GIF: GIF87a or GIF89a
        val isGif = bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() &&
            bytes[3] == '8'.code.toByte() && (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
            bytes[5] == 'a'.code.toByte()
        if (isGif) return true
        // WebP: RIFF....WEBP
        if (bytes.size >= 12) {
            val isWebp = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
            if (isWebp) return true
        }
        // BMP: BM
        val isBmp = bytes[0] == 'B'.code.toByte() && bytes[1] == 'M'.code.toByte()
        return isBmp
    }

    /** Computes a safe power-of-two BitmapFactory inSampleSize for downsampling toward target dimensions. */
    fun computeSafeInSampleSize(srcWidth: Int, srcHeight: Int, targetMaxDim: Int): Int {
        val safeTarget = targetMaxDim.coerceAtLeast(1)
        var sample = 1
        var w = srcWidth
        var h = srcHeight
        while (w / 2 >= safeTarget && h / 2 >= safeTarget && sample < 128) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample
    }

    /** Trims and bounds user-imported string fields to protect storage and UI responsiveness. */
    fun clampText(value: String?, maxLen: Int = MAX_TEXT_FIELD_LEN): String =
        value?.replace('\u0000', ' ')?.trim()?.take(maxLen).orEmpty()

    class FileTooLargeException(message: String) : IOException(message)
}
