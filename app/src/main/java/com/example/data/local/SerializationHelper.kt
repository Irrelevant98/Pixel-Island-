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
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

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
        val size = (width * height).coerceAtLeast(1)
        val parsed = try {
            layerListAdapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
        if (parsed.isNullOrEmpty()) {
            return listOf(PixelLayer("layer_1", "Layer 1", true, IntArray(size)))
        }
        return parsed.map {
            PixelLayer(
                id = it.id,
                name = it.name,
                visible = it.visible,
                pixels = PixelBitmapUtils.decodePixels(it.encodedPixels, size),
                opacity = it.opacity.coerceIn(0f, 1f)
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
        val size = (width * height).coerceAtLeast(1)
        val parsed = try {
            frameListAdapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
        if (parsed.isNullOrEmpty()) {
            return listOf(AnimationFrame("frame_1", 220, IntArray(size)))
        }
        return parsed.map {
            AnimationFrame(
                id = it.id,
                durationMs = it.durationMs.coerceIn(50, 2000),
                pixels = PixelBitmapUtils.decodePixels(it.encodedPixels, size)
            )
        }
    }

    fun PixelAssetEntity.toDomain(): PixelAsset = PixelAsset(
        id = id,
        name = name,
        category = runCatching { AssetCategory.valueOf(category) }.getOrDefault(AssetCategory.DECORATION),
        width = width,
        height = height,
        layers = decodeLayers(layersJson, width, height),
        isStarter = isStarter,
        updatedAt = updatedAt
    )

    fun PixelAsset.toEntity(): PixelAssetEntity = PixelAssetEntity(
        id = id,
        name = name,
        category = category.name,
        width = width,
        height = height,
        layersJson = encodeLayers(layers),
        isStarter = isStarter,
        updatedAt = updatedAt
    )

    fun AnimationProjectEntity.toDomain(): AnimationProject = AnimationProject(
        id = id,
        name = name,
        category = runCatching { AnimationCategory.valueOf(category) }.getOrDefault(AnimationCategory.IDLE),
        width = width,
        height = height,
        looping = looping,
        frames = decodeFrames(framesJson, width, height),
        assignedTargetId = assignedTargetId,
        updatedAt = updatedAt
    )

    fun AnimationProject.toEntity(): AnimationProjectEntity = AnimationProjectEntity(
        id = id,
        name = name,
        category = category.name,
        width = width,
        height = height,
        looping = looping,
        framesJson = encodeFrames(frames),
        assignedTargetId = assignedTargetId,
        updatedAt = updatedAt
    )
}
