package com.example.data.local

import com.example.data.model.BuildingFloorsState
import com.example.data.model.GardenPlot
import com.example.data.model.IslandSlotSummary
import com.example.data.model.SavedPostcard
import com.example.data.model.WallPoster
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IslandExtrasState(
    val toggledOffLampIds: Set<String> = emptySet(),
    val expandedRoomBuildingIds: Set<String> = emptySet(),
    val anniversaries: Map<String, String> = emptyMap(), // relationshipId -> "M-D"
    val dailyTasksDate: String = "",
    val completedTaskIds: Set<String> = emptySet(),
    val claimedTaskIds: Set<String> = emptySet(),
    val musicVolume: Float = 0.75f,
    val postcards: List<SavedPostcard> = emptyList(),
    val buildingFloors: Map<String, BuildingFloorsState> = emptyMap(),
    val tileElevations: Map<String, Int> = emptyMap(), // "x_y" -> 0..2
    val bridgeTiles: Set<String> = emptySet(),
    val stairTiles: Set<String> = emptySet(),
    val gardenPlots: List<GardenPlot> = emptyList(),
    val pantry: Map<String, Int> = emptyMap(),
    val villagerJobs: Map<String, String> = emptyMap(), // charId -> VillagerJob.name
    val villagerBirthdays: Map<String, String> = emptyMap(), // charId -> "M-D"
    val wallPosters: List<WallPoster> = emptyList(),
    val extraAccessories: Map<String, List<String>> = emptyMap(), // charId -> additional layered assetIds
    val activeSlotIndex: Int = 1,
    val islandSlotsMeta: List<IslandSlotSummary> = emptyList(),
    val fishBestSizes: Map<String, Float> = emptyMap() // fishSpecies.id -> best length in cm
) {
    fun normalizedForToday(today: String = IslandExtrasStore.todayKey()): IslandExtrasState {
        return if (dailyTasksDate == today) this
        else copy(
            dailyTasksDate = today,
            completedTaskIds = emptySet(),
            claimedTaskIds = emptySet()
        )
    }

    fun toJsonString(): String = IslandExtrasStore.toJson(this)
}

/**
 * Lightweight, zero-migration Moshi persistence for extra cozy island features:
 * lamp toggles, expanded rooms, couple anniversaries, daily mini-tasks, music volume, and postcard album.
 */
object IslandExtrasStore {
    private const val FILE_NAME = "island_extras.json"
    private const val POSTCARD_DIR = "postcards"
    private val adapter = SerializationHelper.moshi.adapter(IslandExtrasState::class.java)

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun toJson(state: IslandExtrasState): String = adapter.toJson(state)

    fun fromJson(json: String): IslandExtrasState? =
        runCatching { adapter.fromJson(json)?.normalizedForToday() }.getOrNull()

    fun load(filesDir: File): IslandExtrasState {
        val file = File(filesDir, FILE_NAME)
        if (!file.exists()) return IslandExtrasState(dailyTasksDate = todayKey())
        return runCatching {
            adapter.fromJson(file.readText())?.normalizedForToday()
                ?: IslandExtrasState(dailyTasksDate = todayKey())
        }.getOrDefault(IslandExtrasState(dailyTasksDate = todayKey()))
    }

    fun save(filesDir: File, state: IslandExtrasState) {
        runCatching {
            File(filesDir, FILE_NAME).writeText(adapter.toJson(state))
        }
    }

    fun postcardsDir(filesDir: File): File = File(filesDir, POSTCARD_DIR).apply { mkdirs() }

    fun savePostcardPng(filesDir: File, fileName: String, bytes: ByteArray): Boolean = runCatching {
        File(postcardsDir(filesDir), fileName).writeBytes(bytes)
        true
    }.getOrDefault(false)

    fun deletePostcardPng(filesDir: File, fileName: String) {
        runCatching { File(postcardsDir(filesDir), fileName).delete() }
    }

    fun postcardFile(filesDir: File, fileName: String): File = File(postcardsDir(filesDir), fileName)
}
