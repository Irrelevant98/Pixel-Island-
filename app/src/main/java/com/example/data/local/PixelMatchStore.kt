package com.example.data.local

import com.example.data.model.PixelMatchCollectionState
import com.example.security.SecurityGuards
import java.io.File

/**
 * Confined, atomic local persistence for the Pixel Matching mini-game:
 * - Custom challenges, folders, best scores, claimed rewards -> filesDir/pixel_match/challenges.json
 * - Preserved original uploaded images -> filesDir/pixel_match/originals/orig_<id>.png
 */
object PixelMatchStore {
    private const val ROOT_DIR = "pixel_match"
    private const val STATE_FILE = "challenges.json"
    private const val ORIGINALS_DIR = "originals"
    private val adapter = SerializationHelper.moshi.adapter(PixelMatchCollectionState::class.java)

    private fun rootDir(filesDir: File): File = File(filesDir, ROOT_DIR).apply { mkdirs() }
    private fun originalsDir(filesDir: File): File = File(rootDir(filesDir), ORIGINALS_DIR).apply { mkdirs() }

    fun load(filesDir: File): PixelMatchCollectionState {
        val file = SecurityGuards.resolveConfinedFile(rootDir(filesDir), STATE_FILE)
            ?: return PixelMatchCollectionState()
        val text = SecurityGuards.readLocalTextSafely(file, SecurityGuards.MAX_LOCAL_STORE_BYTES)
            ?: return PixelMatchCollectionState()
        return runCatching {
            adapter.fromJson(text)?.let { sanitize(it) }
        }.getOrNull() ?: PixelMatchCollectionState()
    }

    fun save(filesDir: File, state: PixelMatchCollectionState): Boolean {
        val file = SecurityGuards.resolveConfinedFile(rootDir(filesDir), STATE_FILE) ?: return false
        return SecurityGuards.writeTextAtomic(file, adapter.toJson(sanitize(state)))
    }

    fun saveOriginalImage(filesDir: File, fileName: String, pngBytes: ByteArray): Boolean {
        if (pngBytes.isEmpty() || pngBytes.size.toLong() > SecurityGuards.MAX_IMAGE_IMPORT_BYTES) return false
        if (!SecurityGuards.isSafePostcardFileName(fileName)) return false
        val target = SecurityGuards.resolveConfinedFile(originalsDir(filesDir), fileName) ?: return false
        return SecurityGuards.writeBytesAtomic(target, pngBytes)
    }

    fun originalImageFile(filesDir: File, fileName: String?): File? {
        if (!SecurityGuards.isSafePostcardFileName(fileName)) return null
        return SecurityGuards.resolveConfinedFile(originalsDir(filesDir), fileName)
    }

    fun deleteOriginalImage(filesDir: File, fileName: String?): Boolean {
        val target = originalImageFile(filesDir, fileName) ?: return false
        return runCatching { if (target.exists()) target.delete() else false }.getOrDefault(false)
    }

    private fun sanitize(state: PixelMatchCollectionState): PixelMatchCollectionState {
        val cleanFolders = state.folders
            .map { SecurityGuards.clampText(it, 32) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(24)
            .ifEmpty { listOf("Favorites", "Cozy Photos", "Nature", "Characters") }

        val cleanChallenges = state.customChallenges
            .take(200)
            .map { c ->
                val safeOrig = c.originalFileName?.takeIf { SecurityGuards.isSafePostcardFileName(it) }
                c.copy(
                    name = SecurityGuards.clampText(c.name, 60).ifBlank { "Custom Challenge" },
                    folder = SecurityGuards.clampText(c.folder, 32).ifBlank { "Favorites" },
                    width = c.width.coerceIn(8, 32),
                    height = c.height.coerceIn(8, 32),
                    hasOriginalImage = c.hasOriginalImage && safeOrig != null,
                    originalFileName = safeOrig
                )
            }

        return state.copy(
            customChallenges = cleanChallenges,
            folders = cleanFolders
        )
    }
}
