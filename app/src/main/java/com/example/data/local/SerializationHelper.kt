package com.example.data.local

import com.example.data.model.AnimationCategory
import com.example.data.model.AnimationFrame
import com.example.data.model.AnimationProject
import com.example.data.model.AssetCategory
import com.example.data.model.ExportedCharacterBundle
import com.example.data.model.FullBackupBundle
import com.example.data.model.PixelAsset
import com.example.data.model.PixelLayer
import com.example.graphics.PixelBitmapUtils
import com.example.security.SecurityGuards
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException

data class SerializedLayer(
    val id: String,
    val name: String,
    val visible: Boolean = true,
    val encodedPixels: String,
    val opacity: Float = 1.0f
)

data class SerializedFrame(
    val id: String,
    val durationMs: Int = 220,
    val encodedPixels: String
)

object SerializationHelper {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val layerListType = Types.newParameterizedType(List::class.java, SerializedLayer::class.java)
    private val layerListAdapter: JsonAdapter<List<SerializedLayer>> = moshi.adapter(layerListType)

    private val frameListType = Types.newParameterizedType(List::class.java, SerializedFrame::class.java)
    private val frameListAdapter: JsonAdapter<List<SerializedFrame>> = moshi.adapter(frameListType)

    val charExportAdapter: JsonAdapter<ExportedCharacterBundle> = moshi.adapter(ExportedCharacterBundle::class.java)
    val backupAdapter: JsonAdapter<FullBackupBundle> = moshi.adapter(FullBackupBundle::class.java)

    inline fun <reified T> listToJson(list: List<T>): String {
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return moshi.adapter<List<T>>(type).toJson(list)
    }

    inline fun <reified T> jsonToList(json: String): List<T> {
        return try {
            val type = Types.newParameterizedType(List::class.java, T::class.java)
            moshi.adapter<List<T>>(type).fromJson(json) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Parses a JSON array strictly without swallowing malformed input into an empty list.
     * Throws [IllegalArgumentException] on blank, malformed, oversized, or non-array payloads.
     */
    inline fun <reified T> parseJsonListStrict(
        json: String,
        fieldName: String,
        maxItems: Int = SecurityGuards.MAX_BACKUP_ENTITIES_PER_TABLE
    ): List<T> {
        if (json.isBlank()) throw IllegalArgumentException("Backup section '$fieldName' is missing or empty.")
        if (json.length.toLong() > SecurityGuards.MAX_BACKUP_JSON_BYTES) {
            throw IllegalArgumentException("Backup section '$fieldName' exceeds maximum allowed size.")
        }
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        val parsed = try {
            moshi.adapter<List<T>>(type).fromJson(json)
        } catch (e: JsonDataException) {
            throw IllegalArgumentException("Backup section '$fieldName' has invalid structure.", e)
        } catch (e: IOException) {
            throw IllegalArgumentException("Backup section '$fieldName' could not be parsed as JSON.", e)
        } ?: throw IllegalArgumentException("Backup section '$fieldName' was null.")
        if (parsed.size > maxItems) {
            throw IllegalArgumentException("Backup section '$fieldName' has too many entries (${parsed.size}).")
        }
        return parsed
    }

    /** Parses a JSON object strictly, throwing [IllegalArgumentException] if null or malformed. */
    inline fun <reified T> parseJsonObjStrict(json: String, fieldName: String): T {
        if (json.isBlank()) throw IllegalArgumentException("Backup section '$fieldName' is missing or empty.")
        if (json.length.toLong() > SecurityGuards.MAX_BACKUP_JSON_BYTES) {
            throw IllegalArgumentException("Backup section '$fieldName' exceeds maximum allowed size.")
        }
        return try {
            moshi.adapter(T::class.java).fromJson(json)
                ?: throw IllegalArgumentException("Backup section '$fieldName' was null.")
        } catch (e: JsonDataException) {
            throw IllegalArgumentException("Backup section '$fieldName' has invalid structure.", e)
        } catch (e: IOException) {
            throw IllegalArgumentException("Backup section '$fieldName' could not be parsed as JSON.", e)
        }
    }

    inline fun <reified T> objToJson(obj: T): String = moshi.adapter(T::class.java).toJson(obj)
    inline fun <reified T> jsonToObj(json: String): T? = try {
        moshi.adapter(T::class.java).fromJson(json)
    } catch (_: Exception) {
        null
    }

    fun encodeLayers(layers: List<PixelLayer>): String {
        val serialized = layers.map {
            SerializedLayer(
                id = it.id,
                name = it.name,
                visible = it.visible,
                encodedPixels = PixelBitmapUtils.encodePixels(it.pixels),
                opacity = it.opacity
            )
        }
        return layerListAdapter.toJson(serialized)
    }

    fun decodeLayers(json: String, width: Int, height: Int): List<PixelLayer> {
        val safeW = width.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val safeH = height.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val size = (safeW * safeH).coerceIn(1, SecurityGuards.MAX_PIXEL_GRID_CELLS)
        val parsed = try {
            layerListAdapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
        if (parsed.isNullOrEmpty()) {
            return listOf(PixelLayer("layer_1", "Layer 1", true, IntArray(size)))
        }
        return parsed.take(32).map {
            PixelLayer(
                id = SecurityGuards.clampText(it.id, 64).ifBlank { "layer_1" },
                name = SecurityGuards.clampText(it.name, SecurityGuards.MAX_NAME_LEN).ifBlank { "Layer" },
                visible = it.visible,
                pixels = PixelBitmapUtils.decodePixels(it.encodedPixels, size),
                opacity = if (it.opacity.isFinite()) it.opacity.coerceIn(0f, 1f) else 1f
            )
        }
    }

    fun encodeFrames(frames: List<AnimationFrame>): String {
        val serialized = frames.map {
            SerializedFrame(
                id = it.id,
                durationMs = it.durationMs,
                encodedPixels = PixelBitmapUtils.encodePixels(it.pixels)
            )
        }
        return frameListAdapter.toJson(serialized)
    }

    fun decodeFrames(json: String, width: Int, height: Int): List<AnimationFrame> {
        val safeW = width.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val safeH = height.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val size = (safeW * safeH).coerceIn(1, SecurityGuards.MAX_PIXEL_GRID_CELLS)
        val parsed = try {
            frameListAdapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
        if (parsed.isNullOrEmpty()) {
            return listOf(AnimationFrame("frame_1", 220, IntArray(size)))
        }
        return parsed.take(64).map {
            AnimationFrame(
                id = SecurityGuards.clampText(it.id, 64).ifBlank { "frame_1" },
                durationMs = it.durationMs.coerceIn(50, 2000),
                pixels = PixelBitmapUtils.decodePixels(it.encodedPixels, size)
            )
        }
    }

    fun PixelAssetEntity.toDomain(): PixelAsset {
        val safeW = width.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val safeH = height.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        return PixelAsset(
            id = id,
            name = name,
            category = runCatching { AssetCategory.valueOf(category) }.getOrDefault(AssetCategory.DECORATION),
            width = safeW,
            height = safeH,
            layers = decodeLayers(layersJson, safeW, safeH),
            isStarter = isStarter,
            updatedAt = updatedAt
        )
    }

    fun PixelAsset.toEntity(): PixelAssetEntity {
        val safeW = width.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val safeH = height.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        return PixelAssetEntity(
            id = id,
            name = name,
            category = category.name,
            width = safeW,
            height = safeH,
            layersJson = encodeLayers(layers),
            isStarter = isStarter,
            updatedAt = updatedAt
        )
    }

    fun AnimationProjectEntity.toDomain(): AnimationProject {
        val safeW = width.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val safeH = height.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        return AnimationProject(
            id = id,
            name = name,
            category = runCatching { AnimationCategory.valueOf(category) }.getOrDefault(AnimationCategory.IDLE),
            width = safeW,
            height = safeH,
            looping = looping,
            frames = decodeFrames(framesJson, safeW, safeH),
            assignedTargetId = assignedTargetId,
            updatedAt = updatedAt
        )
    }

    fun AnimationProject.toEntity(): AnimationProjectEntity {
        val safeW = width.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        val safeH = height.coerceIn(SecurityGuards.MIN_PIXEL_GRID_DIM, SecurityGuards.MAX_PIXEL_GRID_DIM)
        return AnimationProjectEntity(
            id = id,
            name = name,
            category = category.name,
            width = safeW,
            height = safeH,
            looping = looping,
            framesJson = encodeFrames(frames),
            assignedTargetId = assignedTargetId,
            updatedAt = updatedAt
        )
    }
}
