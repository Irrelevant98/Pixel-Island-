package com.example.graphics

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.security.SecurityGuards
import java.io.File

/**
 * Zero-permission Sharesheet helper backed by FileProvider cache directory.
 * Strictly confines exported files inside cacheDir/exports and cleans up stale files.
 */
object ShareUtils {
    fun shareBytes(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        title: String
    ): Boolean {
        if (bytes.isEmpty() || bytes.size.toLong() > SecurityGuards.MAX_SHARE_EXPORT_BYTES) {
            return false
        }
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            SecurityGuards.pruneStaleFiles(dir)
            val safeName = SecurityGuards.sanitizeShareFileName(fileName)
            val file = SecurityGuards.resolveConfinedFile(dir, safeName) ?: return@runCatching false
            if (!SecurityGuards.writeBytesAtomic(file, bytes)) return@runCatching false
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
            true
        }.getOrDefault(false)
    }
}
